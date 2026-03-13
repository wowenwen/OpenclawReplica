"""
OpenClaw Python - A self-hosted AI assistant gateway.

OpenClaw is a personal AI assistant that runs on your own devices.
It connects AI agents to your messaging channels (微信机器人、WhatsApp、Slack、Discord, etc.).

Architecture:
- Gateway: WebSocket/HTTP server that handles all messaging platform connections
- Agent: AI agent runner that processes messages and generates responses
- Skills: Modular plugins that extend agent capabilities
- Providers: AI model providers (OpenAI, Anthropic, local models, etc.)
- Channels: Messaging platform adapters (WeChat Bot, WebSocket, etc.)
"""

__version__ = "1.0.0"
__author__ = "OpenClaw Team"

from openclaw.config import OpenClawConfig
from openclaw.gateway import GatewayServer
from openclaw.agent import AgentRunner
from openclaw.skill import SkillRegistry
from openclaw.provider import AIProviderManager
from openclaw.channel import ChannelManager

__all__ = [
    "OpenClawConfig",
    "GatewayServer",
    "AgentRunner",
    "SkillRegistry",
    "AIProviderManager",
    "ChannelManager",
]
