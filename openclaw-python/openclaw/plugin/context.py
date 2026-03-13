"""
OpenClaw Plugin Context.

Provides access to OpenClaw components for plugins.
"""

from dataclasses import dataclass
from typing import TYPE_CHECKING

if TYPE_CHECKING:
    from openclaw.config import OpenClawConfig
    from openclaw.gateway import GatewayServer
    from openclaw.channel import ChannelManager
    from openclaw.agent import AgentRunner
    from openclaw.skill import SkillRegistry
    from openclaw.provider import AIProviderManager
    from openclaw.security import SecurityManager
    from openclaw.storage import StorageService


@dataclass
class PluginContext:
    """
    Plugin context providing access to OpenClaw components.
    
    Plugins receive this context during initialization to
    interact with the OpenClaw system.
    """
    
    config: "OpenClawConfig"
    gateway: "GatewayServer"
    channel_manager: "ChannelManager"
    agent_runner: "AgentRunner"
    skill_registry: "SkillRegistry"
    provider_manager: "AIProviderManager"
    security_manager: "SecurityManager"
    storage: "StorageService"
