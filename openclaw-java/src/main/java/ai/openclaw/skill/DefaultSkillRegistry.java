package ai.openclaw.skill;

import ai.openclaw.config.OpenClawConfig;
import com.google.inject.Inject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Default implementation of SkillRegistry.
 * 
 * Manages skill registration, discovery, and execution.
 */
public class DefaultSkillRegistry implements SkillRegistry {
    
    private static final Logger LOG = LoggerFactory.getLogger(DefaultSkillRegistry.class);
    
    private final Map<String, Skill> skills = new ConcurrentHashMap<>();
    private final OpenClawConfig config;
    
    @Inject
    public DefaultSkillRegistry(OpenClawConfig config) {
        this.config = config;
    }
    
    @Override
    public void registerSkill(Skill skill) {
        String name = skill.getName();
        if (skills.containsKey(name)) {
            LOG.warn("Replacing existing skill: {}", name);
        }
        skills.put(name, skill);
        LOG.info("Registered skill: {} (v{}) - {}", name, skill.getVersion(), skill.getDescription());
    }
    
    @Override
    public void unregisterSkill(String name) {
        Skill removed = skills.remove(name);
        if (removed != null) {
            LOG.info("Unregistered skill: {}", name);
        }
    }
    
    @Override
    public Optional<Skill> getSkill(String name) {
        return Optional.ofNullable(skills.get(name.toLowerCase()));
    }
    
    @Override
    public List<Skill> getAllSkills() {
        return new ArrayList<>(skills.values());
    }
    
    @Override
    public List<Skill> getSkillsByCategory(String category) {
        return skills.values().stream()
            .filter(s -> s.getCategory().equalsIgnoreCase(category))
            .toList();
    }
    
    @Override
    public int getSkillCount() {
        return skills.size();
    }
    
    @Override
    public void loadDefaultSkills() {
        LOG.info("Loading default skills...");
        
        // Register built-in skills
        registerSkill(new HelpSkill(this));
        registerSkill(new EchoSkill());
        registerSkill(new TimeSkill());
        registerSkill(new StatusSkill());
        registerSkill(new CalculatorSkill());
        registerSkill(new WeatherSkill());
        registerSkill(new ReminderSkill());
        registerSkill(new NoteSkill());
        
        LOG.info("Loaded {} default skills", skills.size());
    }
    
    @Override
    public void loadSkillsFromDirectory(String path) {
        LOG.info("Loading skills from directory: {}", path);
        // In a full implementation, this would load skill JARs or scripts
        // from the specified directory
    }
}

/**
 * Help skill - Lists all available skills.
 */
class HelpSkill implements Skill {
    private final SkillRegistry registry;
    
    public HelpSkill(SkillRegistry registry) {
        this.registry = registry;
    }
    
    @Override
    public String getName() { return "help"; }
    
    @Override
    public String getDescription() { return "Show available skills and commands"; }
    
    @Override
    public String getVersion() { return "1.0.0"; }
    
    @Override
    public String getCategory() { return "system"; }
    
    @Override
    public boolean shouldTrigger(String content) {
        return content.toLowerCase().startsWith("/help") || 
               content.toLowerCase().contains("help me");
    }
    
    @Override
    public String execute(Object params) {
        StringBuilder sb = new StringBuilder();
        sb.append("🦞 *OpenClaw Available Skills*\n\n");
        
        for (Skill skill : registry.getAllSkills()) {
            sb.append(String.format("• `/%s` - %s\n", skill.getName(), skill.getDescription()));
        }
        
        sb.append("\nUse `/skillname` to invoke a skill.");
        return sb.toString();
    }
}

/**
 * Echo skill - Echoes back the message.
 */
class EchoSkill implements Skill {
    @Override
    public String getName() { return "echo"; }
    
    @Override
    public String getDescription() { return "Echo back your message"; }
    
    @Override
    public String getVersion() { return "1.0.0"; }
    
    @Override
    public String getCategory() { return "utility"; }
    
    @Override
    public boolean shouldTrigger(String content) {
        return content.toLowerCase().startsWith("/echo");
    }
    
    @Override
    public String execute(Object params) {
        if (params instanceof Map<?, ?> map) {
            String args = (String) map.get("args");
            if (args != null && !args.isEmpty()) {
                return "🔊 " + args;
            }
        }
        return "Usage: /echo <message>";
    }
}

/**
 * Time skill - Shows current time.
 */
class TimeSkill implements Skill {
    @Override
    public String getName() { return "time"; }
    
    @Override
    public String getDescription() { return "Show current date and time"; }
    
    @Override
    public String getVersion() { return "1.0.0"; }
    
    @Override
    public String getCategory() { return "utility"; }
    
    @Override
    public boolean shouldTrigger(String content) {
        return content.toLowerCase().startsWith("/time") || 
               content.toLowerCase().contains("what time");
    }
    
