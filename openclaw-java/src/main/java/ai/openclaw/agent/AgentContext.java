package ai.openclaw.agent;

import java.util.HashMap;
import java.util.Map;

/**
 * Agent context for message processing.
 * 
 * Contains all contextual information needed for processing
 * a message through the AI agent pipeline.
 */
public class AgentContext {
    
    private String conversationId;
    private String parentMessageId;
    private Map<String, Object> metadata;
    private Map<String, String> attachments;
    private long timestamp;
    private String language;
    private String timezone;
    
    public AgentContext() {
        this.metadata = new HashMap<>();
        this.attachments = new HashMap<>();
        this.timestamp = System.currentTimeMillis();
    }
    
    // Builder pattern for convenience
    public static AgentContext create() {
        return new AgentContext();
    }
    
    public AgentContext conversationId(String conversationId) {
        this.conversationId = conversationId;
        return this;
    }
    
    public AgentContext parentMessageId(String parentMessageId) {
        this.parentMessageId = parentMessageId;
        return this;
    }
    
    public AgentContext metadata(String key, Object value) {
        this.metadata.put(key, value);
        return this;
    }
    
    public AgentContext attachment(String name, String url) {
        this.attachments.put(name, url);
        return this;
    }
    
    public AgentContext language(String language) {
        this.language = language;
        return this;
    }
    
    public AgentContext timezone(String timezone) {
        this.timezone = timezone;
        return this;
    }
    
    // Getters
    public String getConversationId() { return conversationId; }
    public String getParentMessageId() { return parentMessageId; }
    public Map<String, Object> getMetadata() { return metadata; }
    public Map<String, String> getAttachments() { return attachments; }
    public long getTimestamp() { return timestamp; }
    public String getLanguage() { return language; }
    public String getTimezone() { return timezone; }
    
    // Setters
    public void setConversationId(String conversationId) { this.conversationId = conversationId; }
    public void setParentMessageId(String parentMessageId) { this.parentMessageId = parentMessageId; }
    public void setMetadata(Map<String, Object> metadata) { this.metadata = metadata; }
    public void setAttachments(Map<String, String> attachments) { this.attachments = attachments; }
    public void setTimestamp(long timestamp) { this.timestamp = timestamp; }
    public void setLanguage(String language) { this.language = language; }
    public void setTimezone(String timezone) { this.timezone = timezone; }
}
