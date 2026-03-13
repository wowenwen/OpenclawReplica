package ai.openclaw;

import ai.openclaw.config.OpenClawConfig;
import ai.openclaw.skill.Skill;
import ai.openclaw.skill.SkillRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests for OpenClaw core functionality.
 */
class OpenClawTest {
    
    private OpenClawConfig config;
    
    @BeforeEach
    void setUp() {
        config = new OpenClawConfig();
    }
    
    @Test
    @DisplayName("Configuration should have default values")
    void testDefaultConfiguration() {
        assertEquals("0.0.0.0", config.getHost());
        assertEquals(8080, config.getPort());
        assertFalse(config.isSslEnabled());
        assertTrue(config.isAuthenticationRequired());
        assertEquals("mock", config.getDefaultProvider());
    }
    
    @Test
    @DisplayName("Configuration should allow modifications")
    void testConfigurationModification() {
        config.setHost("127.0.0.1");
        config.setPort(9090);
        config.setDebug(true);
        
        assertEquals("127.0.0.1", config.getHost());
        assertEquals(9090, config.getPort());
        assertTrue(config.isDebug());
    }
    
    @Test
    @DisplayName("Provider configuration should be initialized")
    void testProviderConfiguration() {
        var providers = config.getProviders();
        
        assertTrue(providers.containsKey("openai"));
        assertTrue(providers.containsKey("anthropic"));
        assertTrue(providers.containsKey("local"));
        
        var openai = providers.get("openai");
        assertEquals("openai", openai.getName());
        assertEquals("https://api.openai.com/v1", openai.getEndpoint());
        assertEquals("gpt-4", openai.getModel());
    }
    
    @Test
    @DisplayName("Skill interface should define required methods")
    void testSkillInterface() {
        Skill testSkill = new Skill() {
            @Override
            public String getName() { return "test"; }
            
            @Override
            public String getDescription() { return "Test skill"; }
            
            @Override
            public String getVersion() { return "1.0.0"; }
            
            @Override
            public String getCategory() { return "test"; }
            
            @Override
            public boolean shouldTrigger(String content) { 
                return content.contains("test"); 
            }
            
            @Override
            public String execute(Object params) { 
                return "Test executed"; 
            }
        };
        
        assertEquals("test", testSkill.getName());
        assertEquals("Test skill", testSkill.getDescription());
        assertEquals("1.0.0", testSkill.getVersion());
        assertEquals("test", testSkill.getCategory());
        assertTrue(testSkill.shouldTrigger("this is a test"));
        assertFalse(testSkill.shouldTrigger("no match"));
        assertFalse(testSkill.requiresAuth());
        assertTrue(testSkill.isEnabled());
    }
    
    @Test
    @DisplayName("Agent context should support builder pattern")
    void testAgentContext() {
        var context = ai.openclaw.agent.AgentContext.create()
            .conversationId("conv-123")
            .language("en")
            .timezone("UTC")
            .metadata("key", "value");
        
        assertEquals("conv-123", context.getConversationId());
        assertEquals("en", context.getLanguage());
        assertEquals("UTC", context.getTimezone());
        assertTrue(context.getMetadata().containsKey("key"));
        assertEquals("value", context.getMetadata().get("key"));
    }
    
    @Test
    @DisplayName("Chat message should have correct factory methods")
    void testChatMessage() {
        var systemMsg = ai.openclaw.provider.ChatMessage.system("System message");
        var userMsg = ai.openclaw.provider.ChatMessage.user("User message");
        var assistantMsg = ai.openclaw.provider.ChatMessage.assistant("Assistant message");
        
        assertEquals("system", systemMsg.getRole());
        assertEquals("System message", systemMsg.getContent());
        
        assertEquals("user", userMsg.getRole());
        assertEquals("User message", userMsg.getContent());
        
        assertEquals("assistant", assistantMsg.getRole());
        assertEquals("Assistant message", assistantMsg.getContent());
    }
    
    @Test
    @DisplayName("Agent status should have correct values")
    void testAgentStatus() {
        var statuses = ai.openclaw.agent.AgentStatus.values();
        
        assertTrue(statuses.length > 0);
        assertNotNull(ai.openclaw.agent.AgentStatus.READY);
        assertNotNull(ai.openclaw.agent.AgentStatus.PROCESSING);
        assertNotNull(ai.openclaw.agent.AgentStatus.ERROR);
    }
}
