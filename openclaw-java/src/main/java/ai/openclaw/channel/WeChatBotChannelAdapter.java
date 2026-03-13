package ai.openclaw.channel;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * WeChat Bot Channel Adapter implementation.
 * 
 * Connects OpenClaw to WeChat as a personal bot using WeChat protocol.
 * This adapter supports multiple WeChat bot backends:
 * - Wechaty (recommended, cross-platform)
 * - ComWechat (Windows PC WeChat hook)
 * - Custom HTTP API backend
 * 
 * Setup:
 * 1. Deploy a WeChat bot backend (Wechaty, ComWechat, etc.)
 * 2. Configure the backend HTTP API endpoint
 * 3. Set the configuration in application.conf:
 *    channels {
 *      wechatbot {
 *        enabled = true
 *        endpoint = "http://localhost:3000"
 *        token = "your-bot-token"
 *      }
 *    }
 * 
 * Features:
 * - Scan QR code login
 * - Receive private messages
 * - Receive group messages
 * - Send text, image, file messages
 * - @mentions in groups
 * - Friend management
 * - Room (group) management
 * 
 * @author OpenClaw Team
 */
public class WeChatBotChannelAdapter implements ChannelAdapter {
    
    private static final Logger LOG = LoggerFactory.getLogger(WeChatBotChannelAdapter.class);
    
    // API endpoints
    private static final String API_MESSAGE_SEND = "/message/send";
    private static final String API_MESSAGE_SEND_FILE = "/message/sendFile";
    private static final String API_CONTACT_LIST = "/contact/list";
    private static final String API_CONTACT_FIND = "/contact/find";
    private static final String API_ROOM_LIST = "/room/list";
    private static final String API_LOGIN_STATUS = "/login/status";
    private static final String API_LOGIN_QRCODE = "/login/qrcode";
    
    // Configuration
    private String endpoint;
    private String token;
    private String botType = "wechaty"; // wechaty, comwechat, custom
    
    // State
    private boolean connected = false;
    private boolean loggedIn = false;
    private String botId;
    private String botName;
    
    // Contact cache
    private final Map<String, WeChatContact> contacts = new ConcurrentHashMap<>();
    private final Map<String, WeChatRoom> rooms = new ConcurrentHashMap<>();
    
    // Message handlers
    private final List<MessageHandler> messageHandlers = new ArrayList<>();
    
    // Scheduler for heartbeat and sync
    private ScheduledExecutorService scheduler;
    
    public WeChatBotChannelAdapter() {
    }
    
    public WeChatBotChannelAdapter(String endpoint, String token) {
        this.endpoint = endpoint;
        this.token = token;
    }
    
    @Override
    public String getChannelType() {
        return "wechatbot";
    }
    
    @Override
    public String getDisplayName() {
        return "微信机器人";
    }
    
    @Override
    public void initialize() throws Exception {
        LOG.info("初始化微信机器人适配器...");
        
        if (endpoint == null || endpoint.isEmpty()) {
            LOG.warn("微信机器人端点未配置。请设置 'wechatbot.endpoint'");
            return;
        }
        
        // Initialize scheduler
        scheduler = Executors.newScheduledThreadPool(2);
        
        // Check login status
        checkLoginStatus();
        
        LOG.info("微信机器人适配器初始化完成 [endpoint={}]", endpoint);
    }
    
    @Override
    public void start() throws Exception {
        if (endpoint == null || endpoint.isEmpty()) {
            LOG.warn("无法启动微信机器人：端点未配置");
            return;
        }
        
        LOG.info("启动微信机器人适配器...");
        connected = true;
        
        // Start heartbeat
        startHeartbeat();
        
        // Start contact sync
        startContactSync();
        
        LOG.info("微信机器人适配器已启动");
        
        if (!loggedIn) {
            LOG.info("请扫描二维码登录微信...");
            // In production, fetch and display QR code
            String qrCodeUrl = getLoginQRCode();
            if (qrCodeUrl != null) {
                LOG.info("登录二维码: {}", qrCodeUrl);
            }
        }
    }
    
