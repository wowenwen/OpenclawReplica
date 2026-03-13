"""
OpenClaw Chat Message.

Chat message for conversation history.
"""

from dataclasses import dataclass
from typing import Optional


@dataclass
class ChatMessage:
    """Chat message for conversation history."""
    
    role: str
    content: str
    
    @classmethod
    def system(cls, content: str) -> "ChatMessage":
        """Create a system message."""
        return cls(role="system", content=content)
    
    @classmethod
    def user(cls, content: str) -> "ChatMessage":
        """Create a user message."""
        return cls(role="user", content=content)
    
    @classmethod
    def assistant(cls, content: str) -> "ChatMessage":
        """Create an assistant message."""
        return cls(role="assistant", content=content)
    
    def to_dict(self) -> dict:
        """Convert to dictionary."""
        return {
            "role": self.role,
            "content": self.content,
        }
    
    def __str__(self) -> str:
        content_preview = self.content[:50] + "..." if len(self.content) > 50 else self.content
        return f"ChatMessage(role='{self.role}', content='{content_preview}')"
