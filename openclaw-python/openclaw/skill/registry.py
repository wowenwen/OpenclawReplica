"""
OpenClaw Skill Registry.

Manages all available skills in the OpenClaw system.
"""

from typing import Dict, List, Optional
from openclaw.skill.base import Skill
from openclaw.skill.builtin import (
    HelpSkill,
    EchoSkill,
    TimeSkill,
    StatusSkill,
    CalculatorSkill,
    WeatherSkill,
    ReminderSkill,
    NoteSkill,
)

import logging

logger = logging.getLogger(__name__)


class SkillRegistry:
    """
    Skill Registry.
    
    Manages skill registration, discovery, and execution.
    """
    
    def __init__(self):
        self._skills: Dict[str, Skill] = {}
    
    def register_skill(self, skill: Skill):
        """Register a skill."""
        name = skill.name.lower()
        if name in self._skills:
            logger.warning(f"Replacing existing skill: {name}")
        
        self._skills[name] = skill
        logger.info(f"Registered skill: {name} (v{skill.version}) - {skill.description}")
    
    def unregister_skill(self, name: str):
        """Unregister a skill."""
        name = name.lower()
        if name in self._skills:
            del self._skills[name]
            logger.info(f"Unregistered skill: {name}")
    
    def get_skill(self, name: str) -> Optional[Skill]:
        """Get a skill by name."""
        return self._skills.get(name.lower())
    
    def get_all_skills(self) -> List[Skill]:
        """Get all registered skills."""
        return list(self._skills.values())
    
    def get_skills_by_category(self, category: str) -> List[Skill]:
        """Get skills by category."""
        return [
            skill for skill in self._skills.values()
            if skill.category.lower() == category.lower()
        ]
    
    @property
    def skill_count(self) -> int:
        """Get the total number of registered skills."""
        return len(self._skills)
    
    async def load_default_skills(self):
        """Load default built-in skills."""
        logger.info("Loading default skills...")
        
        # Register built-in skills
        self.register_skill(HelpSkill(self))
        self.register_skill(EchoSkill())
        self.register_skill(TimeSkill())
        self.register_skill(StatusSkill())
        self.register_skill(CalculatorSkill())
        self.register_skill(WeatherSkill())
        self.register_skill(ReminderSkill())
        self.register_skill(NoteSkill())
        
        logger.info(f"Loaded {self.skill_count} default skills")
    
    def load_skills_from_directory(self, path: str):
        """Load skills from a directory."""
        logger.info(f"Loading skills from directory: {path}")
        # In a full implementation, this would load skill modules from the directory
