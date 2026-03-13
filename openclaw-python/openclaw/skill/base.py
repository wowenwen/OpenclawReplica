"""
OpenClaw Skill Base.

Defines the interface for skills.
"""

from abc import ABC, abstractmethod
from typing import Any, List, Optional


class Skill(ABC):
    """
    Skill interface.
    
    Skills are modular plugins that extend the agent's capabilities.
    Each skill can:
    - Respond to specific commands
    - Be triggered by keywords or patterns
    - Execute custom logic
    - Integrate with external services
    """
    
    @property
    @abstractmethod
    def name(self) -> str:
        """Get the skill name (used as command identifier)."""
        pass
    
    @property
    @abstractmethod
    def description(self) -> str:
        """Get a human-readable description of the skill."""
        pass
    
    @property
    def version(self) -> str:
        """Get the skill version."""
        return "1.0.0"
    
    @property
    def category(self) -> str:
        """Get the skill category."""
        return "general"
    
    @property
    def examples(self) -> List[str]:
        """Get usage examples for the skill."""
        return [f"/{self.name}"]
    
    @property
    def requires_auth(self) -> bool:
        """Check if the skill requires authentication."""
        return False
    
    @property
    def enabled(self) -> bool:
        """Check if the skill is enabled."""
        return True
    
    @abstractmethod
    def should_trigger(self, content: str) -> bool:
        """
        Check if this skill should be triggered by the given content.
        
        Args:
            content: The message content
            
        Returns:
            True if the skill should be triggered
        """
        pass
    
    @abstractmethod
    async def execute(self, params: Any) -> str:
        """
        Execute the skill.
        
        Args:
            params: The execution parameters
            
        Returns:
            The skill result
        """
        pass
