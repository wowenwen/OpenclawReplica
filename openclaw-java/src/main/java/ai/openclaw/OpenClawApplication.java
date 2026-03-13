package ai.openclaw;

import ai.openclaw.config.OpenClawConfig;
import ai.openclaw.gateway.GatewayServer;
import ai.openclaw.plugin.PluginManager;
import ai.openclaw.skill.SkillRegistry;
import ai.openclaw.storage.StorageService;
import com.google.inject.Guice;
import com.google.inject.Injector;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import picocli.CommandLine;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;

import java.util.concurrent.Callable;

/**
 * OpenClaw Java - A self-hosted AI assistant gateway
 * 
 * OpenClaw is a personal AI assistant that runs on your own devices.
 * It connects AI agents to your messaging channels (WhatsApp, Telegram, 
 * Slack, Discord, and more).
 * 
 * Architecture:
 * - Gateway: WebSocket server that handles all messaging platform connections
 * - Agent: AI agent runner that processes messages and generates responses
 * - Skills: Modular plugins that extend agent capabilities
 * - Providers: AI model providers (OpenAI, Anthropic, local models, etc.)
 * 
 * @author OpenClaw Team
 * @version 1.0.0
 */
@Command(
    name = "openclaw",
    mixinStandardHelpOptions = true,
    version = "OpenClaw Java 1.0.0",
    description = "Self-hosted AI assistant gateway"
)
public class OpenClawApplication implements Callable<Integer> {
    
    private static final Logger LOG = LoggerFactory.getLogger(OpenClawApplication.class);
    
    @Option(names = {"-c", "--config"}, description = "Configuration file path", defaultValue = "application.conf")
    private String configPath;
    
    @Option(names = {"-p", "--port"}, description = "Gateway server port", defaultValue = "8080")
    private int port;
    
    @Option(names = {"--host"}, description = "Gateway server host", defaultValue = "0.0.0.0")
    private String host;
    
    @Option(names = {"--token"}, description = "Gateway authentication token")
    private String gatewayToken;
    
    @Option(names = {"--debug"}, description = "Enable debug mode")
    private boolean debug;
    
    private Injector injector;
    private GatewayServer gatewayServer;
    
    public static void main(String[] args) {
        int exitCode = new CommandLine(new OpenClawApplication()).execute(args);
        System.exit(exitCode);
    }
    
    @Override
    public Integer call() throws Exception {
        try {
            LOG.info("╔════════════════════════════════════════════════════════════╗");
            LOG.info("║           OpenClaw Java - AI Assistant Gateway             ║");
            LOG.info("║                    Version 1.0.0                           ║");
            LOG.info("╚════════════════════════════════════════════════════════════╝");
            
            // Initialize configuration
            OpenClawConfig config = loadConfiguration();
            LOG.info("Configuration loaded from: {}", configPath);
            
            // Initialize dependency injection
            injector = Guice.createInjector(new OpenClawModule(config));
            LOG.info("Dependency injection initialized");
            
            // Initialize storage service
            StorageService storage = injector.getInstance(StorageService.class);
            storage.initialize();
            LOG.info("Storage service initialized");
            
            // Initialize skill registry
            SkillRegistry skillRegistry = injector.getInstance(SkillRegistry.class);
            skillRegistry.loadDefaultSkills();
            LOG.info("Skill registry initialized with {} skills", skillRegistry.getSkillCount());
            
            // Initialize plugin manager
            PluginManager pluginManager = injector.getInstance(PluginManager.class);
            pluginManager.loadPlugins();
            LOG.info("Plugin manager initialized");
            
            // Start gateway server
            gatewayServer = injector.getInstance(GatewayServer.class);
            gatewayServer.start();
            LOG.info("Gateway server started on {}:{}", host, port);
            
            // Add shutdown hook
            Runtime.getRuntime().addShutdownHook(new Thread(this::shutdown));
            
            LOG.info("OpenClaw is ready! Connect your messaging channels.");
            LOG.info("Web interface: http://{}:{}", host, port);
            
            // Keep the application running
            gatewayServer.awaitTermination();
            
            return 0;
        } catch (Exception e) {
            LOG.error("Failed to start OpenClaw", e);
            return 1;
        }
    }
    
    private OpenClawConfig loadConfiguration() {
        OpenClawConfig config = new OpenClawConfig();
        config.setHost(host);
        config.setPort(port);
        config.setDebug(debug);
        
        if (gatewayToken != null && !gatewayToken.isEmpty()) {
            config.setGatewayToken(gatewayToken);
        }
        
        // Load from config file if exists
        // config.loadFromFile(configPath);
        
        return config;
    }
    
    private void shutdown() {
        LOG.info("Shutting down OpenClaw...");
        
        if (gatewayServer != null) {
            gatewayServer.stop();
        }
        
        LOG.info("OpenClaw stopped. Goodbye!");
    }
}
