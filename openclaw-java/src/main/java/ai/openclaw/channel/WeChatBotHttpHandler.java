package ai.openclaw.channel;

import ai.openclaw.agent.AgentRunner;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.netty.buffer.Unpooled;
import io.netty.channel.ChannelFutureListener;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.SimpleChannelInboundHandler;
import io.netty.handler.codec.http.*;
import io.netty.util.CharsetUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

/**
 * WeChat Bot HTTP Handler for receiving bot backend callbacks.
 * 
 * Handles webhook callbacks from WeChat bot backends:
 * - Wechaty
 * - ComWechat
 * - Custom HTTP API
 * 
 * Endpoints:
 * - POST /wechatbot/message - Receive message callback
 * - POST /wechatbot/event - Receive event callback (login, logout, etc.)
 * - GET /wechatbot/status - Get bot status
 * 
 * Message Format (JSON):
 * {
 *   "id": "message-id",
 *   "type": "text",
 *   "fromId": "wxid_xxx",
 *   "fromName": "Sender Name",
 *   "roomId": "xxx@chatroom",  // null for private message
 *   "roomTopic": "Group Name",
 *   "content": "message content",
 *   "timestamp": 1234567890,
 *   "isMentioned": false,
 *   "mentionList": []
 * }
 */
public class WeChatBotHttpHandler extends SimpleChannelInboundHandler<FullHttpRequest> {
    
    private static final Logger LOG = LoggerFactory.getLogger(WeChatBotHttpHandler.class);
    
    private final WeChatBotChannelAdapter botAdapter;
    private final AgentRunner agentRunner;
    private final ObjectMapper objectMapper;
    
    private static final String MESSAGE_PATH = "/wechatbot/message";
    private static final String EVENT_PATH = "/wechatbot/event";
    private static final String STATUS_PATH = "/wechatbot/status";
    
    public WeChatBotHttpHandler(
            WeChatBotChannelAdapter botAdapter,
            AgentRunner agentRunner,
            ObjectMapper objectMapper) {
        this.botAdapter = botAdapter;
        this.agentRunner = agentRunner;
        this.objectMapper = objectMapper;
    }
    
    @Override
    protected void channelRead0(ChannelHandlerContext ctx, FullHttpRequest request) throws Exception {
        String uri = request.uri();
        String path = uri.split("\\?")[0];
        HttpMethod method = request.method();
        
        LOG.debug("收到微信机器人请求: {} {}", method, path);
        
        try {
            if (path.equals(MESSAGE_PATH) && method.equals(HttpMethod.POST)) {
                handleMessage(ctx, request);
            } else if (path.equals(EVENT_PATH) && method.equals(HttpMethod.POST)) {
                handleEvent(ctx, request);
            } else if (path.equals(STATUS_PATH) && method.equals(HttpMethod.GET)) {
                handleStatus(ctx);
            } else {
                sendJsonResponse(ctx, HttpResponseStatus.NOT_FOUND, 
                    Map.of("error", "Not Found", "path", path));
            }
        } catch (Exception e) {
            LOG.error("处理微信机器人请求失败", e);
            sendJsonResponse(ctx, HttpResponseStatus.INTERNAL_SERVER_ERROR, 
                Map.of("error", "Internal Server Error", "message", e.getMessage()));
        }
    }
    
    /**
     * Handle incoming message from bot backend.
     */
    private void handleMessage(ChannelHandlerContext ctx, FullHttpRequest request) throws Exception {
        String body = request.content().toString(StandardCharsets.UTF_8);
        
        LOG.debug("收到微信消息回调: {}", body.length() > 200 ? body.substring(0, 200) + "..." : body);
        
        // Parse message
        WeChatBotChannelAdapter.WeChatBotMessage message = parseMessage(body);
        
        if (message == null) {
            sendJsonResponse(ctx, HttpResponseStatus.BAD_REQUEST, 
                Map.of("error", "Bad Request", "message", "Invalid message format"));
            return;
        }
        
        // Notify adapter
        botAdapter.handleIncomingMessage(message);
        
        // Process through agent
        processMessage(message);
        
        // Acknowledge
        sendJsonResponse(ctx, HttpResponseStatus.OK, 
            Map.of("status", "success", "messageId", message.getId()));
    }
    
