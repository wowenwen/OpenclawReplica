"""
Moonshot (Kimi) Provider implementation.

Moonshot AI提供的Kimi大模型，有免费额度。
API文档: https://platform.moonshot.cn/docs
"""

import json
from typing import List, Callable, Dict
import httpx

from openclaw.config import ProviderConfig
from openclaw.provider.base import AIProvider
from openclaw.provider.message import ChatMessage

import logging

logger = logging.getLogger(__name__)


class MoonshotProvider(AIProvider):
    """
    Moonshot (Kimi) Provider implementation.
    
    支持的模型:
    - moonshot-v1-8k: 8K上下文（免费额度）
    - moonshot-v1-32k: 32K上下文
    - moonshot-v1-128k: 128K上下文
    
    免费额度: 新用户赠送免费tokens
    API文档: https://platform.moonshot.cn/docs
    
    特点:
    - 兼容OpenAI API格式
    - 支持长上下文
    - 支持联网搜索
    """
    
    API_BASE = "https://api.moonshot.cn/v1"
    
    def __init__(self, config: ProviderConfig):
        self.config = config
        self._model = config.model or "moonshot-v1-8k"
        self._api_key = config.api_key
        self._client = httpx.AsyncClient(timeout=60.0)
    
    @property
    def name(self) -> str:
        return "moonshot"
    
    @property
    def display_name(self) -> str:
        return "Moonshot (Kimi)"
    
    @property
    def available(self) -> bool:
        return self._api_key is not None and len(self._api_key) > 0
    
    @property
    def model(self) -> str:
        return self._model
    
    @model.setter
    def model(self, value: str):
        self._model = value
    
    async def generate(self, prompt: str) -> str:
        """Generate a response using Moonshot API."""
        if not self.available:
            return "Moonshot API Key未配置。请设置 MOONSHOT_API_KEY 环境变量。\n获取API Key: https://platform.moonshot.cn/"
        
        try:
            messages = [{"role": "user", "content": prompt}]
            return await self._chat(messages)
        except Exception as e:
            logger.error(f"Moonshot API error: {e}")
            raise
    
    async def generate_with_history(self, messages: List[ChatMessage]) -> str:
        """Generate a response with conversation history."""
        if not self.available:
            return "Moonshot API Key未配置。"
        
        formatted_messages = [
            {"role": msg.role, "content": msg.content}
            for msg in messages
        ]
        
        return await self._chat(formatted_messages)
    
    async def _chat(self, messages: List[Dict[str, str]]) -> str:
        """Call Moonshot chat API (OpenAI compatible)."""
        url = f"{self.API_BASE}/chat/completions"
        
        headers = {
            "Authorization": f"Bearer {self._api_key}",
            "Content-Type": "application/json",
        }
        
        payload = {
            "model": self._model,
            "messages": messages,
            "max_tokens": self.config.max_tokens,
            "temperature": self.config.temperature,
        }
        
        response = await self._client.post(url, headers=headers, json=payload)
        
        if response.status_code != 200:
            error_msg = response.text
            logger.error(f"Moonshot API error: {response.status_code} - {error_msg}")
            raise Exception(f"API error: {response.status_code}")
        
        data = response.json()
        return data["choices"][0]["message"]["content"]
    
    async def stream_generate(self, prompt: str, callback: Callable[[str], None]) -> None:
        """Stream a response."""
        if not self.available:
            callback("Moonshot API Key未配置。")
            return
        
        url = f"{self.API_BASE}/chat/completions"
        
        headers = {
            "Authorization": f"Bearer {self._api_key}",
            "Content-Type": "application/json",
        }
        
        payload = {
            "model": self._model,
            "messages": [{"role": "user", "content": prompt}],
            "stream": True,
        }
        
        async with self._client.stream("POST", url, headers=headers, json=payload) as response:
            async for line in response.aiter_lines():
                if line.startswith("data: "):
                    data_str = line[6:]
                    if data_str == "[DONE]":
                        break
                    try:
                        data = json.loads(data_str)
                        if "choices" in data and len(data["choices"]) > 0:
                            delta = data["choices"][0].get("delta", {})
                            content = delta.get("content", "")
                            if content:
                                callback(content)
                    except json.JSONDecodeError:
                        pass
    
    async def close(self):
        """Close the HTTP client."""
        await self._client.aclose()
