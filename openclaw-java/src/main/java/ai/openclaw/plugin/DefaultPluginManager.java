package ai.openclaw.plugin;

import ai.openclaw.agent.AgentRunner;
import ai.openclaw.channel.ChannelManager;
import ai.openclaw.config.OpenClawConfig;
import ai.openclaw.gateway.GatewayServer;
import ai.openclaw.provider.AIProviderManager;
import ai.openclaw.security.SecurityManager;
import ai.openclaw.skill.SkillRegistry;
import ai.openclaw.storage.StorageService;
import com.google.inject.Inject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.net.URL;
import java.net.URLClassLoader;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;

/**
 * Default implementation of PluginManager.
 * 
 * Loads and manages plugins from JAR files.
 */
public class DefaultPluginManager implements PluginManager {
    
    private static final Logger LOG = LoggerFactory.getLogger(DefaultPluginManager.class);
    
    private final Map<String, Plugin> plugins = new ConcurrentHashMap<>();
    private final Map<String, Boolean> pluginStates = new ConcurrentHashMap<>();
    
    private final OpenClawConfig config;
    private final GatewayServer gateway;
    private final ChannelManager channelManager;
    private final AgentRunner agentRunner;
    private final SkillRegistry skillRegistry;
    private final AIProviderManager providerManager;
    private final SecurityManager securityManager;
    private final StorageService storage;
    
    @Inject
    public DefaultPluginManager(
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
    
    @Override
    public void loadPlugins() {
        String skillsPath = config.getSkillsPath();
        File pluginsDir = new File(skillsPath);
        
        if (!pluginsDir.exists()) {
            LOG.info("Plugins directory does not exist: {}", skillsPath);
            return;
        }
        
        LOG.info("Loading plugins from: {}", skillsPath);
        
        File[] files = pluginsDir.listFiles((dir, name) -> name.endsWith(".jar"));
        if (files == null || files.length == 0) {
            LOG.info("No plugin JARs found in: {}", skillsPath);
            return;
        }
        
        for (File jarFile : files) {
            try {
                loadPlugin(jarFile.getAbsolutePath());
            } catch (Exception e) {
                LOG.error("Failed to load plugin: {}", jarFile.getName(), e);
            }
        }
    }
    
    @Override
    public void loadPlugin(String path) {
        LOG.info("Loading plugin from: {}", path);
        
        try {
            File file = new File(path);
            URL jarUrl = file.toURI().toURL();
            URLClassLoader classLoader = new URLClassLoader(new URL[]{jarUrl}, getClass().getClassLoader());
            
            // Scan for plugin classes
            try (JarFile jarFile = new JarFile(file)) {
                Enumeration<JarEntry> entries = jarFile.entries();
                
                while (entries.hasMoreElements()) {
                    JarEntry entry = entries.nextElement();
                    
                    if (entry.getName().endsWith(".class")) {
                        String className = entry.getName()
                            .replace('/', '.')
                            .replace(".class", "");
                        
                        try {
                            Class<?> clazz = classLoader.loadClass(className);
                            
                            if (Plugin.class.isAssignableFrom(clazz) && !clazz.isInterface()) {
                                Plugin plugin = (Plugin) clazz.getDeclaredConstructor().newInstance();
                                registerPlugin(plugin);
                            }
                        } catch (Exception e) {
                            // Not a plugin class, skip
                        }
                    }
                }
            }
            
        } catch (Exception e) {
            LOG.error("Failed to load plugin from: {}", path, e);
        }
    }
    
    @Override
    public void registerPlugin(Plugin plugin) {
        String name = plugin.getName();
        
        if (plugins.containsKey(name)) {
            LOG.warn("Plugin already registered: {}", name);
            return;
        }
        
        plugins.put(name, plugin);
        pluginStates.put(name, false);
        
        LOG.info("Registered plugin: {} v{} by {}", name, plugin.getVersion(), plugin.getAuthor());
        
        // Auto-enable the plugin
        try {
            enablePlugin(name);
        } catch (Exception e) {
            LOG.error("Failed to enable plugin: {}", name, e);
        }
    }
    
    @Override
    public void unregisterPlugin(String name) {
        Plugin plugin = plugins.get(name);
        if (plugin != null) {
            if (plugin.isEnabled()) {
                plugin.stop();
            }
            plugins.remove(name);
            pluginStates.remove(name);
            LOG.info("Unregistered plugin: {}", name);
        }
    }
    
    @Override
    public Optional<Plugin> getPlugin(String name) {
        return Optional.ofNullable(plugins.get(name));
    }
    
    @Override
    public List<Plugin> getAllPlugins() {
        return new ArrayList<>(plugins.values());
    }
    
    @Override
    public void enablePlugin(String name) {
        Plugin plugin = plugins.get(name);
        if (plugin == null) {
            LOG.warn("Plugin not found: {}", name);
            return;
        }
        
        if (plugin.isEnabled()) {
            LOG.debug("Plugin already enabled: {}", name);
            return;
        }
        
        try {
            // Create plugin context
            PluginContext context = new PluginContext(
                config, gateway, channelManager, agentRunner,
                skillRegistry, providerManager, securityManager, storage
            );
            
            plugin.initialize(context);
            plugin.start();
            pluginStates.put(name, true);
            
            LOG.info("Enabled plugin: {} v{}", name, plugin.getVersion());
            
        } catch (Exception e) {
            LOG.error("Failed to enable plugin: {}", name, e);
            throw new RuntimeException("Failed to enable plugin: " + name, e);
        }
    }
    
    @Override
    public void disablePlugin(String name) {
        Plugin plugin = plugins.get(name);
        if (plugin == null) {
            LOG.warn("Plugin not found: {}", name);
            return;
        }
        
        if (!plugin.isEnabled()) {
            LOG.debug("Plugin already disabled: {}", name);
            return;
        }
        
        try {
            plugin.stop();
            pluginStates.put(name, false);
            LOG.info("Disabled plugin: {}", name);
            
        } catch (Exception e) {
            LOG.error("Failed to disable plugin: {}", name, e);
        }
    }
}
