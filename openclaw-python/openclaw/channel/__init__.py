"""
OpenClaw Channel Module.

Channel adapters connect OpenClaw to various messaging platforms.
"""

from openclaw.channel.manager import ChannelManager
from openclaw.channel.base import ChannelAdapter
from openclaw.channel.wechatbot import WeChatBotAdapter

__all__ = [
    "ChannelManager",
    "ChannelAdapter",
    "WeChatBotAdapter",
]
