package ai.openclaw.gateway;

import ai.openclaw.agent.AgentRunner;
import ai.openclaw.channel.WeChatBotChannelAdapter;
import ai.openclaw.channel.WeChatBotHttpHandler;
import ai.openclaw.config.OpenClawConfig;
import ai.openclaw.security.SecurityManager;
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
import java.util.HashMap;
import java.util.Map;

/**
 * HTTP Server Handler for REST API endpoints.
 * 
 * Provides management and monitoring endpoints for OpenClaw:
 * - GET /health - Health check endpoint
 * - GET /api/status - Server status and statistics
 * - GET /api/channels - List connected channels
 * - GET /api/skills - List available skills
 * - POST /api/message - Send a message through the gateway
 * - POST /wechatbot/message - WeChat Bot message callback
 * - POST /wechatbot/event - WeChat Bot event callback
 * - GET /wechatbot/status - WeChat Bot status
 */
public class HttpServerHandler extends SimpleChannelInboundHandler<FullHttpRequest> {
    
    private static final Logger LOG = LoggerFactory.getLogger(HttpServerHandler.class);
    
    private final OpenClawConfig config;
    private final ObjectMapper objectMapper;
    private final SecurityManager securityManager;
    private final AgentRunner agentRunner;
    
    // Channel handlers
    private WeChatBotHttpHandler wechatBotHandler;
    
    public HttpServerHandler(OpenClawConfig config, ObjectMapper objectMapper, SecurityManager securityManager) {
        this.config = config;
        this.objectMapper = objectMapper;
        this.securityManager = securityManager;
        this.agentRunner = null;
    }
    
    public HttpServerHandler(OpenClawConfig config, ObjectMapper objectMapper, SecurityManager securityManager, AgentRunner agentRunner) {
        this.config = config;
        this.objectMapper = objectMapper;
        this.securityManager = securityManager;
        this.agentRunner = agentRunner;
    }
    
    /**
     * Set WeChat Bot adapter.
     */
    public void setWeChatBotAdapter(WeChatBotChannelAdapter wechatBotAdapter) {
        if (wechatBotAdapter != null && agentRunner != null) {
            this.wechatBotHandler = new WeChatBotHttpHandler(wechatBotAdapter, agentRunner, objectMapper);
            LOG.info("微信机器人HTTP处理器已初始化");
        }
    }
    
    @Override
    protected void channelRead0(ChannelHandlerContext ctx, FullHttpRequest request) throws Exception {
        // Check if this is a WebSocket upgrade request
        if (request.uri().startsWith("/ws")) {
            // Pass to WebSocket handler
            ctx.fireChannelRead(request.retain());
            return;
        }
        
        String uri = request.uri();
        String path = uri.split("\\?")[0];
        HttpMethod method = request.method();
        
        LOG.debug("HTTP {} {}", method, uri);
        
        // Handle WeChat Bot callbacks
        if (path.startsWith("/wechatbot")) {
            handleWeChatBotRequest(ctx, request);
            return;
        }
        
        try {
            // Route the request
            FullHttpResponse response = routeRequest(uri, method, request);
            sendResponse(ctx, response);
        } catch (Exception e) {
            LOG.error("Error handling request: {} {}", method, uri, e);
            sendErrorResponse(ctx, HttpResponseStatus.INTERNAL_SERVER_ERROR, "Internal server error");
        }
    }
    
    /**
     * Handle WeChat Bot callback requests.
     */
    private void handleWeChatBotRequest(ChannelHandlerContext ctx, FullHttpRequest request) {
        if (wechatBotHandler != null) {
            try {
                wechatBotHandler.channelRead0(ctx, request);
            } catch (Exception e) {
                LOG.error("Error handling WeChat Bot request", e);
                sendPlainTextResponse(ctx, HttpResponseStatus.INTERNAL_SERVER_ERROR, "Error");
            }
        } else {
            LOG.warn("收到微信机器人请求但适配器未配置");
            sendPlainTextResponse(ctx, HttpResponseStatus.SERVICE_UNAVAILABLE, "WeChat Bot adapter not configured");
        }
    }
    
