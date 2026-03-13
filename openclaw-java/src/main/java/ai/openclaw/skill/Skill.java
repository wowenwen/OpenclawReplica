package ai.openclaw.skill;

/**
 * Skill interface.
 * 
 * Skills are modular plugins that extend the agent's capabilities.
 * Each skill can:
 * - Respond to specific commands
 * - Be triggered by keywords or patterns
 * - Execute custom logic
 * - Integrate with external services
 * 
 * Example skills:
 * - /weather - Get weather information
 * - /translate - Translate text
 * - /reminder - Set reminders
 * - /github - GitHub integration
 * - /calendar - Calendar management
 */
public interface Skill {
    
    /**
     * Get the skill name (used as command identifier).
     * 
     * @return the skill name
     */
    String getName();
    
    /**
     * Get a human-readable description of the skill.
     * 
     * @return the description
     */
    String getDescription();
    
    /**
     * Get the skill version.
     * 
     * @return the version string
     */
    String getVersion();
    
    /**
     * Get the skill category.
     * 
     * @return the category (e.g., "productivity", "entertainment", "integration")
     */
    String getCategory();
    
    /**
     * Check if this skill should be triggered by the given content.
     * 
     * @param content the message content
     * @return true if the skill should be triggered
     */
    boolean shouldTrigger(String content);
    
    /**
     * Execute the skill.
     * 
     * @param params the execution parameters
     * @return the skill result
     * @throws Exception if execution fails
     */
    String execute(Object params) throws Exception;
    
    /**
     * Get usage examples for the skill.
     * 
     * @return array of usage examples
     */
    default String[] getExamples() {
        return new String[] { "/" + getName() };
    }
    
    /**
     * Check if the skill requires authentication.
     * 
     * @return true if authentication is required
     */
    default boolean requiresAuth() {
        return false;
    }
    
    /**
     * Check if the skill is enabled.
     * 
     * @return true if enabled
     */
    default boolean isEnabled() {
        return true;
    }
}
