package ai.openclaw.gateway;

import ai.openclaw.agent.AgentRunner;
import ai.openclaw.channel.ChannelManager;
import ai.openclaw.security.SecurityManager;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.SimpleChannelInboundHandler;
import io.netty.handler.codec.http.websocketx.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * WebSocket Frame Handler for real-time communication.
 * 
 * Handles WebSocket connections from messaging platforms and clients.
 * Implements the OpenClaw message protocol for bidirectional communication.
 * 
 * Message Format:
 * {
 *   "type": "message" | "command" | "response" | "error",
 *   "channel": "telegram" | "whatsapp" | "slack" | ...,
 *   "userId": "unique user identifier",
 *   "content": "message content or command payload",
 *   "timestamp": "ISO 8601 timestamp",
 *   "metadata": { ... optional metadata ... }
 * }
 */
public class WebSocketFrameHandler extends SimpleChannelInboundHandler<WebSocketFrame> {
    
    private static final Logger LOG = LoggerFactory.getLogger(WebSocketFrameHandler.class);
    
    private final ChannelManager channelManager;
    private final AgentRunner agentRunner;
    private final SecurityManager securityManager;
    private final ObjectMapper objectMapper;
    
    // Active WebSocket connections
    private static final Map<String, ChannelHandlerContext> connections = new ConcurrentHashMap<>();
    
    public WebSocketFrameHandler(
            ChannelManager channelManager,
            AgentRunner agentRunner,
            SecurityManager securityManager,
            ObjectMapper objectMapper) {
        this.channelManager = channelManager;
        this.agentRunner = agentRunner;
        this.securityManager = securityManager;
        this.objectMapper = objectMapper;
    }
    
    @Override
    public void handlerAdded(ChannelHandlerContext ctx) {
        String connectionId = generateConnectionId();
        ctx.channel().attr(ConnectionAttributes.CONNECTION_ID).set(connectionId);
        connections.put(connectionId, ctx);
        LOG.info("WebSocket connection established: {}", connectionId);
    }
    
    @Override
    public void handlerRemoved(ChannelHandlerContext ctx) {
        String connectionId = ctx.channel().attr(ConnectionAttributes.CONNECTION_ID).get();
        if (connectionId != null) {
            connections.remove(connectionId);
            LOG.info("WebSocket connection closed: {}", connectionId);
        }
    }
    
    @Override
    protected void channelRead0(ChannelHandlerContext ctx, WebSocketFrame frame) throws Exception {
        String connectionId = ctx.channel().attr(ConnectionAttributes.CONNECTION_ID).get();
        
        if (frame instanceof TextWebSocketFrame textFrame) {
            handleTextFrame(ctx, connectionId, textFrame.text());
        } else if (frame instanceof PingWebSocketFrame) {
            // Respond with pong
            ctx.write(new PongWebSocketFrame(frame.content().retain()));
        } else if (frame instanceof CloseWebSocketFrame) {
            ctx.close();
        } else {
            LOG.warn("Unsupported WebSocket frame type: {}", frame.getClass().getSimpleName());
        }
    }
    
    private void handleTextFrame(ChannelHandlerContext ctx, String connectionId, String text) {
        try {
            LOG.debug("Received WebSocket message from {}: {}", connectionId, 
                text.length() > 200 ? text.substring(0, 200) + "..." : text);
            
            @SuppressWarnings("unchecked")
            Map<String, Object> message = objectMapper.readValue(text, Map.class);
            
            String type = (String) message.getOrDefault("type", "message");
            
            switch (type) {
                case "auth" -> handleAuthentication(ctx, connectionId, message);
                case "message" -> handleUserMessage(ctx, connectionId, message);
                case "command" -> handleCommand(ctx, connectionId, message);
                default -> sendError(ctx, "Unknown message type: " + type);
            }
            
        } catch (Exception e) {
            LOG.error("Error processing WebSocket message", e);
            sendError(ctx, "Failed to process message: " + e.getMessage());
        }
    }
    
    private void handleAuthentication(ChannelHandlerContext ctx, String connectionId, Map<String, Object> message) {
        String token = (String) message.get("token");
        
        if (securityManager.validateToken(token)) {
            ctx.channel().attr(ConnectionAttributes.AUTHENTICATED).set(true);
            ctx.channel().attr(ConnectionAttributes.USER_ID).set((String) message.get("userId"));
            
            sendResponse(ctx, Map.of(
                "type", "auth_response",
                "status", "success",
                "connectionId", connectionId,
                "message", "Authentication successful"
            ));
            
            LOG.info("WebSocket authenticated: {}", connectionId);
        } else {
            sendResponse(ctx, Map.of(
                "type", "auth_response",
                "status", "error",
                "message", "Invalid token"
            ));
        }
    }
    
