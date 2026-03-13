package ai.openclaw.plugin;

/**
 * Plugin Manager interface.
 * 
 * Manages plugins that extend OpenClaw functionality.
 * Plugins can add:
 * - New channel adapters
 * - New skills
 * - New AI providers
 * - Custom HTTP endpoints
 * - Background tasks
 */
public interface PluginManager {
    
    /**
     * Load plugins from the configured directory.
     */
    void loadPlugins();
    
    /**
     * Load a plugin from a specific path.
     * 
     * @param path the plugin path (JAR file or directory)
     */
    void loadPlugin(String path);
    
    /**
     * Register a plugin.
     * 
     * @param plugin the plugin to register
     */
    void registerPlugin(Plugin plugin);
    
    /**
     * Unregister a plugin.
     * 
     * @param name the plugin name
     */
    void unregisterPlugin(String name);
    
    /**
     * Get a plugin by name.
     * 
     * @param name the plugin name
     * @return the plugin if found
     */
    java.util.Optional<Plugin> getPlugin(String name);
    
    /**
     * Get all registered plugins.
     * 
     * @return list of plugins
     */
    java.util.List<Plugin> getAllPlugins();
    
    /**
     * Enable a plugin.
     * 
     * @param name the plugin name
     */
    void enablePlugin(String name);
    
    /**
     * Disable a plugin.
     * 
     * @param name the plugin name
     */
    void disablePlugin(String name);
}
