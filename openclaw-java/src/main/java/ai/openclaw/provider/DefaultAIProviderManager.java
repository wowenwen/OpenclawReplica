package ai.openclaw.provider;

import ai.openclaw.config.OpenClawConfig;
import com.google.inject.Inject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Default implementation of AIProviderManager.
 * 
 * Manages AI providers and routes requests appropriately.
 */
public class DefaultAIProviderManager implements AIProviderManager {
    
    private static final Logger LOG = LoggerFactory.getLogger(DefaultAIProviderManager.class);
    
    private final Map<String, AIProvider> providers = new ConcurrentHashMap<>();
    private final OpenClawConfig config;
    private String defaultProvider;
    
    @Inject
    public DefaultAIProviderManager(OpenClawConfig config) {
        this.config = config;
        this.defaultProvider = config.getDefaultProvider();
        
        // Initialize default providers
        initializeProviders();
    }
    
    private void initializeProviders() {
        LOG.info("Initializing AI providers...");
        
        // Register OpenAI provider
        var openaiConfig = config.getProviders().get("openai");
        if (openaiConfig != null) {
            registerProvider(new OpenAIProvider(openaiConfig));
        }
        
        // Register Anthropic provider
        var anthropicConfig = config.getProviders().get("anthropic");
        if (anthropicConfig != null) {
            registerProvider(new AnthropicProvider(anthropicConfig));
        }
        
        // Register local provider (Ollama, etc.)
        var localConfig = config.getProviders().get("local");
        if (localConfig != null) {
            registerProvider(new LocalProvider(localConfig));
        }
        
        // Register mock provider for testing
        registerProvider(new MockProvider());
        
        LOG.info("Initialized {} AI providers", providers.size());
    }
    
    @Override
    public void registerProvider(AIProvider provider) {
        providers.put(provider.getName(), provider);
        LOG.info("Registered AI provider: {} (model: {})", provider.getName(), provider.getModel());
    }
    
    @Override
    public Optional<AIProvider> getProvider(String name) {
        return Optional.ofNullable(providers.get(name));
    }
    
    @Override
    public List<AIProvider> getAllProviders() {
        return new ArrayList<>(providers.values());
    }
    
    @Override
    public String generateResponse(String providerName, String prompt) {
        AIProvider provider = providers.get(providerName);
        if (provider == null) {
            LOG.warn("Provider not found: {}, using default", providerName);
            provider = providers.get(defaultProvider);
        }
        
        if (provider == null) {
            LOG.error("No AI provider available");
            return "No AI provider is configured. Please set up an AI provider in the configuration.";
        }
        
        try {
            return provider.generate(prompt);
        } catch (Exception e) {
            LOG.error("Error generating response with provider: {}", providerName, e);
            return "I encountered an error while processing your request. Please try again.";
        }
    }
    
    @Override
    public String generateResponse(String prompt) {
        return generateResponse(defaultProvider, prompt);
    }
    
    @Override
    public void setDefaultProvider(String providerName) {
        if (providers.containsKey(providerName)) {
            this.defaultProvider = providerName;
            LOG.info("Default provider set to: {}", providerName);
        } else {
            LOG.warn("Cannot set default provider: {} not found", providerName);
        }
    }
    
    @Override
    public String getDefaultProvider() {
        return defaultProvider;
    }
}

/**
 * OpenAI Provider implementation.
 */
class OpenAIProvider implements AIProvider {
    private final OpenClawConfig.ProviderConfig config;
    private String model;
    
    public OpenAIProvider(OpenClawConfig.ProviderConfig config) {
        this.config = config;
        this.model = config.getModel();
    }
    
    @Override
    public String getName() { return "openai"; }
    
    @Override
    public boolean isAvailable() {
        return config.getApiKey() != null && !config.getApiKey().isEmpty();
    }
    
    @Override
    public String generate(String prompt) throws Exception {
        // In production, use OkHttp to call OpenAI API
        if (!isAvailable()) {
            return "OpenAI API key not configured. Set the OPENAI_API_KEY environment variable.";
        }
        
        // Simulated response for demo
        return "This is a simulated OpenAI response. Configure your API key for real responses.";
    }
    
    @Override
    public String generateWithHistory(List<ChatMessage> messages) throws Exception {
        // Combine messages into a single prompt
        StringBuilder sb = new StringBuilder();
        for (ChatMessage msg : messages) {
            sb.append(msg.getRole()).append(": ").append(msg.getContent()).append("\n");
        }
        return generate(sb.toString());
    }
    
    @Override
    public void streamGenerate(String prompt, StreamCallback callback) throws Exception {
        // Simulate streaming
        String response = generate(prompt);
        callback.onChunk(response);
        callback.onComplete();
    }
    
    @Override
    public String getModel() { return model; }
    