    private void handleUserMessage(ChannelHandlerContext ctx, String connectionId, Map<String, Object> message) {
        // Check authentication
        Boolean authenticated = ctx.channel().attr(ConnectionAttributes.AUTHENTICATED).get();
        if (authenticated == null || !authenticated) {
            sendError(ctx, "Not authenticated");
            return;
        }
        
        String userId = ctx.channel().attr(ConnectionAttributes.USER_ID).get();
        String channel = (String) message.getOrDefault("channel", "websocket");
        String content = (String) message.get("content");
        
        LOG.info("Processing message from user {} on channel {}: {}", 
            userId, channel, content != null && content.length() > 50 ? content.substring(0, 50) + "..." : content);
        
        // Submit to agent runner for processing
        agentRunner.processMessage(userId, channel, content)
            .thenAccept(response -> {
                sendResponse(ctx, Map.of(
                    "type", "response",
                    "userId", userId,
                    "content", response,
                    "timestamp", System.currentTimeMillis()
                ));
            })
            .exceptionally(e -> {
                LOG.error("Error processing message", e);
                sendError(ctx, "Failed to process message: " + e.getMessage());
                return null;
            });
        
        // Send acknowledgment
        sendResponse(ctx, Map.of(
            "type", "ack",
            "message", "Message received and processing",
            "timestamp", System.currentTimeMillis()
        ));
    }
    
    private void handleCommand(ChannelHandlerContext ctx, String connectionId, Map<String, Object> message) {
        String command = (String) message.get("command");
        
        LOG.info("Received command: {}", command);
        
        switch (command) {
            case "ping" -> sendResponse(ctx, Map.of("type", "pong", "timestamp", System.currentTimeMillis()));
            case "status" -> sendResponse(ctx, Map.of(
                "type", "status",
                "status", "running",
                "connections", connections.size(),
                "timestamp", System.currentTimeMillis()
            ));
            default -> sendError(ctx, "Unknown command: " + command);
        }
    }
    
    private void sendResponse(ChannelHandlerContext ctx, Map<String, Object> response) {
        try {
            String json = objectMapper.writeValueAsString(response);
            ctx.writeAndFlush(new TextWebSocketFrame(json));
        } catch (Exception e) {
            LOG.error("Error sending response", e);
        }
    }
    
    private void sendError(ChannelHandlerContext ctx, String errorMessage) {
        try {
            String json = objectMapper.writeValueAsString(Map.of(
                "type", "error",
                "message", errorMessage,
                "timestamp", System.currentTimeMillis()
            ));
            ctx.writeAndFlush(new TextWebSocketFrame(json));
        } catch (Exception e) {
            LOG.error("Error sending error response", e);
        }
    }
    
    private String generateConnectionId() {
        return "conn-" + UUID.randomUUID().toString().substring(0, 8);
    }
    
    /**
     * Send a message to a specific connection.
     */
    public static void sendToConnection(String connectionId, Map<String, Object> message) {
        ChannelHandlerContext ctx = connections.get(connectionId);
        if (ctx != null) {
            try {
                ObjectMapper mapper = new ObjectMapper();
                String json = mapper.writeValueAsString(message);
                ctx.writeAndFlush(new TextWebSocketFrame(json));
            } catch (Exception e) {
                LOG.error("Error sending message to connection: {}", connectionId, e);
            }
        }
    }
    
    /**
     * Broadcast a message to all connections.
     */
    public static void broadcast(Map<String, Object> message) {
        connections.values().forEach(ctx -> {
            try {
                ObjectMapper mapper = new ObjectMapper();
                String json = mapper.writeValueAsString(message);
                ctx.writeAndFlush(new TextWebSocketFrame(json));
            } catch (Exception e) {
                LOG.error("Error broadcasting message", e);
            }
        });
    }
    
    @Override
    public void exceptionCaught(ChannelHandlerContext ctx, Throwable cause) {
        LOG.error("WebSocket exception", cause);
        ctx.close();
    }
}

/**
 * Channel attributes for WebSocket connections.
 */
class ConnectionAttributes {
    public static final io.netty.util.AttributeKey<String> CONNECTION_ID = 
        io.netty.util.AttributeKey.valueOf("connectionId");
    public static final io.netty.util.AttributeKey<Boolean> AUTHENTICATED = 
        io.netty.util.AttributeKey.valueOf("authenticated");
    public static final io.netty.util.AttributeKey<String> USER_ID = 
        io.netty.util.AttributeKey.valueOf("userId");
}
