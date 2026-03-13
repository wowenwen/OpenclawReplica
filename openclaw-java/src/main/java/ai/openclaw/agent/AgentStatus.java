package ai.openclaw.agent;

/**
 * Agent status enumeration.
 */
public enum AgentStatus {
    /**
     * Agent is starting up.
     */
    STARTING,
    
    /**
     * Agent is ready to process messages.
     */
    READY,
    
    /**
     * Agent is processing a message.
     */
    PROCESSING,
    
    /**
     * Agent is paused (maintenance mode).
     */
    PAUSED,
    
    /**
     * Agent is shutting down.
     */
    SHUTTING_DOWN,
    
    /**
     * Agent has stopped.
     */
    STOPPED,
    
    /**
     * Agent encountered an error.
     */
    ERROR
}