    private FullHttpResponse routeRequest(String uri, HttpMethod method, FullHttpRequest request) throws Exception {
        // Remove query string
        String path = uri.split("\\?")[0];
        
        // Health check endpoint (no auth required)
        if (path.equals("/health") || path.equals("/healthz")) {
            return handleHealthCheck();
        }
        
        // API endpoints require authentication
        if (path.startsWith("/api/")) {
            if (!authenticate(request)) {
                return createResponse(HttpResponseStatus.UNAUTHORIZED, 
                    toJson(Map.of("error", "Unauthorized", "message", "Valid token required")));
            }
            
            return handleApiRequest(path, method, request);
        }
        
        // Root endpoint
        if (path.equals("/") || path.equals("/index.html")) {
            return handleRoot();
        }
        
        // 404 for unknown paths
        return createResponse(HttpResponseStatus.NOT_FOUND, 
            toJson(Map.of("error", "Not Found", "path", path)));
    }
    
    private FullHttpResponse handleHealthCheck() throws Exception {
        Map<String, Object> health = new HashMap<>();
        health.put("status", "healthy");
        health.put("timestamp", System.currentTimeMillis());
        health.put("version", "1.0.0");
        return createResponse(HttpResponseStatus.OK, toJson(health));
    }
    
    private FullHttpResponse handleRoot() throws Exception {
        String html = """
            <!DOCTYPE html>
            <html>
            <head>
                <title>OpenClaw Java - AI Assistant Gateway</title>
                <style>
                    body { font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, sans-serif; 
                           max-width: 800px; margin: 50px auto; padding: 20px; background: #1a1a2e; color: #eee; }
                    h1 { color: #ff6b6b; }
                    .endpoint { background: #16213e; padding: 15px; margin: 10px 0; border-radius: 8px; }
                    code { background: #0f3460; padding: 2px 6px; border-radius: 4px; }
                    a { color: #4ecdc4; }
                    .section { margin-top: 30px; }
                </style>
            </head>
            <body>
                <h1>🦞 OpenClaw Java</h1>
                <p>Your self-hosted AI assistant gateway is running!</p>
                
                <div class="section">
                    <h2>API Endpoints</h2>
                    <div class="endpoint">
                        <code>GET /health</code> - Health check
                    </div>
                    <div class="endpoint">
                        <code>GET /api/status</code> - Server status
                    </div>
                    <div class="endpoint">
                        <code>GET /api/channels</code> - List channels
                    </div>
                    <div class="endpoint">
                        <code>GET /api/skills</code> - List skills
                    </div>
                    <div class="endpoint">
                        <code>POST /api/message</code> - Send message
                    </div>
                    <div class="endpoint">
                        <code>WS /ws</code> - WebSocket endpoint
                    </div>
                </div>
                
                <div class="section">
                    <h2>微信机器人接入</h2>
                    <p>配置微信机器人后端（Wechaty/ComWechat）推送消息到：</p>
                    <div class="endpoint">
                        <code>POST /wechatbot/message</code> - 接收消息
                    </div>
                    <div class="endpoint">
                        <code>POST /wechatbot/event</code> - 接收事件
                    </div>
                    <div class="endpoint">
                        <code>GET /wechatbot/status</code> - 机器人状态
                    </div>
                </div>
                
                <div class="section">
                    <h2>Documentation</h2>
                    <p>Visit <a href="https://docs.openclaw.ai">docs.openclaw.ai</a> for full documentation.</p>
                </div>
            </body>
            </html>
            """;
        
        FullHttpResponse response = new DefaultFullHttpResponse(
            HttpVersion.HTTP_1_1, HttpResponseStatus.OK,
            Unpooled.copiedBuffer(html, StandardCharsets.UTF_8)
        );
        response.headers().set(HttpHeaderNames.CONTENT_TYPE, "text/html; charset=UTF-8");
        return response;
    }
    
