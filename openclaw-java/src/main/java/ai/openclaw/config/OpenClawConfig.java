package ai.openclaw.config;

import java.util.HashMap;
import java.util.Map;

/**
 * OpenClaw configuration class.
 * 
 * This class holds all configuration settings for the OpenClaw gateway,
 * including server settings, security options, AI provider configurations,
 * and channel adapter settings.
 */
public class OpenClawConfig {
    
    // Server settings
    private String host = "0.0.0.0";
    private int port = 8080;
    private boolean sslEnabled = false;
    private String sslCertPath;
    private String sslKeyPath;
    
    // Security settings
    private String gatewayToken;
    private boolean authenticationRequired = true;
    private long sessionTimeout = 3600000; // 1 hour
    private int maxConnections = 1000;
    
    // Debug settings
    private boolean debug = false;
    private boolean traceEnabled = false;
    
    // AI Provider settings
    private Map<String, ProviderConfig> providers = new HashMap<>();
    private String defaultProvider = "openai";
    
    // Channel settings
    private Map<String, ChannelConfig> channels = new HashMap<>();
    
    // Storage settings
    private String storagePath = "./data/openclaw";
    private long maxStorageSize = 1024 * 1024 * 1024; // 1GB
    
    // Skill settings
    private String skillsPath = "./skills";
    private boolean autoUpdateSkills = true;
    
    // Agent settings
    private int maxAgentThreads = 10;
    private long agentTimeout = 60000; // 60 seconds
    private int maxMessageLength = 10000;
    
    // Rate limiting
    private int rateLimitRequests = 100;
    private int rateLimitWindow = 60000; // 1 minute
    
    public OpenClawConfig() {
        // Initialize default provider configs
        providers.put("openai", new ProviderConfig("openai", "https://api.openai.com/v1"));
        providers.put("anthropic", new ProviderConfig("anthropic", "https://api.anthropic.com/v1"));
        providers.put("local", new ProviderConfig("local", "http://localhost:11434/v1"));
    }
    
    // Getters and Setters
    
    public String getHost() {
        return host;
    }
    
    public void setHost(String host) {
        this.host = host;
    }
    
    public int getPort() {
        return port;
    }
    
    public void setPort(int port) {
        this.port = port;
    }
    
    public boolean isSslEnabled() {
        return sslEnabled;
    }
    
    public void setSslEnabled(boolean sslEnabled) {
        this.sslEnabled = sslEnabled;
    }
    
    public String getSslCertPath() {
        return sslCertPath;
    }
    
    public void setSslCertPath(String sslCertPath) {
        this.sslCertPath = sslCertPath;
    }
    
    public String getSslKeyPath() {
        return sslKeyPath;
    }
    
    public void setSslKeyPath(String sslKeyPath) {
        this.sslKeyPath = sslKeyPath;
    }
    
    public String getGatewayToken() {
        return gatewayToken;
    }
    
    public void setGatewayToken(String gatewayToken) {
        this.gatewayToken = gatewayToken;
    }
    
    public boolean isAuthenticationRequired() {
        return authenticationRequired;
    }
    
    public void setAuthenticationRequired(boolean authenticationRequired) {
        this.authenticationRequired = authenticationRequired;
    }
    
    public long getSessionTimeout() {
        return sessionTimeout;
    }
    
    public void setSessionTimeout(long sessionTimeout) {
        this.sessionTimeout = sessionTimeout;
    }
    
    public int getMaxConnections() {
        return maxConnections;
    }
    
    public void setMaxConnections(int maxConnections) {
        this.maxConnections = maxConnections;
    }
    
    public boolean isDebug() {
        return debug;
    }
    
    public void setDebug(boolean debug) {
        this.debug = debug;
    }
    
    public boolean isTraceEnabled() {
        return traceEnabled;
    }
    
    public void setTraceEnabled(boolean traceEnabled) {
        this.traceEnabled = traceEnabled;
    }
    
    public Map<String, ProviderConfig> getProviders() {
        return providers;
    }
    
    public void setProviders(Map<String, ProviderConfig> providers) {
        this.providers = providers;
    }
    
