package ai.openclaw.channel;

import ai.openclaw.config.OpenClawConfig;
import com.google.inject.Inject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Default implementation of ChannelManager.
 * 
 * Manages all channel adapters and provides message routing
 * between the gateway and various messaging platforms.
 */
public class DefaultChannelManager implements ChannelManager {
    
    private static final Logger LOG = LoggerFactory.getLogger(DefaultChannelManager.class);
    
    private final Map<String, ChannelAdapter> adapters = new ConcurrentHashMap<>();
    private final OpenClawConfig config;
    
    @Inject
    public DefaultChannelManager(OpenClawConfig config) {
        this.config = config;
    }
    
    @Override
    public void registerAdapter(ChannelAdapter adapter) {
        String type = adapter.getChannelType();
        if (adapters.containsKey(type)) {
            LOG.warn("Replacing existing adapter for channel type: {}", type);
        }
        adapters.put(type, adapter);
        LOG.info("Registered channel adapter: {} ({})", adapter.getDisplayName(), type);
    }
    
    @Override
    public void unregisterAdapter(String channelType) {
        ChannelAdapter removed = adapters.remove(channelType);
        if (removed != null) {
            removed.stop();
            LOG.info("Unregistered channel adapter: {}", channelType);
        }
    }
    
    @Override
    public Optional<ChannelAdapter> getAdapter(String channelType) {
        return Optional.ofNullable(adapters.get(channelType));
    }
    
    @Override
    public List<ChannelAdapter> getAllAdapters() {
        return new ArrayList<>(adapters.values());
    }
    
    @Override
    public void startAll() {
        LOG.info("Starting all channel adapters...");
        
        for (ChannelAdapter adapter : adapters.values()) {
            try {
                adapter.initialize();
                adapter.start();
                LOG.info("Started channel adapter: {}", adapter.getChannelType());
            } catch (Exception e) {
                LOG.error("Failed to start channel adapter: {}", adapter.getChannelType(), e);
            }
        }
    }
    
    @Override
    public void stopAll() {
        LOG.info("Stopping all channel adapters...");
        
        for (ChannelAdapter adapter : adapters.values()) {
            try {
                adapter.stop();
                LOG.info("Stopped channel adapter: {}", adapter.getChannelType());
            } catch (Exception e) {
                LOG.error("Error stopping channel adapter: {}", adapter.getChannelType(), e);
            }
        }
    }
    
    @Override
    public void sendMessage(String channelType, String userId, String message) {
        ChannelAdapter adapter = adapters.get(channelType);
        if (adapter == null) {
            LOG.error("No adapter found for channel type: {}", channelType);
            return;
        }
        
        try {
            adapter.sendMessage(userId, message);
            LOG.debug("Sent message to user {} on channel {}", userId, channelType);
        } catch (Exception e) {
            LOG.error("Failed to send message to user {} on channel {}", userId, channelType, e);
        }
    }
}
