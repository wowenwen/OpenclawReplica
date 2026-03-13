package ai.openclaw;

import ai.openclaw.agent.AgentRunner;
import ai.openclaw.agent.DefaultAgentRunner;
import ai.openclaw.channel.ChannelManager;
import ai.openclaw.channel.DefaultChannelManager;
import ai.openclaw.config.OpenClawConfig;
import ai.openclaw.gateway.GatewayServer;
import ai.openclaw.gateway.DefaultGatewayServer;
import ai.openclaw.plugin.PluginManager;
import ai.openclaw.plugin.DefaultPluginManager;
import ai.openclaw.provider.AIProviderManager;
import ai.openclaw.provider.DefaultAIProviderManager;
import ai.openclaw.security.SecurityManager;
import ai.openclaw.security.DefaultSecurityManager;
import ai.openclaw.skill.SkillRegistry;
import ai.openclaw.skill.DefaultSkillRegistry;
import ai.openclaw.storage.StorageService;
import ai.openclaw.storage.RocksDBStorageService;
import com.google.inject.AbstractModule;
import com.google.inject.Singleton;

/**
 * Google Guice module for OpenClaw dependency injection.
 * 
 * This module binds all core components to their implementations,
 * enabling loose coupling and easy testing through mock injections.
 */
public class OpenClawModule extends AbstractModule {
    
    private final OpenClawConfig config;
    
    public OpenClawModule(OpenClawConfig config) {
        this.config = config;
    }
    
    @Override
    protected void configure() {
        // Bind configuration
        bind(OpenClawConfig.class).toInstance(config);
        
        // Bind core components
        bind(GatewayServer.class).to(DefaultGatewayServer.class).in(Singleton.class);
        bind(AgentRunner.class).to(DefaultAgentRunner.class).in(Singleton.class);
        bind(ChannelManager.class).to(DefaultChannelManager.class).in(Singleton.class);
        bind(SkillRegistry.class).to(DefaultSkillRegistry.class).in(Singleton.class);
        bind(PluginManager.class).to(DefaultPluginManager.class).in(Singleton.class);
        bind(AIProviderManager.class).to(DefaultAIProviderManager.class).in(Singleton.class);
        bind(SecurityManager.class).to(DefaultSecurityManager.class).in(Singleton.class);
        bind(StorageService.class).to(RocksDBStorageService.class).in(Singleton.class);
    }
}
