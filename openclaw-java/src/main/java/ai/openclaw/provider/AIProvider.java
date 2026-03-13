package ai.openclaw.provider;

/**
 * AI Provider interface.
 * 
 * Defines the interface for AI model providers.
 * OpenClaw supports multiple AI backends:
 * - OpenAI (GPT-4, GPT-3.5)
 * - Anthropic (Claude)
 * - Local models (Ollama, LM Studio)
 * - Custom endpoints
 */
public interface AIProvider {
    
    /**
     * Get the provider name.
     * 
     * @return the provider name
     */
    String getName();
    
    /**
     * Check if the provider is available.
     * 
     * @return true if available
     */
    boolean isAvailable();
    
    /**
     * Generate a response for the given prompt.
     * 
     * @param prompt the input prompt
     * @return the generated response
     * @throws Exception if generation fails
     */
    String generate(String prompt) throws Exception;
    
    /**
     * Generate a response with conversation history.
     * 
     * @param messages the conversation messages
     * @return the generated response
     * @throws Exception if generation fails
     */
    String generateWithHistory(java.util.List<ChatMessage> messages) throws Exception;
    
    /**
     * Stream a response for the given prompt.
     * 
     * @param prompt the input prompt
     * @param callback the callback for each chunk
     * @throws Exception if streaming fails
     */
    void streamGenerate(String prompt, StreamCallback callback) throws Exception;
    
    /**
     * Get the model identifier being used.
     * 
     * @return the model identifier
     */
    String getModel();
    
    /**
     * Set the model to use.
     * 
     * @param model the model identifier
     */
    void setModel(String model);
    
    /**
     * Stream callback interface.
     */
    interface StreamCallback {
        void onChunk(String chunk);
        void onComplete();
        void onError(Exception e);
    }
}