    private FullHttpResponse handleApiRequest(String path, HttpMethod method, FullHttpRequest request) throws Exception {
        // Status endpoint
        if (path.equals("/api/status") && method.equals(HttpMethod.GET)) {
            Map<String, Object> status = new HashMap<>();
            status.put("version", "1.0.0");
            status.put("uptime", System.currentTimeMillis());
            status.put("host", config.getHost());
            status.put("port", config.getPort());
            status.put("debug", config.isDebug());
            return createResponse(HttpResponseStatus.OK, toJson(status));
        }
        
        // Channels endpoint
        if (path.equals("/api/channels") && method.equals(HttpMethod.GET)) {
            Map<String, Object> channels = new HashMap<>();
            channels.put("channels", config.getChannels().values());
            return createResponse(HttpResponseStatus.OK, toJson(channels));
        }
        
        // Skills endpoint
        if (path.equals("/api/skills") && method.equals(HttpMethod.GET)) {
            Map<String, Object> skills = new HashMap<>();
            skills.put("skills", java.util.List.of());
            skills.put("message", "Skills are loaded dynamically");
            return createResponse(HttpResponseStatus.OK, toJson(skills));
        }
        
        // Message endpoint
        if (path.equals("/api/message") && method.equals(HttpMethod.POST)) {
            String body = request.content().toString(StandardCharsets.UTF_8);
            // Process message through agent
            Map<String, Object> result = new HashMap<>();
            result.put("status", "queued");
            result.put("message", "Message received and queued for processing");
            return createResponse(HttpResponseStatus.ACCEPTED, toJson(result));
        }
        
        return createResponse(HttpResponseStatus.NOT_FOUND, 
            toJson(Map.of("error", "Not Found", "path", path)));
    }
    
    private boolean authenticate(FullHttpRequest request) {
        if (!config.isAuthenticationRequired()) {
            return true;
        }
        
        String authHeader = request.headers().get(HttpHeaderNames.AUTHORIZATION);
        if (authHeader == null) {
            return false;
        }
        
        if (authHeader.startsWith("Bearer ")) {
            String token = authHeader.substring(7);
            return securityManager.validateToken(token);
        }
        
        return false;
    }
    
    private FullHttpResponse createResponse(HttpResponseStatus status, String content) {
        FullHttpResponse response = new DefaultFullHttpResponse(
            HttpVersion.HTTP_1_1, status,
            Unpooled.copiedBuffer(content, CharsetUtil.UTF_8)
        );
        response.headers().set(HttpHeaderNames.CONTENT_TYPE, "application/json; charset=UTF-8");
        response.headers().set(HttpHeaderNames.CONTENT_LENGTH, response.content().readableBytes());
        response.headers().set(HttpHeaderNames.ACCESS_CONTROL_ALLOW_ORIGIN, "*");
        return response;
    }
    
    private String toJson(Object obj) throws Exception {
        return objectMapper.writeValueAsString(obj);
    }
    
    private void sendResponse(ChannelHandlerContext ctx, FullHttpResponse response) {
        ctx.writeAndFlush(response).addListener(ChannelFutureListener.CLOSE);
    }
    
    private void sendPlainTextResponse(ChannelHandlerContext ctx, HttpResponseStatus status, String content) {
        FullHttpResponse response = new DefaultFullHttpResponse(
            HttpVersion.HTTP_1_1, status,
            Unpooled.copiedBuffer(content, CharsetUtil.UTF_8)
        );
        response.headers().set(HttpHeaderNames.CONTENT_TYPE, "text/plain; charset=UTF-8");
        response.headers().set(HttpHeaderNames.CONTENT_LENGTH, response.content().readableBytes());
        ctx.writeAndFlush(response).addListener(ChannelFutureListener.CLOSE);
    }
    
    private void sendErrorResponse(ChannelHandlerContext ctx, HttpResponseStatus status, String message) {
        try {
            FullHttpResponse response = createResponse(status, 
                toJson(Map.of("error", status.reasonPhrase(), "message", message)));
            sendResponse(ctx, response);
        } catch (Exception e) {
            LOG.error("Error sending error response", e);
            ctx.close();
        }
    }
    
    @Override
    public void exceptionCaught(ChannelHandlerContext ctx, Throwable cause) {
        LOG.error("HTTP handler exception", cause);
        ctx.close();
    }
}
