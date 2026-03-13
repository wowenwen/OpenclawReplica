"""
智谱AI (GLM) Provider implementation.

智谱AI提供ChatGLM系列大模型，有免费额度。
API文档: https://open.bigmodel.cn/dev/api
"""

import json
import time
from typing import List, Callable, Optional, Dict, Any
import httpx

from openclaw.config import ProviderConfig
from openclaw.provider.base import AIProvider
from openclaw.provider.message import ChatMessage

import logging

logger = logging.getLogger(__name__)


class ZhipuProvider(AIProvider):
    """
    智谱AI (GLM) Provider implementation.
    
    支持的模型:
    - glm-4: 最新旗舰模型
    - glm-4-flash: 快速响应模型（免费）
    - glm-3-turbo: 高性价比模型
    
    免费额度: 新用户赠送免费tokens
    API文档: https://open.bigmodel.cn/dev/api
    """
    
    API_BASE = "https://open.bigmodel.cn/api/paas/v4"
    
    def __init__(self, config: ProviderConfig):
        self.config = config
        self._model = config.model or "glm-4-flash"
        self._api_key = config.api_key
        self._client = httpx.AsyncClient(timeout=60.0)
    
    @property
    def name(self) -> str:
        return "zhipu"
    
    @property
    def display_name(self) -> str:
        return "智谱AI (GLM)"
    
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
        """Generate a response using 智谱AI API."""
        if not self.available:
            return "智谱AI API Key未配置。请设置 ZHIPU_API_KEY 环境变量。\n获取API Key: https://open.bigmodel.cn/"
        
        try:
            messages = [{"role": "user", "content": prompt}]
            return await self._chat(messages)
        except Exception as e:
            logger.error(f"智谱AI API error: {e}")
            raise
    
    async def generate_with_history(self, messages: List[ChatMessage]) -> str:
        """Generate a response with conversation history."""
        if not self.available:
            return "智谱AI API Key未配置。"
        
        formatted_messages = [
            {"role": msg.role, "content": msg.content}
            for msg in messages
        ]
        
        return await self._chat(formatted_messages)
    
    async def _chat(self, messages: List[Dict[str, str]]) -> str:
        """Call 智谱AI chat API."""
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
            logger.error(f"智谱AI API error: {response.status_code} - {error_msg}")
            raise Exception(f"API error: {response.status_code}")
        
        data = response.json()
        return data["choices"][0]["message"]["content"]
    
    async def stream_generate(self, prompt: str, callback: Callable[[str], None]) -> None:
        """Stream a response."""
        if not self.available:
            callback("智谱AI API Key未配置。")
            return
        
        # 智谱AI支持SSE流式输出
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