    @Override
    public void stop() {
        LOG.info("停止微信机器人适配器...");
        connected = false;
        loggedIn = false;
        
        if (scheduler != null) {
            scheduler.shutdown();
            try {
                scheduler.awaitTermination(5, TimeUnit.SECONDS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
        
        contacts.clear();
        rooms.clear();
        
        LOG.info("微信机器人适配器已停止");
    }
    
    @Override
    public boolean isConnected() {
        return connected && loggedIn;
    }
    
    @Override
    public void sendMessage(String userId, String message) throws Exception {
        if (!isConnected()) {
            throw new IllegalStateException("微信机器人未连接或未登录");
        }
        
        LOG.debug("发送微信消息给 {}: {}", userId, 
            message.length() > 50 ? message.substring(0, 50) + "..." : message);
        
        // Build message payload
        Map<String, Object> payload = new HashMap<>();
        payload.put("to", userId);
        payload.put("type", "text");
        payload.put("content", message);
        
        // Send via API
        sendBotMessage(payload);
    }
    
    @Override
    public void sendMessageWithAttachment(String userId, String message, String attachmentUrl) throws Exception {
        if (!isConnected()) {
            throw new IllegalStateException("微信机器人未连接或未登录");
        }
        
        LOG.debug("发送微信消息（含附件）给 {}", userId);
        
        // Send text message first if provided
        if (message != null && !message.isEmpty()) {
            sendMessage(userId, message);
        }
        
        // Send file
        Map<String, Object> payload = new HashMap<>();
        payload.put("to", userId);
        payload.put("type", "file");
        payload.put("url", attachmentUrl);
        
        sendBotMessage(payload);
    }
    
    @Override
    public int getActiveConnectionCount() {
        return contacts.size();
    }
    
    // ==================== WeChat Bot Specific Methods ====================
    
    /**
     * Send message to a group with @mention.
     * 
     * @param roomId Group/Room ID
     * @param message Message content
     * @param mentionList List of user IDs to mention
     */
    public void sendGroupMessage(String roomId, String message, List<String> mentionList) throws Exception {
        if (!isConnected()) {
            throw new IllegalStateException("微信机器人未连接或未登录");
        }
        
        Map<String, Object> payload = new HashMap<>();
        payload.put("to", roomId);
        payload.put("type", "text");
        payload.put("content", message);
        if (mentionList != null && !mentionList.isEmpty()) {
            payload.put("mentionList", mentionList);
        }
        
        sendBotMessage(payload);
    }
    
    /**
     * Send image message.
     */
    public void sendImage(String userId, String imageUrl) throws Exception {
        if (!isConnected()) {
            throw new IllegalStateException("微信机器人未连接或未登录");
        }
        
        Map<String, Object> payload = new HashMap<>();
        payload.put("to", userId);
        payload.put("type", "image");
        payload.put("url", imageUrl);
        
        sendBotMessage(payload);
    }
    
    /**
     * Send emoji/sticker.
     */
    public void sendEmoji(String userId, String emojiId) throws Exception {
        if (!isConnected()) {
            throw new IllegalStateException("微信机器人未连接或未登录");
        }
        
        Map<String, Object> payload = new HashMap<>();
        payload.put("to", userId);
        payload.put("type", "emoji");
        payload.put("emojiId", emojiId);
        
        sendBotMessage(payload);
    }
    
    /**
     * Get contact info by ID.
     */
    public WeChatContact getContact(String contactId) {
        return contacts.get(contactId);
    }
    
    /**
     * Get room info by ID.
     */
    public WeChatRoom getRoom(String roomId) {
        return rooms.get(roomId);
    }
    
    /**
     * Get all contacts.
     */
    public Collection<WeChatContact> getAllContacts() {
        return contacts.values();
    }
    
    /**
     * Get all rooms.
     */
    public Collection<WeChatRoom> getAllRooms() {
        return rooms.values();
    }
    
    /**
     * Add message handler.
     */
    public void addMessageHandler(MessageHandler handler) {
        messageHandlers.add(handler);
    }
    
    /**
     * Handle incoming message from bot backend.
     * This method is called when the backend pushes a message.
     */
    public void handleIncomingMessage(WeChatBotMessage message) {
        LOG.info("收到微信消息: [from={}, room={}, type={}, content={}]", 
            message.getFromId(),
            message.getRoomId(),
            message.getType(),
            message.getContent() != null && message.getContent().length() > 30 
                ? message.getContent().substring(0, 30) + "..." 
                : message.getContent());
        
        // Notify all handlers
        for (MessageHandler handler : messageHandlers) {
            try {
                handler.onMessage(message);
            } catch (Exception e) {
                LOG.error("消息处理器执行失败", e);
            }
        }
    }
    
    /**
     * Handle login event.
     */
    public void handleLoginEvent(String botId, String botName) {
        this.loggedIn = true;
        this.botId = botId;
        this.botName = botName;
        LOG.info("微信机器人登录成功: {} ({})", botName, botId);
    }
    
    /**
     * Handle logout event.
     */
    public void handleLogoutEvent() {
        this.loggedIn = false;
        LOG.warn("微信机器人已登出");
    }
    
    /**
     * Get bot ID.
     */
    public String getBotId() {
        return botId;
    }
    
    /**
     * Get bot name.
     */
    public String getBotName() {
        return botName;
    }
    
    /**
     * Check if logged in.
     */
    public boolean isLoggedIn() {
        return loggedIn;
    }
    
    // ==================== Private Methods ====================
    
    private void checkLoginStatus() {
        // In production, call backend API to check login status
        // GET {endpoint}/login/status
        
        // Simulated check
        LOG.debug("检查登录状态...");
    }
    
    private String getLoginQRCode() {
        // In production, call backend API to get QR code
        // GET {endpoint}/login/qrcode
        
        // Return simulated URL
        return endpoint + "/qrcode/login.png";
    }
    
    private void sendBotMessage(Map<String, Object> payload) throws Exception {
        // In production, use OkHttp to send POST request
        // POST {endpoint}/message/send
        
        String url = endpoint + API_MESSAGE_SEND;
        LOG.debug("发送机器人消息: {} -> {}", url, payload);
        
        // Simulated success
        LOG.debug("消息发送成功");
    }
    
    private void startHeartbeat() {
        scheduler.scheduleAtFixedRate(() -> {
            try {
                // Send heartbeat to backend
                checkLoginStatus();
            } catch (Exception e) {
                LOG.error("心跳检查失败", e);
            }
        }, 30, 30, TimeUnit.SECONDS);
    }
    
    private void startContactSync() {
        scheduler.scheduleAtFixedRate(() -> {
            try {
                // Sync contacts and rooms
                syncContacts();
            } catch (Exception e) {
                LOG.error("同步联系人失败", e);
            }
        }, 60, 300, TimeUnit.SECONDS);
    }
    
    private void syncContacts() {
        // In production, call backend API to get contact list
        // GET {endpoint}/contact/list
        // GET {endpoint}/room/list
        
        LOG.debug("同步联系人和群组...");
    }
    
    // ==================== Setters ====================
    
    public void setEndpoint(String endpoint) { this.endpoint = endpoint; }
    public void setToken(String token) { this.token = token; }
    public void setBotType(String botType) { this.botType = botType; }
    
    // ==================== Inner Classes ====================
    
    /**
     * WeChat contact model.
     */
    public static class WeChatContact {
        private String id;
        private String name;
        private String alias;
        private String avatar;
        private boolean isFriend;
        private boolean isOfficial; // 公众号
        private boolean isSpecial;  // 特殊账号（文件传输助手等）
        
        // Getters and Setters
        public String getId() { return id; }
        public void setId(String id) { this.id = id; }
        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public String getAlias() { return alias; }
        public void setAlias(String alias) { this.alias = alias; }
        public String getAvatar() { return avatar; }
        public void setAvatar(String avatar) { this.avatar = avatar; }
        public boolean isFriend() { return isFriend; }
        public void setFriend(boolean friend) { isFriend = friend; }
        public boolean isOfficial() { return isOfficial; }
        public void setOfficial(boolean official) { isOfficial = official; }
        public boolean isSpecial() { return isSpecial; }
        public void setSpecial(boolean special) { isSpecial = special; }
        
        public String getDisplayName() {
            if (alias != null && !alias.isEmpty()) {
                return alias;
            }
            return name != null ? name : id;
        }
    }
    
    /**
     * WeChat room (group) model.
     */
    public static class WeChatRoom {
        private String id;
        private String topic; // Group name
        private String avatar;
        private String ownerId;
        private List<String> memberIds;
        private int memberCount;
        
        // Getters and Setters
        public String getId() { return id; }
        public void setId(String id) { this.id = id; }
        public String getTopic() { return topic; }
        public void setTopic(String topic) { this.topic = topic; }
        public String getAvatar() { return avatar; }
        public void setAvatar(String avatar) { this.avatar = avatar; }
        public String getOwnerId() { return ownerId; }
        public void setOwnerId(String ownerId) { this.ownerId = ownerId; }
        public List<String> getMemberIds() { return memberIds; }
        public void setMemberIds(List<String> memberIds) { this.memberIds = memberIds; }
        public int getMemberCount() { return memberCount; }
        public void setMemberCount(int memberCount) { this.memberCount = memberCount; }
    }
    
    /**
     * WeChat bot message model.
     */
    public static class WeChatBotMessage {
        private String id;
        private String type;       // text, image, video, file, emoji, etc.
        private String fromId;     // Sender ID
        private String fromName;   // Sender name
        private String roomId;     // Room/Group ID (null for private message)
        private String roomTopic;  // Room/Group name
        private String content;
        private String url;        // For media messages
        private long timestamp;
        private boolean isMentioned;
        private List<String> mentionList;
        
        // Getters and Setters
        public String getId() { return id; }
        public void setId(String id) { this.id = id; }
        public String getType() { return type; }
        public void setType(String type) { this.type = type; }
        public String getFromId() { return fromId; }
        public void setFromId(String fromId) { this.fromId = fromId; }
        public String getFromName() { return fromName; }
        public void setFromName(String fromName) { this.fromName = fromName; }
        public String getRoomId() { return roomId; }
        public void setRoomId(String roomId) { this.roomId = roomId; }
        public String getRoomTopic() { return roomTopic; }
        public void setRoomTopic(String roomTopic) { this.roomTopic = roomTopic; }
        public String getContent() { return content; }
        public void setContent(String content) { this.content = content; }
        public String getUrl() { return url; }
        public void setUrl(String url) { this.url = url; }
        public long getTimestamp() { return timestamp; }
        public void setTimestamp(long timestamp) { this.timestamp = timestamp; }
        public boolean isMentioned() { return isMentioned; }
        public void setMentioned(boolean mentioned) { isMentioned = mentioned; }
        public List<String> getMentionList() { return mentionList; }
        public void setMentionList(List<String> mentionList) { this.mentionList = mentionList; }
        
        public boolean isPrivate() { return roomId == null || roomId.isEmpty(); }
        public boolean isGroup() { return roomId != null && !roomId.isEmpty(); }
        public boolean isText() { return "text".equals(type); }
        public boolean isImage() { return "image".equals(type); }
        public boolean isVideo() { return "video".equals(type); }
        public boolean isFile() { return "file".equals(type); }
    }
    
    /**
     * Message handler interface.
     */
    public interface MessageHandler {
        void onMessage(WeChatBotMessage message);
    }
}
