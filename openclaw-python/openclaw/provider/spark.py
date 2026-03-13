"""
讯飞星火 Provider implementation.

讯飞星火认知大模型，有免费额度。
API文档: https://www.xfyun.cn/doc/spark/Web.html
"""

import json
import hmac
import base64
import hashlib
from datetime import datetime
from urllib.parse import urlencode, urlparse
from typing import List, Callable, Dict
import httpx

from openclaw.config import ProviderConfig
from openclaw.provider.base import AIProvider
from openclaw.provider.message import ChatMessage

import logging

logger = logging.getLogger(__name__)


class SparkProvider(AIProvider):
    """
    讯飞星火 Provider implementation.
    
    支持的模型:
    - spark-v1.5: Lite版本（免费）
    - spark-v2.0: Pro版本
    - spark-v3.0: Max版本
    - spark-v3.5: Ultra版本
    
    免费额度: 新用户赠送免费tokens
    API文档: https://www.xfyun.cn/doc/spark/Web.html
    """
    
    # 模型域名映射
    MODEL_DOMAINS = {
        "spark-v1.5": "ws://spark-api.xf-yun.com/v1.1/chat",
        "spark-v2.0": "ws://spark-api.xf-yun.com/v2.1/chat",
        "spark-v3.0": "ws://spark-api.xf-yun.com/v3.1/chat",
        "spark-v3.5": "ws://spark-api.xf-yun.com/v3.5/chat",
    }
    
    def __init__(self, config: ProviderConfig):
        self.config = config
        self._model = config.model or "spark-v3.5"
        # 讯飞需要APPID、API Key和API Secret
        self._app_id = config.api_key
        self._api_key = config.properties.get("api_key") if config.properties else None
        self._api_secret = config.properties.get("api_secret") if config.properties else None
        self._client = httpx.AsyncClient(timeout=60.0)
    
    @property
    def name(self) -> str:
        return "spark"
    
    @property
    def display_name(self) -> str:
        return "讯飞星火"
    
    @property
    def available(self) -> bool:
        return all([
            self._app_id,
            self._api_key,
            self._api_secret
        ])
    
    @property
    def model(self) -> str:
        return self._model
    
    @model.setter
    def model(self, value: str):
        self._model = value
    
    def _generate_auth_url(self) -> str:
        """生成认证URL."""
        url = self.MODEL_DOMAINS.get(self._model, self.MODEL_DOMAINS["spark-v3.5"])
        
        # 解析URL
        parsed = urlparse(url)
        host = parsed.netloc
        path = parsed.path
        
        # 生成时间戳
        now = datetime.utcnow()
        date = now.strftime("%a, %d %b %Y %H:%M:%S GMT")
        
        # 生成签名
        signature_origin = f"host: {host}\ndate: {date}\nGET {path} HTTP/1.1"
        signature_sha = hmac.new(
            self._api_secret.encode(),
            signature_origin.encode(),
            hashlib.sha256
        ).digest()
        signature = base64.b64encode(signature_sha).decode()
        
        authorization_origin = f'api_key="{self._api_key}", algorithm="hmac-sha256", headers="host date request-line", signature="{signature}"'
        authorization = base64.b64encode(authorization_origin.encode()).decode()
        
        # 构建完整URL
        params = {
            "authorization": authorization,
            "date": date,
            "host": host
        }
        
        return f"{url}?{urlencode(params)}"
    
    async def generate(self, prompt: str) -> str:
        """Generate a response using 讯飞星火 API."""
        if not self.available:
            return "讯飞星火 API Key未配置。请设置 SPARK_APP_ID、SPARK_API_KEY 和 SPARK_API_SECRET 环境变量。\n获取API Key: https://console.xfyun.cn/"
        
        try:
            # 讯飞星火使用WebSocket API
            # 这里使用HTTP模拟（实际生产环境应使用WebSocket）
            return await self._chat_http(prompt)
        except Exception as e:
            logger.error(f"讯飞星火 API error: {e}")
            raise
    
    async def generate_with_history(self, messages: List[ChatMessage]) -> str:
        """Generate a response with conversation history."""
        if not self.available:
            return "讯飞星火 API Key未配置。"
        
        # 转换消息格式
        formatted_messages = []
        for msg in messages:
            role = "user" if msg.role == "user" else "assistant"
            formatted_messages.append({
                "role": role,
                "content": msg.content
            })
        
        return await self._chat_http(formatted_messages[-1]["content"], formatted_messages[:-1])
    
    async def _chat_http(self, content: str, history: List[Dict] = None) -> str:
        """HTTP方式调用（简化版，实际应使用WebSocket）."""
        # 注意：讯飞星火官方API使用WebSocket
        # 这里提供一个简化的HTTP调用方式（如果讯飞提供了HTTP接口）
        
        # 由于讯飞星火主要使用WebSocket，这里返回提示信息
        return f"讯飞星火需要使用WebSocket连接。请配置WebSocket客户端进行调用。\n模型: {self._model}"
    
    async def stream_generate(self, prompt: str, callback: Callable[[str], None]) -> None:
        """Stream a response via WebSocket."""
        if not self.available:
            callback("讯飞星火 API Key未配置。")
            return
        
        # 讯飞星火使用WebSocket进行流式输出
        # 实际实现需要使用websockets库
        callback("讯飞星火流式输出需要WebSocket连接。")
    
    async def close(self):
        """Close the HTTP client."""
        await self._client.aclose()
