package ai.openclaw.skill;

import java.util.List;
import java.util.Optional;

/**
 * Skill Registry interface.
 * 
 * Manages all available skills in the OpenClaw system.
 * Skills can be loaded from:
 * - Built-in skills (included in the distribution)
 * - External plugins (loaded at runtime)
 * - User-defined skills (created through configuration)
 */
public interface SkillRegistry {
    
    /**
     * Register a skill.
     * 
     * @param skill the skill to register
     */
    void registerSkill(Skill skill);
    
    /**
     * Unregister a skill.
     * 
     * @param name the skill name
     */
    void unregisterSkill(String name);
    
    /**
     * Get a skill by name.
     * 
     * @param name the skill name
     * @return the skill if found
     */
    Optional<Skill> getSkill(String name);
    
    /**
     * Get all registered skills.
     * 
     * @return list of all skills
     */
    List<Skill> getAllSkills();
    
    /**
     * Get skills by category.
     * 
     * @param category the category
     * @return list of skills in the category
     */
    List<Skill> getSkillsByCategory(String category);
    
    /**
     * Get the total number of registered skills.
     * 
     * @return skill count
     */
    int getSkillCount();
    
    /**
     * Load default built-in skills.
     */
    void loadDefaultSkills();
    
    /**
     * Load skills from a directory.
     * 
     * @param path the directory path
     */
    void loadSkillsFromDirectory(String path);
}
