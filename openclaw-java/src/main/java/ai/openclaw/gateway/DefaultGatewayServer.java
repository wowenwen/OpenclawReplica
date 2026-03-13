package ai.openclaw.gateway;

import ai.openclaw.agent.AgentRunner;
import ai.openclaw.channel.ChannelManager;
import ai.openclaw.config.OpenClawConfig;
import ai.openclaw.security.SecurityManager;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.inject.Inject;
import io.netty.bootstrap.ServerBootstrap;
import io.netty.channel.Channel;
import io.netty.channel.ChannelInitializer;
import io.netty.channel.ChannelOption;
import io.netty.channel.EventLoopGroup;
import io.netty.channel.nio.NioEventLoopGroup;
import io.netty.channel.socket.SocketChannel;
import io.netty.channel.socket.nio.NioServerSocketChannel;
import io.netty.handler.codec.http.HttpObjectAggregator;
import io.netty.handler.codec.http.HttpServerCodec;
import io.netty.handler.codec.http.websocketx.WebSocketServerProtocolHandler;
import io.netty.handler.logging.LogLevel;
import io.netty.handler.logging.LoggingHandler;
import io.netty.handler.ssl.SslContext;
import io.netty.handler.ssl.SslContextBuilder;
import io.netty.handler.ssl.util.SelfSignedCertificate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

/**
 * Gateway Server - The heart of OpenClaw.
 * 
 * The Gateway is a WebSocket server that connects to messaging platforms
 * and control interfaces, dispatching each routed message to the Agent
 * for processing. It implements a hub-and-spoke architecture where:
 * 
 * - Hub: Gateway server handling all connections
 * - Spokes: Channel adapters for different messaging platforms
 * 
 * Features:
 * - WebSocket server for real-time communication
 * - HTTP REST API for management and configuration
 * - SSL/TLS support for secure connections
 * - Rate limiting and connection management
 * - Authentication and authorization
 */
public class DefaultGatewayServer implements GatewayServer {
    
    private static final Logger LOG = LoggerFactory.getLogger(DefaultGatewayServer.class);
    private static final String WEBSOCKET_PATH = "/ws";
    
    private final OpenClawConfig config;
    private final ChannelManager channelManager;
    private final AgentRunner agentRunner;
    private final SecurityManager securityManager;
    private final ObjectMapper objectMapper;
    
    private EventLoopGroup bossGroup;
    private EventLoopGroup workerGroup;
    private Channel serverChannel;
    private final CountDownLatch shutdownLatch = new CountDownLatch(1);
    
    @Inject
    public DefaultGatewayServer(
            OpenClawConfig config,
            ChannelManager channelManager,
            AgentRunner agentRunner,
            SecurityManager securityManager,
            ObjectMapper objectMapper) {
        this.config = config;
        this.channelManager = channelManager;
        this.agentRunner = agentRunner;
        this.securityManager = securityManager;
        this.objectMapper = objectMapper;
    }
    
    @Override
    public void start() throws Exception {
        LOG.info("Starting Gateway server on {}:{}", config.getHost(), config.getPort());
        
        // Configure SSL if enabled
        SslContext sslContext = null;
        if (config.isSslEnabled()) {
            sslContext = configureSsl();
            LOG.info("SSL/TLS enabled");
        }
        
        // Configure event loop groups
        bossGroup = new NioEventLoopGroup(1);
        workerGroup = new NioEventLoopGroup();
        
        try {
            ServerBootstrap bootstrap = new ServerBootstrap();
            bootstrap.group(bossGroup, workerGroup)
                .channel(NioServerSocketChannel.class)
                .handler(new LoggingHandler(LogLevel.INFO))
                .childHandler(new GatewayChannelInitializer(sslContext))
                .option(ChannelOption.SO_BACKLOG, 128)
                .childOption(ChannelOption.SO_KEEPALIVE, true)
                .childOption(ChannelOption.TCP_NODELAY, true);
            
            // Bind and start to accept incoming connections
            serverChannel = bootstrap.bind(config.getHost(), config.getPort()).sync().channel();
            
            LOG.info("Gateway server started successfully");
            LOG.info("WebSocket endpoint: ws://{}:{}{}", config.getHost(), config.getPort(), WEBSOCKET_PATH);
            LOG.info("HTTP API endpoint: http://{}:{}", config.getHost(), config.getPort());
            
        } catch (Exception e) {
            LOG.error("Failed to start Gateway server", e);
            shutdownEventGroups();
            throw e;
        }
    }
    
    @Override
    public void stop() {
        LOG.info("Stopping Gateway server...");
        
        try {
            if (serverChannel != null) {
                serverChannel.close().sync();
            }
        } catch (InterruptedException e) {
            LOG.warn("Interrupted while closing server channel", e);
            Thread.currentThread().interrupt();
        }
        
        shutdownEventGroups();
        shutdownLatch.countDown();
        
        LOG.info("Gateway server stopped");
    }
    
    @Override
    public void awaitTermination() throws InterruptedException {
        shutdownLatch.await();
    }
    
    private SslContext configureSsl() throws Exception {
        if (config.getSslCertPath() != null && config.getSslKeyPath() != null) {
            // Use provided certificates
            return SslContextBuilder.forServer(
                new File(config.getSslCertPath()),
                new File(config.getSslKeyPath())
            ).build();
        } else {
            // Generate self-signed certificate for development
            LOG.warn("Using self-signed certificate. Configure proper SSL certificates for production!");
            SelfSignedCertificate ssc = new SelfSignedCertificate();
            return SslContextBuilder.forServer(ssc.certificate(), ssc.privateKey()).build();
        }
    }
    
    private void shutdownEventGroups() {
        if (workerGroup != null) {
            workerGroup.shutdownGracefully(0, 5, TimeUnit.SECONDS);
        }
        if (bossGroup != null) {
            bossGroup.shutdownGracefully(0, 5, TimeUnit.SECONDS);
        }
    }
    
    /**
     * Channel initializer for the Gateway server.
     * Sets up the pipeline for handling HTTP and WebSocket connections.
     */
    private class GatewayChannelInitializer extends ChannelInitializer<SocketChannel> {
        
        private final SslContext sslContext;
        
        public GatewayChannelInitializer(SslContext sslContext) {
            this.sslContext = sslContext;
        }
        
        @Override
        protected void initChannel(SocketChannel ch) throws Exception {
            var pipeline = ch.pipeline();
            
            // Add SSL handler if enabled
            if (sslContext != null) {
                pipeline.addLast("ssl", sslContext.newHandler(ch.alloc()));
            }
            
            // HTTP codec
            pipeline.addLast("http-codec", new HttpServerCodec());
            
            // Aggregate HTTP messages
            pipeline.addLast("http-aggregator", new HttpObjectAggregator(65536));
            
            // WebSocket protocol handler
            pipeline.addLast("websocket-handler", 
                new WebSocketServerProtocolHandler(WEBSOCKET_PATH, null, true));
            
            // Custom handlers
            pipeline.addLast("http-handler", new HttpServerHandler(config, objectMapper, securityManager));
            pipeline.addLast("websocket-frame-handler", new WebSocketFrameHandler(
                channelManager, agentRunner, securityManager, objectMapper));
        }
    }
}
