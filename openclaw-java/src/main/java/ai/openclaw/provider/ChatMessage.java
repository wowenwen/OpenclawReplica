package ai.openclaw.provider;

/**
 * Chat message for conversation history.
 */
public class ChatMessage {
    
    private final String role;
    private final String content;
    
    public ChatMessage(String role, String content) {
        this.role = role;
        this.content = content;
    }
    
    public static ChatMessage system(String content) {
        return new ChatMessage("system", content);
    }
    
    public static ChatMessage user(String content) {
        return new ChatMessage("user", content);
    }
    
    public static ChatMessage assistant(String content) {
        return new ChatMessage("assistant", content);
    }
    
    public String getRole() { return role; }
    public String getContent() { return content; }
    
    @Override
    public String toString() {
        return "ChatMessage{role='" + role + "', content='" + 
            (content != null && content.length() > 50 ? content.substring(0, 50) + "..." : content) + "'}";
    }
}
