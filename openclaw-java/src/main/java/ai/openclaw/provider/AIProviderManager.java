package ai.openclaw.provider;

import java.util.List;
import java.util.Optional;

/**
 * AI Provider Manager interface.
 * 
 * Manages multiple AI providers and routes requests
 * to the appropriate backend.
 */
public interface AIProviderManager {
    
    /**
     * Register an AI provider.
     * 
     * @param provider the provider to register
     */
    void registerProvider(AIProvider provider);
    
    /**
     * Get a provider by name.
     * 
     * @param name the provider name
     * @return the provider if found
     */
    Optional<AIProvider> getProvider(String name);
    
    /**
     * Get all registered providers.
     * 
     * @return list of providers
     */
    List<AIProvider> getAllProviders();
    
    /**
     * Generate a response using the specified provider.
     * 
     * @param providerName the provider name
     * @param prompt the input prompt
     * @return the generated response
     */
    String generateResponse(String providerName, String prompt);
    
    /**
     * Generate a response using the default provider.
     * 
     * @param prompt the input prompt
     * @return the generated response
     */
    String generateResponse(String prompt);
    
    /**
     * Set the default provider.
     * 
     * @param providerName the provider name
     */
    void setDefaultProvider(String providerName);
    
    /**
     * Get the default provider name.
     * 
     * @return the default provider name
     */
    String getDefaultProvider();
}
