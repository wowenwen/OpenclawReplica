"""
OpenClaw Configuration Module.
"""

from typing import Dict, List, Optional
from pydantic import BaseModel, Field
from pydantic_settings import BaseSettings
import os


class ProviderConfig(BaseModel):
    """AI Provider configuration."""
    name: str
    endpoint: Optional[str] = None
    api_key: Optional[str] = None
    model: str = ""
    max_tokens: int = 4096
    temperature: float = 0.7
    timeout: int = 60000
    properties: Optional[Dict[str, str]] = None


class ChannelConfig(BaseModel):
    """Channel adapter configuration."""
    name: str
    type: str
    enabled: bool = True
    properties: Dict[str, str] = Field(default_factory=dict)


class OpenClawConfig(BaseSettings):
    """
    OpenClaw configuration.
    
    Configuration can be loaded from:
    - Environment variables (OPENCLAW_*)
    - Configuration file (YAML/TOML)
    - Direct initialization
    
    支持的国内大模型:
    - 智谱AI (GLM): glm-4-flash（免费）
    - 通义千问: qwen-turbo（免费额度）
    - 文心一言: ernie-bot-turbo（免费额度）
    - 讯飞星火: spark-v3.5（免费额度）
    - Moonshot (Kimi): moonshot-v1-8k（免费额度）
    - DeepSeek: deepseek-chat（免费额度）
    """
    
    # Server settings
    host: str = "0.0.0.0"
    port: int = 8080
    ssl_enabled: bool = False
    ssl_cert_path: Optional[str] = None
    ssl_key_path: Optional[str] = None
    
    # Security settings
    gateway_token: Optional[str] = None
    authentication_required: bool = True
    session_timeout: int = 3600000  # 1 hour
    max_connections: int = 1000
    
    # Debug settings
    debug: bool = False
    trace_enabled: bool = False
    
    # Storage settings
    storage_path: str = "./data/openclaw"
    max_storage_size: int = 1024 * 1024 * 1024  # 1GB
    
    # Skills settings
    skills_path: str = "./skills"
    auto_update_skills: bool = True
    
    # Agent settings
    max_agent_threads: int = 10
    agent_timeout: int = 60000  # 60 seconds
    max_message_length: int = 10000
    
    # Rate limiting
    rate_limit_requests: int = 100
    rate_limit_window: int = 60000  # 1 minute
    
    # AI Provider settings
    default_provider: str = "mock"
    providers: Dict[str, ProviderConfig] = Field(default_factory=dict)
    
    # Channel settings
    channels: Dict[str, ChannelConfig] = Field(default_factory=dict)
    
    model_config = {
        "env_prefix": "OPENCLAW_",
        "env_nested_delimiter": "__",
    }
    
    def __init__(self, **data):
        super().__init__(**data)
        
        # Initialize default providers if not set
        if not self.providers:
            self.providers = self._get_default_providers()
        
        # Initialize default channels if not set
        if not self.channels:
            self.channels = {
                "wechatbot": ChannelConfig(
                    name="wechatbot",
                    type="wechatbot",
                    enabled=True,
                    properties={
                        "endpoint": os.getenv("WECHATBOT_ENDPOINT", ""),
                        "token": os.getenv("WECHATBOT_TOKEN", ""),
                    },
                ),
                "websocket": ChannelConfig(
                    name="websocket",
                    type="websocket",
                    enabled=True,
                ),
            }
    
    def _get_default_providers(self) -> Dict[str, ProviderConfig]:
        """获取默认的国内大模型配置。"""
        return {
            # 智谱AI (GLM) - 推荐，免费额度充足
            "zhipu": ProviderConfig(
                name="zhipu",
                endpoint="https://open.bigmodel.cn/api/paas/v4",
                model="glm-4-flash",  # 免费模型
                api_key=os.getenv("ZHIPU_API_KEY"),
            ),
            
            # 通义千问 - 阿里云
            "qwen": ProviderConfig(
                name="qwen",
                endpoint="https://dashscope.aliyuncs.com/api/v1",
                model="qwen-turbo",  # 免费额度
                api_key=os.getenv("QWEN_API_KEY"),
            ),
            
            # 文心一言 - 百度
            "wenxin": ProviderConfig(
                name="wenxin",
                endpoint="https://aip.baidubce.com/rpc/2.0/ai_custom/v1/wenxinworkshop/chat",
                model="ernie-bot-turbo",  # 免费额度
                api_key=os.getenv("WENXIN_API_KEY"),
                properties={
                    "secret_key": os.getenv("WENXIN_SECRET_KEY", ""),
                },
            ),
            
            # 讯飞星火
            "spark": ProviderConfig(
                name="spark",
                endpoint="wss://spark-api.xf-yun.com/v3.5/chat",
                model="spark-v3.5",
                api_key=os.getenv("SPARK_APP_ID"),
                properties={
                    "api_key": os.getenv("SPARK_API_KEY", ""),
                    "api_secret": os.getenv("SPARK_API_SECRET", ""),
                },
            ),
            
            # Moonshot (Kimi)
            "moonshot": ProviderConfig(
                name="moonshot",
                endpoint="https://api.moonshot.cn/v1",
                model="moonshot-v1-8k",  # 免费额度
                api_key=os.getenv("MOONSHOT_API_KEY"),
            ),
            
            # DeepSeek
            "deepseek": ProviderConfig(
                name="deepseek",
                endpoint="https://api.deepseek.com/v1",
                model="deepseek-chat",  # 免费额度
                api_key=os.getenv("DEEPSEEK_API_KEY"),
            ),
        }
    
    @classmethod
    def from_file(cls, path: str) -> "OpenClawConfig":
        """Load configuration from file."""
        import yaml
        
        with open(path, "r", encoding="utf-8") as f:
            data = yaml.safe_load(f)
        
        return cls(**data)
    
    def get_provider_config(self, name: str) -> Optional[ProviderConfig]:
        """Get provider configuration by name."""
        return self.providers.get(name)
    
    def get_channel_config(self, name: str) -> Optional[ChannelConfig]:
        """Get channel configuration by name."""
        return self.channels.get(name)
