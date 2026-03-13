"""
OpenClaw AI Provider Module.

Manages AI model providers for generating responses.
支持国内主流大模型。
"""

from openclaw.provider.manager import AIProviderManager
from openclaw.provider.base import AIProvider
from openclaw.provider.message import ChatMessage
from openclaw.provider.zhipu import ZhipuProvider      # 智谱AI (GLM)
from openclaw.provider.qwen import QwenProvider        # 通义千问
from openclaw.provider.wenxin import WenxinProvider    # 文心一言
from openclaw.provider.spark import SparkProvider      # 讯飞星火
from openclaw.provider.moonshot import MoonshotProvider # Moonshot (Kimi)
from openclaw.provider.deepseek import DeepSeekProvider # DeepSeek
from openclaw.provider.mock_provider import MockProvider

__all__ = [
    "AIProviderManager",
    "AIProvider",
    "ChatMessage",
    "ZhipuProvider",
    "QwenProvider",
    "WenxinProvider",
    "SparkProvider",
    "MoonshotProvider",
    "DeepSeekProvider",
    "MockProvider",
]
