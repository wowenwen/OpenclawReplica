"""
OpenClaw Plugin Base.

Defines the interface for plugins.
"""

from abc import ABC, abstractmethod
from typing import Optional

from openclaw.plugin.context import PluginContext


class Plugin(ABC):
    """
    Plugin interface.
    
    Plugins are extensions that can be loaded at runtime
    to add new functionality to OpenClaw.
    """
    
    @property
    @abstractmethod
    def name(self) -> str:
        """Get the plugin name."""
        pass
    
    @property
    def version(self) -> str:
        """Get the plugin version."""
        return "1.0.0"
    
    @property
    def description(self) -> str:
        """Get the plugin description."""
        return ""
    
    @property
    def author(self) -> str:
        """Get the plugin author."""
        return ""
    
    @abstractmethod
    async def initialize(self, context: PluginContext) -> None:
        """Initialize the plugin."""
        pass
    
    @abstractmethod
    async def start(self) -> None:
        """Start the plugin."""
        pass
    
    @abstractmethod
    async def stop(self) -> None:
        """Stop the plugin."""
        pass
    
    @property
    def enabled(self) -> bool:
        """Check if the plugin is enabled."""
        return True