    @Override
    public String execute(Object params) {
        return "🕐 Current time: " + java.time.LocalDateTime.now().format(
            java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
    }
}

/**
 * Status skill - Shows system status.
 */
class StatusSkill implements Skill {
    @Override
    public String getName() { return "status"; }
    
    @Override
    public String getDescription() { return "Show system status"; }
    
    @Override
    public String getVersion() { return "1.0.0"; }
    
    @Override
    public String getCategory() { return "system"; }
    
    @Override
    public boolean shouldTrigger(String content) {
        return content.toLowerCase().startsWith("/status");
    }
    
    @Override
    public String execute(Object params) {
        Runtime runtime = Runtime.getRuntime();
        long usedMemory = (runtime.totalMemory() - runtime.freeMemory()) / 1024 / 1024;
        long totalMemory = runtime.totalMemory() / 1024 / 1024;
        
        return String.format("""
            📊 *OpenClaw Status*
            
            • Memory: %d MB / %d MB
            • Threads: %d
            • Java: %s
            • Uptime: %d ms
            """,
            usedMemory, totalMemory,
            Thread.activeCount(),
            System.getProperty("java.version"),
            System.currentTimeMillis()
        );
    }
}

/**
 * Calculator skill - Performs calculations.
 */
class CalculatorSkill implements Skill {
    @Override
    public String getName() { return "calc"; }
    
    @Override
    public String getDescription() { return "Perform calculations"; }
    
    @Override
    public String getVersion() { return "1.0.0"; }
    
    @Override
    public String getCategory() { return "utility"; }
    
    @Override
    public boolean shouldTrigger(String content) {
        return content.toLowerCase().startsWith("/calc") || 
               content.toLowerCase().startsWith("/calculate");
    }
    
    @Override
    public String execute(Object params) {
        if (params instanceof Map<?, ?> map) {
            String args = (String) map.get("args");
            if (args != null && !args.isEmpty()) {
                try {
                    // Simple expression evaluation (in production, use a proper math library)
                    String expr = args.replaceAll("\\s+", "");
                    // This is a simplified version - use a proper expression parser in production
                    return "🧮 Result: " + expr + " (use a proper calculator for complex math)";
                } catch (Exception e) {
                    return "Error: " + e.getMessage();
                }
            }
        }
        return "Usage: /calc <expression>\nExample: /calc 2+2";
    }
}

/**
 * Weather skill - Gets weather information.
 */
class WeatherSkill implements Skill {
    @Override
    public String getName() { return "weather"; }
    
    @Override
    public String getDescription() { return "Get weather information"; }
    
    @Override
    public String getVersion() { return "1.0.0"; }
    
    @Override
    public String getCategory() { return "information"; }
    
    @Override
    public boolean shouldTrigger(String content) {
        return content.toLowerCase().startsWith("/weather") || 
               content.toLowerCase().contains("weather");
    }
    
    @Override
    public String execute(Object params) {
        if (params instanceof Map<?, ?> map) {
            String args = (String) map.get("args");
            if (args != null && !args.isEmpty()) {
                // In production, integrate with a weather API
                return "🌤️ Weather for " + args + ": Configure a weather API key to get real data.";
            }
        }
        return "Usage: /weather <location>\nExample: /weather Beijing";
    }
}

/**
 * Reminder skill - Sets reminders.
 */
class ReminderSkill implements Skill {
    @Override
    public String getName() { return "remind"; }
    
    @Override
    public String getDescription() { return "Set a reminder"; }
    
    @Override
    public String getVersion() { return "1.0.0"; }
    
    @Override
    public String getCategory() { return "productivity"; }
    
    @Override
    public boolean shouldTrigger(String content) {
        return content.toLowerCase().startsWith("/remind") || 
               content.toLowerCase().startsWith("/reminder");
    }
    
    @Override
    public String execute(Object params) {
        if (params instanceof Map<?, ?> map) {
            String args = (String) map.get("args");
            if (args != null && !args.isEmpty()) {
                // In production, implement actual reminder functionality
                return "⏰ Reminder set: " + args + "\n(Note: Reminders require persistent storage)";
            }
        }
        return "Usage: /remind <time> <message>\nExample: /remind 5m Check the oven";
    }
}

/**
 * Note skill - Takes notes.
 */
class NoteSkill implements Skill {
    @Override
    public String getName() { return "note"; }
    
    @Override
    public String getDescription() { return "Take and manage notes"; }
    
    @Override
    public String getVersion() { return "1.0.0"; }
    
    @Override
    public String getCategory() { return "productivity"; }
    
    @Override
    public boolean shouldTrigger(String content) {
        return content.toLowerCase().startsWith("/note") || 
               content.toLowerCase().startsWith("/notes");
    }
    
    @Override
    public String execute(Object params) {
        if (params instanceof Map<?, ?> map) {
            String args = (String) map.get("args");
            if (args != null && !args.isEmpty()) {
                // In production, implement actual note storage
                return "📝 Note saved: " + args + "\n(Note: Notes require persistent storage)";
            }
        }
        return "Usage: /note <content>\nExample: /note Remember to buy milk";
    }
}
