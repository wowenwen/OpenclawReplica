package ai.openclaw.storage;

/**
 * Storage Service interface.
 * 
 * Provides persistent storage for OpenClaw data:
 * - Conversation history
 * - User preferences
 * - Skill data
 * - Configuration
 */
public interface StorageService {
    
    /**
     * Initialize the storage service.
     * 
     * @throws Exception if initialization fails
     */
    void initialize() throws Exception;
    
    /**
     * Store a key-value pair.
     * 
     * @param key the key
     * @param value the value
     */
    void put(String key, byte[] value);
    
    /**
     * Retrieve a value by key.
     * 
     * @param key the key
     * @return the value, or null if not found
     */
    byte[] get(String key);
    
    /**
     * Delete a key.
     * 
     * @param key the key to delete
     */
    void delete(String key);
    
    /**
     * Check if a key exists.
     * 
     * @param key the key
     * @return true if exists
     */
    boolean exists(String key);
    
    /**
     * List all keys with a prefix.
     * 
     * @param prefix the key prefix
     * @return list of matching keys
     */
    java.util.List<String> listKeys(String prefix);
    
    /**
     * Close the storage service.
     */
    void close();
}
