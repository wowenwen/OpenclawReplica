package ai.openclaw.channel;

import java.util.List;
import java.util.Optional;

/**
 * Channel Manager interface.
 * 
 * Manages all channel adapters that connect OpenClaw to various
 * messaging platforms (WhatsApp, Telegram, Slack, Discord, etc.)
 */
public interface ChannelManager {
    
    /**
     * Register a channel adapter.
     * 
     * @param adapter the channel adapter to register
     */
    void registerAdapter(ChannelAdapter adapter);
    
    /**
     * Unregister a channel adapter.
     * 
     * @param channelType the type of channel to unregister
     */
    void unregisterAdapter(String channelType);
    
    /**
     * Get a channel adapter by type.
     * 
     * @param channelType the type of channel
     * @return the channel adapter if found
     */
    Optional<ChannelAdapter> getAdapter(String channelType);
    
    /**
     * Get all registered channel adapters.
     * 
     * @return list of all channel adapters
     */
    List<ChannelAdapter> getAllAdapters();
    
    /**
     * Start all channel adapters.
     */
    void startAll();
    
    /**
     * Stop all channel adapters.
     */
    void stopAll();
    
    /**
     * Send a message through a specific channel.
     * 
     * @param channelType the channel type
     * @param userId the target user ID
     * @param message the message to send
     */
    void sendMessage(String channelType, String userId, String message);
}
