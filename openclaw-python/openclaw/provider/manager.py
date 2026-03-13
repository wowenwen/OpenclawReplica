"""
OpenClaw AI Provider Manager.

Manages AI providers and routes requests to the appropriate backend.
支持国内主流大模型。
"""

from typing import Dict, List, Optional
from openclaw.config import OpenClawConfig, ProviderConfig
from openclaw.provider.base import AIProvider
from openclaw.provider.zhipu import ZhipuProvider
from openclaw.provider.qwen import QwenProvider
from openclaw.provider.wenxin import WenxinProvider
from openclaw.provider.spark import SparkProvider
from openclaw.provider.moonshot import MoonshotProvider
from openclaw.provider.deepseek import DeepSeekProvider
from openclaw.provider.mock_provider import MockProvider

import logging

logger = logging.getLogger(__name__)


class AIProviderManager:
    """
    AI Provider Manager.
    
    管理AI提供商并路由请求到适当的后端。
    支持国内主流大模型：
    - 智谱AI (GLM): glm-4-flash（免费）
    - 通义千问: qwen-turbo（免费额度）
    - 文心一言: ernie-bot-turbo（免费额度）
    - 讯飞星火: spark-v3.5（免费额度）
    - Moonshot (Kimi): moonshot-v1-8k（免费额度）
    - DeepSeek: deepseek-chat（免费额度）
    """
    
    def __init__(self, config: OpenClawConfig):
        self.config = config
        self._providers: Dict[str, AIProvider] = {}
        self._default_provider = config.default_provider
        
        self._initialize_providers()
    
    def _initialize_providers(self):
        """从配置初始化AI提供商。"""
        logger.info("初始化AI提供商...")
        
        # 注册智谱AI (GLM)
        zhipu_config = self.config.providers.get("zhipu")
        if zhipu_config:
            self.register_provider(ZhipuProvider(zhipu_config))
        
        # 注册通义千问
        qwen_config = self.config.providers.get("qwen")
        if qwen_config:
            self.register_provider(QwenProvider(qwen_config))
        
        # 注册文心一言
        wenxin_config = self.config.providers.get("wenxin")
        if wenxin_config:
            self.register_provider(WenxinProvider(wenxin_config))
        
        # 注册讯飞星火
        spark_config = self.config.providers.get("spark")
        if spark_config:
            self.register_provider(SparkProvider(spark_config))
        
        # 注册Moonshot (Kimi)
        moonshot_config = self.config.providers.get("moonshot")
        if moonshot_config:
            self.register_provider(MoonshotProvider(moonshot_config))
        
        # 注册DeepSeek
        deepseek_config = self.config.providers.get("deepseek")
        if deepseek_config:
            self.register_provider(DeepSeekProvider(deepseek_config))
        
        # 注册Mock提供商用于测试
        self.register_provider(MockProvider())
        
        logger.info(f"已初始化 {len(self._providers)} 个AI提供商")
    
    def register_provider(self, provider: AIProvider):
        """注册AI提供商。"""
        self._providers[provider.name] = provider
        display_name = getattr(provider, 'display_name', provider.name)
        logger.info(f"已注册AI提供商: {display_name} (模型: {provider.model})")
    
    def get_provider(self, name: str) -> Optional[AIProvider]:
        """按名称获取提供商。"""
        return self._providers.get(name)
    
    def get_all_providers(self) -> List[AIProvider]:
        """获取所有已注册的提供商。"""
        return list(self._providers.values())
    
    async def generate_response(
        self,
        provider_name: str,
        prompt: str,
    ) -> str:
        """使用指定提供商生成响应。"""
        provider = self._providers.get(provider_name)
        
        if provider is None:
            logger.warning(f"提供商未找到: {provider_name}，使用默认提供商")
            provider = self._providers.get(self._default_provider)
        
        if provider is None:
            logger.error("没有可用的AI提供商")
            return "没有配置AI提供商。请在配置中设置AI提供商。"
        
        try:
            return await provider.generate(prompt)
        except Exception as e:
            logger.error(f"使用提供商 {provider_name} 生成响应时出错: {e}")
            return f"处理您的请求时遇到错误: {e}"
    
    def set_default_provider(self, provider_name: str):
        """设置默认提供商。"""
        if provider_name in self._providers:
            self._default_provider = provider_name
            logger.info(f"默认提供商设置为: {provider_name}")
        else:
            logger.warning(f"无法设置默认提供商: {provider_name} 未找到")
    
    @property
    def default_provider(self) -> str:
        """获取默认提供商名称。"""
        return self._default_provider
    
    def get_provider_info(self) -> List[Dict[str, str]]:
        """获取所有提供商的信息。"""
        info = []
        for name, provider in self._providers.items():
            display_name = getattr(provider, 'display_name', name)
            info.append({
                "name": name,
                "display_name": display_name,
                "model": provider.model,
                "available": str(provider.available),
            })
        return info
