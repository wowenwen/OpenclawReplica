package ai.openclaw.plugin;

/**
 * Plugin interface.
 * 
 * Plugins are extensions that can be loaded at runtime
 * to add new functionality to OpenClaw.
 */
public interface Plugin {
    
    /**
     * Get the plugin name.
     * 
     * @return the plugin name
     */
    String getName();
    
    /**
     * Get the plugin version.
     * 
     * @return the version string
     */
    String getVersion();
    
    /**
     * Get the plugin description.
     * 
     * @return the description
     */
    String getDescription();
    
    /**
     * Get the plugin author.
     * 
     * @return the author name
     */
    String getAuthor();
    
    /**
     * Initialize the plugin.
     * 
     * @param context the plugin context
     * @throws Exception if initialization fails
     */
    void initialize(PluginContext context) throws Exception;
    
    /**
     * Start the plugin.
     * 
     * @throws Exception if startup fails
     */
    void start() throws Exception;
    
    /**
     * Stop the plugin.
     */
    void stop();
    
    /**
     * Check if the plugin is enabled.
     * 
     * @return true if enabled
     */
    boolean isEnabled();
}
