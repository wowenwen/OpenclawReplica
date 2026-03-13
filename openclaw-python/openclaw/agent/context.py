"""
OpenClaw Agent Context.

Contains all contextual information needed for processing
a message through the AI agent pipeline.
"""

from dataclasses import dataclass, field
from typing import Dict, Any, Optional
import time


@dataclass
class AgentContext:
    """
    Agent context for message processing.
    
    Contains all contextual information needed for processing
    a message through the AI agent pipeline.
    """
    
    conversation_id: Optional[str] = None
    parent_message_id: Optional[str] = None
    metadata: Dict[str, Any] = field(default_factory=dict)
    attachments: Dict[str, str] = field(default_factory=dict)
    timestamp: float = field(default_factory=time.time)
    language: Optional[str] = None
    timezone: Optional[str] = None
    
    @classmethod
    def create(cls) -> "AgentContext":
        """Create a new context with default values."""
        return cls()
    
    def with_conversation_id(self, conversation_id: str) -> "AgentContext":
        """Set conversation ID."""
        self.conversation_id = conversation_id
        return self
    
    def with_parent_message_id(self, parent_message_id: str) -> "AgentContext":
        """Set parent message ID."""
        self.parent_message_id = parent_message_id
        return self
    
    def with_metadata(self, key: str, value: Any) -> "AgentContext":
        """Add metadata."""
        self.metadata[key] = value
        return self
    
    def with_attachment(self, name: str, url: str) -> "AgentContext":
        """Add attachment."""
        self.attachments[name] = url
        return self
    
    def with_language(self, language: str) -> "AgentContext":
        """Set language."""
        self.language = language
        return self
    
    def with_timezone(self, timezone: str) -> "AgentContext":
        """Set timezone."""
        self.timezone = timezone
        return self
