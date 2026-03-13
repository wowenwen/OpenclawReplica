package ai.openclaw.channel;

/**
 * Channel Adapter interface.
 * 
 * A Channel Adapter takes messages from various messaging platforms
 * and normalizes them for processing by the OpenClaw gateway.
 * 
 * Each adapter handles:
 * - Connection to the messaging platform
 * - Message normalization and extraction
 * - Attachment handling
 * - Sending responses back to the platform
 * 
 * Supported channels:
 * - WhatsApp
 * - Telegram
 * - Slack
 * - Discord
 * - Microsoft Teams
 * - iMessage
 * - Signal
 * - Matrix
 * - IRC
 * - Web Chat
 */
public interface ChannelAdapter {
    
    /**
     * Get the channel type identifier.
     * 
     * @return the channel type (e.g., "telegram", "whatsapp", "slack")
     */
    String getChannelType();
    
    /**
     * Get the display name for this channel.
     * 
     * @return the display name
     */
    String getDisplayName();
    
    /**
     * Initialize the channel adapter.
     * 
     * @throws Exception if initialization fails
     */
    void initialize() throws Exception;
    
    /**
     * Start the channel adapter.
     * 
     * @throws Exception if startup fails
     */
    void start() throws Exception;
    
    /**
     * Stop the channel adapter.
     */
    void stop();
    
    /**
     * Check if the channel is connected.
     * 
     * @return true if connected
     */
    boolean isConnected();
    
    /**
     * Send a message to a user.
     * 
     * @param userId the target user ID
     * @param message the message content
     * @throws Exception if sending fails
     */
    void sendMessage(String userId, String message) throws Exception;
    
    /**
     * Send a message with an attachment.
     * 
     * @param userId the target user ID
     * @param message the message content
     * @param attachmentUrl URL of the attachment
     * @throws Exception if sending fails
     */
    void sendMessageWithAttachment(String userId, String message, String attachmentUrl) throws Exception;
    
    /**
     * Get the number of active connections.
     * 
     * @return active connection count
     */
    int getActiveConnectionCount();
}
