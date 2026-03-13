package ai.openclaw.agent;

import java.util.concurrent.CompletableFuture;

/**
 * Agent Runner interface.
 * 
 * The Agent Runner is responsible for processing messages through
 * the AI agent pipeline. It coordinates between:
 * - Incoming messages from channels
 * - Skill execution
 * - AI provider communication
 * - Response generation
 */
public interface AgentRunner {
    
    /**
     * Process a message from a user.
     * 
     * @param userId the user ID
     * @param channel the channel type
     * @param content the message content
     * @return a future containing the agent's response
     */
    CompletableFuture<String> processMessage(String userId, String channel, String content);
    
    /**
     * Process a message with context.
     * 
     * @param userId the user ID
     * @param channel the channel type
     * @param content the message content
     * @param context additional context for processing
     * @return a future containing the agent's response
     */
    CompletableFuture<String> processMessageWithContext(
        String userId, String channel, String content, AgentContext context);
    
    /**
     * Execute a skill for a user.
     * 
     * @param userId the user ID
     * @param skillName the skill to execute
     * @param params the skill parameters
     * @return a future containing the skill result
     */
    CompletableFuture<String> executeSkill(String userId, String skillName, Object params);
    
    /**
     * Get the agent status.
     * 
     * @return the current status
     */
    AgentStatus getStatus();
    
    /**
     * Shutdown the agent runner.
     */
    void shutdown();
}