    /**
     * Handle bot events (login, logout, etc.).
     */
    private void handleEvent(ChannelHandlerContext ctx, FullHttpRequest request) throws Exception {
        String body = request.content().toString(StandardCharsets.UTF_8);
        
        LOG.debug("收到微信事件回调: {}", body);
        
        @SuppressWarnings("unchecked")
        Map<String, Object> event = objectMapper.readValue(body, Map.class);
        
        String eventType = (String) event.get("type");
        
        switch (eventType) {
            case "login" -> {
                String botId = (String) event.get("botId");
                String botName = (String) event.get("botName");
                botAdapter.handleLoginEvent(botId, botName);
                LOG.info("微信机器人登录事件: {} ({})", botName, botId);
            }
            case "logout" -> {
                botAdapter.handleLogoutEvent();
                LOG.info("微信机器人登出事件");
            }
            case "scan" -> {
                String qrCodeUrl = (String) event.get("qrcodeUrl");
                LOG.info("请扫描二维码登录: {}", qrCodeUrl);
            }
            case "friend" -> {
                // New friend request or friend added
                LOG.info("好友事件: {}", event);
            }
            case "room_join" -> {
                // Joined a room/group
                LOG.info("入群事件: {}", event);
            }
            case "room_leave" -> {
                // Left a room/group
                LOG.info("退群事件: {}", event);
            }
            default -> LOG.debug("未知事件类型: {}", eventType);
        }
        
        sendJsonResponse(ctx, HttpResponseStatus.OK, Map.of("status", "success"));
    }
    
    /**
     * Handle status request.
     */
    private void handleStatus(ChannelHandlerContext ctx) throws Exception {
        Map<String, Object> status = Map.of(
            "connected", botAdapter.isConnected(),
            "channelType", botAdapter.getChannelType(),
            "displayName", botAdapter.getDisplayName(),
            "contactCount", botAdapter.getActiveConnectionCount()
        );
        
        sendJsonResponse(ctx, HttpResponseStatus.OK, status);
    }
    
    /**
     * Parse message from JSON body.
     */
    private WeChatBotChannelAdapter.WeChatBotMessage parseMessage(String json) {
        try {
            @SuppressWarnings("unchecked")
            Map<String, Object> map = objectMapper.readValue(json, Map.class);
            
            WeChatBotChannelAdapter.WeChatBotMessage message = new WeChatBotChannelAdapter.WeChatBotMessage();
            message.setId((String) map.get("id"));
            message.setType((String) map.get("type"));
            message.setFromId((String) map.get("fromId"));
            message.setFromName((String) map.get("fromName"));
            message.setRoomId((String) map.get("roomId"));
            message.setRoomTopic((String) map.get("roomTopic"));
            message.setContent((String) map.get("content"));
            message.setUrl((String) map.get("url"));
            
            Object timestamp = map.get("timestamp");
            if (timestamp instanceof Number) {
                message.setTimestamp(((Number) timestamp).longValue());
            } else {
                message.setTimestamp(System.currentTimeMillis());
            }
            
            Object isMentioned = map.get("isMentioned");
            message.setMentioned(Boolean.TRUE.equals(isMentioned));
            
            @SuppressWarnings("unchecked")
            List<String> mentionList = (List<String>) map.get("mentionList");
            message.setMentionList(mentionList);
            
            return message;
            
        } catch (Exception e) {
            LOG.error("解析消息失败", e);
            return null;
        }
    }
    
    /**
     * Process message through agent.
     */
    private void processMessage(WeChatBotChannelAdapter.WeChatBotMessage message) {
        // Only process text messages
        if (!message.isText()) {
            LOG.debug("跳过非文本消息: {}", message.getType());
            return;
        }
        
        String content = message.getContent();
        if (content == null || content.trim().isEmpty()) {
            return;
        }
        
        // Determine user ID
        String userId = message.isPrivate() ? message.getFromId() : message.getRoomId();
        
        // Process through agent
        agentRunner.processMessage(userId, "wechatbot", content)
            .thenAccept(response -> {
                try {
                    // Send response back
                    if (message.isGroup()) {
                        // In group, mention the sender
                        botAdapter.sendGroupMessage(message.getRoomId(), response, 
                            List.of(message.getFromId()));
                    } else {
                        // Private message
                        botAdapter.sendMessage(userId, response);
                    }
                } catch (Exception e) {
                    LOG.error("发送回复失败", e);
                }
            })
            .exceptionally(e -> {
                LOG.error("处理消息失败", e);
                return null;
            });
    }
    
    /**
     * Send JSON response.
     */
    private void sendJsonResponse(ChannelHandlerContext ctx, HttpResponseStatus status, Object data) throws Exception {
        String json = objectMapper.writeValueAsString(data);
        
        FullHttpResponse response = new DefaultFullHttpResponse(
            HttpVersion.HTTP_1_1, status,
            Unpooled.copiedBuffer(json, CharsetUtil.UTF_8)
        );
        
        response.headers().set(HttpHeaderNames.CONTENT_TYPE, "application/json; charset=UTF-8");
        response.headers().set(HttpHeaderNames.CONTENT_LENGTH, response.content().readableBytes());
        response.headers().set(HttpHeaderNames.ACCESS_CONTROL_ALLOW_ORIGIN, "*");
        
        ctx.writeAndFlush(response).addListener(ChannelFutureListener.CLOSE);
    }
    
    @Override
    public void exceptionCaught(ChannelHandlerContext ctx, Throwable cause) {
        LOG.error("微信机器人HTTP处理器异常", cause);
        ctx.close();
    }
}
