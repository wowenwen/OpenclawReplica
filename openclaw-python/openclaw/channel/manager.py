"""
OpenClaw Channel Manager.

Manages all channel adapters and provides message routing.
"""

from typing import Dict, List, Optional
from openclaw.channel.base import ChannelAdapter

import logging

logger = logging.getLogger(__name__)


class ChannelManager:
    """
    Channel Manager.
    
    Manages all channel adapters and provides message routing
    between the gateway and various messaging platforms.
    """
    
    def __init__(self):
        self._adapters: Dict[str, ChannelAdapter] = {}
    
    def register_adapter(self, adapter: ChannelAdapter):
        """Register a channel adapter."""
        channel_type = adapter.channel_type
        if channel_type in self._adapters:
            logger.warning(f"Replacing existing adapter for channel type: {channel_type}")
        
        self._adapters[channel_type] = adapter
        logger.info(f"Registered channel adapter: {adapter.display_name} ({channel_type})")
    
    def unregister_adapter(self, channel_type: str):
        """Unregister a channel adapter."""
        if channel_type in self._adapters:
            adapter = self._adapters.pop(channel_type)
            logger.info(f"Unregistered channel adapter: {channel_type}")
    
    def get_adapter(self, channel_type: str) -> Optional[ChannelAdapter]:
        """Get a channel adapter by type."""
        return self._adapters.get(channel_type)
    
    def get_all_adapters(self) -> List[ChannelAdapter]:
        """Get all registered adapters."""
        return list(self._adapters.values())
    
    async def start_all(self):
        """Start all channel adapters."""
        logger.info("Starting all channel adapters...")
        
        for adapter in self._adapters.values():
            try:
                await adapter.initialize()
                await adapter.start()
                logger.info(f"Started channel adapter: {adapter.channel_type}")
            except Exception as e:
                logger.error(f"Failed to start channel adapter {adapter.channel_type}: {e}")
    
    async def stop_all(self):
        """Stop all channel adapters."""
        logger.info("Stopping all channel adapters...")
        
        for adapter in self._adapters.values():
            try:
                await adapter.stop()
                logger.info(f"Stopped channel adapter: {adapter.channel_type}")
            except Exception as e:
                logger.error(f"Error stopping channel adapter {adapter.channel_type}: {e}")
    
    async def send_message(self, channel_type: str, user_id: str, message: str):
        """Send a message through a specific channel."""
        adapter = self._adapters.get(channel_type)
        if adapter is None:
            logger.error(f"No adapter found for channel type: {channel_type}")
            return
        
        try:
            await adapter.send_message(user_id, message)
            logger.debug(f"Sent message to user {user_id} on channel {channel_type}")
        except Exception as e:
            logger.error(f"Failed to send message to user {user_id} on channel {channel_type}: {e}")
