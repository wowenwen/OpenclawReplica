package ai.openclaw.agent;

import ai.openclaw.config.OpenClawConfig;
import ai.openclaw.provider.AIProviderManager;
import ai.openclaw.skill.SkillRegistry;
import com.google.inject.Inject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.Map;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Default implementation of AgentRunner.
 * 
 * Processes messages through the AI agent pipeline:
 * 1. Parse and validate the incoming message
 * 2. Check for skill triggers
 * 3. Execute relevant skills
 * 4. Generate AI response if needed
 * 5. Return the response
 */
public class DefaultAgentRunner implements AgentRunner {
    
    private static final Logger LOG = LoggerFactory.getLogger(DefaultAgentRunner.class);
    
    private final OpenClawConfig config;
    private final SkillRegistry skillRegistry;
    private final AIProviderManager providerManager;
    
    private final ExecutorService executorService;
    private final AtomicReference<AgentStatus> status = new AtomicReference<>(AgentStatus.STARTING);
    
    // Conversation history storage (in production, use persistent storage)
    private final Map<String, List<Map<String, String>>> conversationHistory = new ConcurrentHashMap<>();
    
    @Inject
    public DefaultAgentRunner(
            OpenClawConfig config,
            SkillRegistry skillRegistry,
            AIProviderManager providerManager) {
        this.config = config;
        this.skillRegistry = skillRegistry;
        this.providerManager = providerManager;
        this.executorService = Executors.newFixedThreadPool(config.getMaxAgentThreads());
        
        status.set(AgentStatus.READY);
        LOG.info("Agent runner initialized with {} threads", config.getMaxAgentThreads());
    }
    
    @Override
    public CompletableFuture<String> processMessage(String userId, String channel, String content) {
        return processMessageWithContext(userId, channel, content, AgentContext.create());
    }
    
    @Override
    public CompletableFuture<String> processMessageWithContext(
            String userId, String channel, String content, AgentContext context) {
        
        status.set(AgentStatus.PROCESSING);
        
        return CompletableFuture.supplyAsync(() -> {
            try {
                LOG.info("Processing message from user {} on {}: {}", 
                    userId, channel, 
                    content != null && content.length() > 50 ? content.substring(0, 50) + "..." : content);
                
                // Validate message
                if (content == null || content.trim().isEmpty()) {
                    return "I didn't receive any message. How can I help you?";
                }
                
                // Check message length
                if (content.length() > config.getMaxMessageLength()) {
                    return "Your message is too long. Please keep it under " + config.getMaxMessageLength() + " characters.";
                }
                
                // Check for skill triggers
                String skillResponse = checkAndExecuteSkills(userId, content, context);
                if (skillResponse != null) {
                    return skillResponse;
                }
                
                // Process through AI provider
                String response = generateAIResponse(userId, channel, content, context);
                
                // Update conversation history
                updateConversationHistory(userId, "user", content);
                updateConversationHistory(userId, "assistant", response);
                
                return response;
                
            } catch (Exception e) {
                LOG.error("Error processing message for user {}", userId, e);
                return "I encountered an error while processing your message. Please try again.";
            } finally {
                status.set(AgentStatus.READY);
            }
        }, executorService).orTimeout(config.getAgentTimeout(), TimeUnit.MILLISECONDS);
    }
    
    @Override
    public CompletableFuture<String> executeSkill(String userId, String skillName, Object params) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                LOG.info("Executing skill '{}' for user {}", skillName, userId);
                
                var skill = skillRegistry.getSkill(skillName);
                if (skill.isEmpty()) {
                    return "Skill not found: " + skillName;
                }
                
                return skill.get().execute(params);
                
            } catch (Exception e) {
                LOG.error("Error executing skill '{}' for user {}", skillName, userId, e);
                return "Error executing skill: " + e.getMessage();
            }
        }, executorService);
    }
    
    @Override
    public AgentStatus getStatus() {
        return status.get();
    }
    
    @Override
    public void shutdown() {
        LOG.info("Shutting down agent runner...");
        status.set(AgentStatus.SHUTTING_DOWN);
        
        executorService.shutdown();
        try {
            if (!executorService.awaitTermination(10, TimeUnit.SECONDS)) {
                executorService.shutdownNow();
            }
        } catch (InterruptedException e) {
            executorService.shutdownNow();
            Thread.currentThread().interrupt();
        }
        
        status.set(AgentStatus.STOPPED);
        LOG.info("Agent runner shutdown complete");
    }
    
    private String checkAndExecuteSkills(String userId, String content, AgentContext context) {
        // Check for command prefix
        if (content.startsWith("/")) {
            String[] parts = content.substring(1).split("\\s+", 2);
            String skillName = parts[0];
            String args = parts.length > 1 ? parts[1] : "";
            
            var skill = skillRegistry.getSkill(skillName);
            if (skill.isPresent()) {
                try {
                    return skill.get().execute(Map.of("userId", userId, "args", args, "context", context));
                } catch (Exception e) {
                    LOG.error("Error executing skill: {}", skillName, e);
                    return "Error executing skill: " + e.getMessage();
                }
            }
        }
        
        // Check for skill triggers (keywords, patterns, etc.)
        for (var skill : skillRegistry.getAllSkills()) {
            if (skill.shouldTrigger(content)) {
                try {
                    return skill.execute(Map.of("userId", userId, "content", content, "context", context));
                } catch (Exception e) {
                    LOG.error("Error executing triggered skill: {}", skill.getName(), e);
                }
            }
        }
        
        return null;
    }
    
    private String generateAIResponse(String userId, String channel, String content, AgentContext context) {
        try {
            // Get conversation history
            List<Map<String, String>> history = conversationHistory.getOrDefault(userId, List.of());
            
            // Build the prompt with context
            StringBuilder prompt = new StringBuilder();
            prompt.append("You are OpenClaw, a helpful AI assistant. ");
            prompt.append("You are communicating via ").append(channel).append(". ");
            prompt.append("Be concise, helpful, and friendly.\n\n");
            
            // Add recent conversation history
            int historyLimit = 10;
            int start = Math.max(0, history.size() - historyLimit);
            for (int i = start; i < history.size(); i++) {
                Map<String, String> msg = history.get(i);
                prompt.append(msg.get("role")).append(": ").append(msg.get("content")).append("\n");
            }
            
            prompt.append("user: ").append(content).append("\n");
            prompt.append("assistant:");
            
            // Call AI provider
            return providerManager.generateResponse(config.getDefaultProvider(), prompt.toString());
            
        } catch (Exception e) {
            LOG.error("Error generating AI response", e);
            return "I'm having trouble connecting to my AI backend. Please try again later.";
        }
    }
    
    private void updateConversationHistory(String userId, String role, String content) {
        conversationHistory.computeIfAbsent(userId, k -> new CopyOnWriteArrayList<>())
            .add(Map.of("role", role, "content", content));
        
        // Limit history size
        List<Map<String, String>> history = conversationHistory.get(userId);
        while (history.size() > 100) {
            history.remove(0);
        }
    }
}
