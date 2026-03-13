"""
文心一言 Provider implementation.

百度文心一言大模型，有免费额度。
API文档: https://cloud.baidu.com/doc/WENXINWORKSHOP/index.html
"""

import json
from typing import List, Callable, Dict
import httpx

from openclaw.config import ProviderConfig
from openclaw.provider.base import AIProvider
from openclaw.provider.message import ChatMessage

import logging

logger = logging.getLogger(__name__)


class WenxinProvider(AIProvider):
    """
    文心一言 Provider implementation.
    
    支持的模型:
    - ERNIE-Bot-4: 旗舰模型
    - ERNIE-Bot: 标准模型
    - ERNIE-Bot-turbo: 快速模型（免费额度）
    
    免费额度: 新用户赠送免费tokens
    API文档: https://cloud.baidu.com/doc/WENXINWORKSHOP/index.html
    """
    
    API_BASE = "https://aip.baidubce.com/rpc/2.0/ai_custom/v1/wenxinworkshop/chat"
    
    # 模型端点映射
    MODEL_ENDPOINTS = {
        "ernie-bot-4": "completions_pro",
        "ernie-bot": "completions",
        "ernie-bot-turbo": "eb-instant",
        "glm-4": "completions_pro",
    }
    
    def __init__(self, config: ProviderConfig):
        self.config = config
        self._model = config.model or "ernie-bot-turbo"
        # 文心一言需要API Key和Secret Key
        self._api_key = config.api_key
        self._secret_key = config.properties.get("secret_key") if config.properties else None
        self._access_token = None
        self._client = httpx.AsyncClient(timeout=60.0)
    
    @property
    def name(self) -> str:
        return "wenxin"
    
    @property
    def display_name(self) -> str:
        return "文心一言"
    
    @property
    def available(self) -> bool:
        return self._api_key is not None and self._secret_key is not None
    
    @property
    def model(self) -> str:
        return self._model
    
    @model.setter
    def model(self, value: str):
        self._model = value
    
    async def _get_access_token(self) -> str:
        """获取百度API Access Token."""
        if self._access_token:
            return self._access_token
        
        url = "https://aip.baidubce.com/oauth/2.0/token"
        params = {
            "grant_type": "client_credentials",
            "client_id": self._api_key,
            "client_secret": self._secret_key,
        }
        
        response = await self._client.get(url, params=params)
        data = response.json()
        self._access_token = data.get("access_token")
        return self._access_token
    
    async def generate(self, prompt: str) -> str:
        """Generate a response using 文心一言 API."""
        if not self.available:
            return "文心一言 API Key未配置。请设置 WENXIN_API_KEY 和 WENXIN_SECRET_KEY 环境变量。\n获取API Key: https://console.bce.baidu.com/qianfan/"
        
        try:
            messages = [{"role": "user", "content": prompt}]
            return await self._chat(messages)
        except Exception as e:
            logger.error(f"文心一言 API error: {e}")
            raise
    
    async def generate_with_history(self, messages: List[ChatMessage]) -> str:
        """Generate a response with conversation history."""
        if not self.available:
            return "文心一言 API Key未配置。"
        
        formatted_messages = [
            {"role": msg.role, "content": msg.content}
            for msg in messages
        ]
        
        return await self._chat(formatted_messages)
    
    async def _chat(self, messages: List[Dict[str, str]]) -> str:
        """Call 文心一言 chat API."""
        access_token = await self._get_access_token()
        
        # 获取模型端点
        endpoint = self.MODEL_ENDPOINTS.get(self._model, "eb-instant")
        url = f"{self.API_BASE}/{endpoint}?access_token={access_token}"
        
        payload = {
            "messages": messages,
            "max_output_tokens": self.config.max_tokens,
            "temperature": self.config.temperature,
        }
        
        response = await self._client.post(url, json=payload)
        
        if response.status_code != 200:
            error_msg = response.text
            logger.error(f"文心一言 API error: {response.status_code} - {error_msg}")
            raise Exception(f"API error: {response.status_code}")
        
        data = response.json()
        return data["result"]
    
    async def stream_generate(self, prompt: str, callback: Callable[[str], None]) -> None:
        """Stream a response."""
        if not self.available:
            callback("文心一言 API Key未配置。")
            return
        
        access_token = await self._get_access_token()
        endpoint = self.MODEL_ENDPOINTS.get(self._model, "eb-instant")
        url = f"{self.API_BASE}/{endpoint}?access_token={access_token}"
        
        payload = {
            "messages": [{"role": "user", "content": prompt}],
            "stream": True,
        }
        
        async with self._client.stream("POST", url, json=payload) as response:
            async for line in response.aiter_lines():
                if line.startswith("data: "):
                    data_str = line[6:]
                    try:
                        data = json.loads(data_str)
                        result = data.get("result", "")
                        if result:
                            callback(result)
                    except json.JSONDecodeError:
                        pass
    
    async def close(self):
        """Close the HTTP client."""
        await self._client.aclose()