    @Override
    public void setModel(String model) { this.model = model; }
}

/**
 * Anthropic Provider implementation.
 */
class AnthropicProvider implements AIProvider {
    private final OpenClawConfig.ProviderConfig config;
    private String model;
    
    public AnthropicProvider(OpenClawConfig.ProviderConfig config) {
        this.config = config;
        this.model = "claude-3-opus-20240229";
    }
    
    @Override
    public String getName() { return "anthropic"; }
    
    @Override
    public boolean isAvailable() {
        return config.getApiKey() != null && !config.getApiKey().isEmpty();
    }
    
    @Override
    public String generate(String prompt) throws Exception {
        if (!isAvailable()) {
            return "Anthropic API key not configured. Set the ANTHROPIC_API_KEY environment variable.";
        }
        return "This is a simulated Anthropic response. Configure your API key for real responses.";
    }
    
    @Override
    public String generateWithHistory(List<ChatMessage> messages) throws Exception {
        StringBuilder sb = new StringBuilder();
        for (ChatMessage msg : messages) {
            sb.append(msg.getRole()).append(": ").append(msg.getContent()).append("\n");
        }
        return generate(sb.toString());
    }
    
    @Override
    public void streamGenerate(String prompt, StreamCallback callback) throws Exception {
        String response = generate(prompt);
        callback.onChunk(response);
        callback.onComplete();
    }
    
    @Override
    public String getModel() { return model; }
    
    @Override
    public void setModel(String model) { this.model = model; }
}

/**
 * Local Provider implementation (Ollama, LM Studio, etc.)
 */
class LocalProvider implements AIProvider {
    private final OpenClawConfig.ProviderConfig config;
    private String model;
    
    public LocalProvider(OpenClawConfig.ProviderConfig config) {
        this.config = config;
        this.model = "llama2";
    }
    
    @Override
    public String getName() { return "local"; }
    
    @Override
    public boolean isAvailable() {
        // Check if local endpoint is reachable
        return true;
    }
    
    @Override
    public String generate(String prompt) throws Exception {
        // In production, call local Ollama/LM Studio API
        return "This is a simulated local model response. Run Ollama locally for real responses.";
    }
    
    @Override
    public String generateWithHistory(List<ChatMessage> messages) throws Exception {
        StringBuilder sb = new StringBuilder();
        for (ChatMessage msg : messages) {
            sb.append(msg.getRole()).append(": ").append(msg.getContent()).append("\n");
        }
        return generate(sb.toString());
    }
    
    @Override
    public void streamGenerate(String prompt, StreamCallback callback) throws Exception {
        String response = generate(prompt);
        callback.onChunk(response);
        callback.onComplete();
    }
    
    @Override
    public String getModel() { return model; }
    
    @Override
    public void setModel(String model) { this.model = model; }
}

/**
 * Mock Provider for testing and demo.
 */
class MockProvider implements AIProvider {
    private String model = "mock-model";
    
    @Override
    public String getName() { return "mock"; }
    
    @Override
    public boolean isAvailable() { return true; }
    
    @Override
    public String generate(String prompt) throws Exception {
        // Simulate AI response
        if (prompt.toLowerCase().contains("hello") || prompt.toLowerCase().contains("hi")) {
            return "Hello! I'm OpenClaw, your personal AI assistant. How can I help you today?";
        }
        
        if (prompt.toLowerCase().contains("help")) {
            return "I'm here to help! You can ask me questions, use commands like /help to see available skills, " +
                   "or just chat with me. What would you like to do?";
        }
        
        if (prompt.toLowerCase().contains("who are you")) {
            return "I'm OpenClaw, a self-hosted AI assistant running on your own infrastructure. " +
                   "I can help with various tasks through my skills system. Try /help to see what I can do!";
        }
        
        // Default response
        return "I understand you said: \"" + 
            (prompt.length() > 100 ? prompt.substring(0, 100) + "..." : prompt) + 
            "\"\n\nTo get real AI responses, configure an AI provider (OpenAI, Anthropic, or local model).";
    }
    
    @Override
    public String generateWithHistory(List<ChatMessage> messages) throws Exception {
        // Get the last user message
        for (int i = messages.size() - 1; i >= 0; i--) {
            if ("user".equals(messages.get(i).getRole())) {
                return generate(messages.get(i).getContent());
            }
        }
        return generate("Hello");
    }
    
    @Override
    public void streamGenerate(String prompt, StreamCallback callback) throws Exception {
        String response = generate(prompt);
        // Simulate word-by-word streaming
        String[] words = response.split(" ");
        for (String word : words) {
            callback.onChunk(word + " ");
            Thread.sleep(50);
        }
        callback.onComplete();
    }
    
    @Override
    public String getModel() { return model; }
    
    @Override
    public void setModel(String model) { this.model = model; }
}
