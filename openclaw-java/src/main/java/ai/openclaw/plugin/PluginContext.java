package ai.openclaw.plugin;

import ai.openclaw.agent.AgentRunner;
import ai.openclaw.channel.ChannelManager;
import ai.openclaw.config.OpenClawConfig;
import ai.openclaw.gateway.GatewayServer;
import ai.openclaw.provider.AIProviderManager;
import ai.openclaw.security.SecurityManager;
import ai.openclaw.skill.SkillRegistry;
import ai.openclaw.storage.StorageService;

/**
 * Plugin context providing access to OpenClaw components.
 * 
 * Plugins receive this context during initialization to
 * interact with the OpenClaw system.
 */
public class PluginContext {
    
    private final OpenClawConfig config;
    private final GatewayServer gateway;
    private final ChannelManager channelManager;
    private final AgentRunner agentRunner;
    private final SkillRegistry skillRegistry;
    private final AIProviderManager providerManager;
    private final SecurityManager securityManager;
    private final StorageService storage;
    
    public PluginContext(
            OpenClawConfig config,
            GatewayServer gateway,
            ChannelManager channelManager,
            AgentRunner agentRunner,
            SkillRegistry skillRegistry,
            AIProviderManager providerManager,
            SecurityManager securityManager,
            StorageService storage) {
        this.config = config;
        this.gateway = gateway;
        this.channelManager = channelManager;
        this.agentRunner = agentRunner;
        this.skillRegistry = skillRegistry;
        this.providerManager = providerManager;
        this.securityManager = securityManager;
        this.storage = storage;
    }
    
    // Getters
    public OpenClawConfig getConfig() { return config; }
    public GatewayServer getGateway() { return gateway; }
    public ChannelManager getChannelManager() { return channelManager; }
    public AgentRunner getAgentRunner() { return agentRunner; }
    public SkillRegistry getSkillRegistry() { return skillRegistry; }
    public AIProviderManager getProviderManager() { return providerManager; }
    public SecurityManager getSecurityManager() { return securityManager; }
    public StorageService getStorage() { return storage; }
}