    public String getDefaultProvider() {
        return defaultProvider;
    }
    
    public void setDefaultProvider(String defaultProvider) {
        this.defaultProvider = defaultProvider;
    }
    
    public Map<String, ChannelConfig> getChannels() {
        return channels;
    }
    
    public void setChannels(Map<String, ChannelConfig> channels) {
        this.channels = channels;
    }
    
    public String getStoragePath() {
        return storagePath;
    }
    
    public void setStoragePath(String storagePath) {
        this.storagePath = storagePath;
    }
    
    public long getMaxStorageSize() {
        return maxStorageSize;
    }
    
    public void setMaxStorageSize(long maxStorageSize) {
        this.maxStorageSize = maxStorageSize;
    }
    
    public String getSkillsPath() {
        return skillsPath;
    }
    
    public void setSkillsPath(String skillsPath) {
        this.skillsPath = skillsPath;
    }
    
    public boolean isAutoUpdateSkills() {
        return autoUpdateSkills;
    }
    
    public void setAutoUpdateSkills(boolean autoUpdateSkills) {
        this.autoUpdateSkills = autoUpdateSkills;
    }
    
    public int getMaxAgentThreads() {
        return maxAgentThreads;
    }
    
    public void setMaxAgentThreads(int maxAgentThreads) {
        this.maxAgentThreads = maxAgentThreads;
    }
    
    public long getAgentTimeout() {
        return agentTimeout;
    }
    
    public void setAgentTimeout(long agentTimeout) {
        this.agentTimeout = agentTimeout;
    }
    
    public int getMaxMessageLength() {
        return maxMessageLength;
    }
    
    public void setMaxMessageLength(int maxMessageLength) {
        this.maxMessageLength = maxMessageLength;
    }
    
    public int getRateLimitRequests() {
        return rateLimitRequests;
    }
    
    public void setRateLimitRequests(int rateLimitRequests) {
        this.rateLimitRequests = rateLimitRequests;
    }
    
    public int getRateLimitWindow() {
        return rateLimitWindow;
    }
    
    public void setRateLimitWindow(int rateLimitWindow) {
        this.rateLimitWindow = rateLimitWindow;
    }
    
    /**
     * AI Provider configuration
     */
    public static class ProviderConfig {
        private String name;
        private String endpoint;
        private String apiKey;
        private String model = "gpt-4";
        private int maxTokens = 4096;
        private double temperature = 0.7;
        private int timeout = 60000;
        
        public ProviderConfig() {}
        
        public ProviderConfig(String name, String endpoint) {
            this.name = name;
            this.endpoint = endpoint;
        }
        
        // Getters and setters
        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public String getEndpoint() { return endpoint; }
        public void setEndpoint(String endpoint) { this.endpoint = endpoint; }
        public String getApiKey() { return apiKey; }
        public void setApiKey(String apiKey) { this.apiKey = apiKey; }
        public String getModel() { return model; }
        public void setModel(String model) { this.model = model; }
        public int getMaxTokens() { return maxTokens; }
        public void setMaxTokens(int maxTokens) { this.maxTokens = maxTokens; }
        public double getTemperature() { return temperature; }
        public void setTemperature(double temperature) { this.temperature = temperature; }
        public int getTimeout() { return timeout; }
        public void setTimeout(int timeout) { this.timeout = timeout; }
    }
    
    /**
     * Channel adapter configuration
     */
    public static class ChannelConfig {
        private String name;
        private String type;
        private boolean enabled = true;
        private Map<String, String> properties = new HashMap<>();
        
        public ChannelConfig() {}
        
        public ChannelConfig(String name, String type) {
            this.name = name;
            this.type = type;
        }
        
        // Getters and setters
        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public String getType() { return type; }
        public void setType(String type) { this.type = type; }
        public boolean isEnabled() { return enabled; }
        public void setEnabled(boolean enabled) { this.enabled = enabled; }
        public Map<String, String> getProperties() { return properties; }
        public void setProperties(Map<String, String> properties) { this.properties = properties; }
    }
}
