"""
OpenClaw Channel Adapter Base.

Defines the interface for channel adapters.
"""

from abc import ABC, abstractmethod
from typing import Optional, List, Any


class ChannelAdapter(ABC):
    """
    Channel Adapter interface.
    
    A Channel Adapter takes messages from various messaging platforms
    and normalizes them for processing by the OpenClaw gateway.
    
    Each adapter handles:
    - Connection to the messaging platform
    - Message normalization and extraction
    - Attachment handling
    - Sending responses back to the platform
    """
    
    @property
    @abstractmethod
    def channel_type(self) -> str:
        """Get the channel type identifier."""
        pass
    
    @property
    @abstractmethod
    def display_name(self) -> str:
        """Get the display name for this channel."""
        pass
    
    @abstractmethod
    async def initialize(self) -> None:
        """Initialize the channel adapter."""
        pass
    
    @abstractmethod
    async def start(self) -> None:
        """Start the channel adapter."""
        pass
    
    @abstractmethod
    async def stop(self) -> None:
        """Stop the channel adapter."""
        pass
    
    @abstractmethod
    def is_connected(self) -> bool:
        """Check if the channel is connected."""
        pass
    
    @abstractmethod
    async def send_message(self, user_id: str, message: str) -> None:
        """Send a message to a user."""
        pass
    
    @abstractmethod
    async def send_message_with_attachment(
        self,
        user_id: str,
        message: str,
        attachment_url: str
    ) -> None:
        """Send a message with an attachment."""
        pass
    
    @abstractmethod
    def get_active_connection_count(self) -> int:
        """Get the number of active connections."""
        pass
