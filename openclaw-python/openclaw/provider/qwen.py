"""
通义千问 Provider implementation.

阿里云通义千问大模型，有免费额度。
API文档: https://help.aliyun.com/zh/dashscope/
"""

import json
from typing import List, Callable, Dict
import httpx

from openclaw.config import ProviderConfig
from openclaw.provider.base import AIProvider
from openclaw.provider.message import ChatMessage

import logging

logger = logging.getLogger(__name__)


class QwenProvider(AIProvider):
    """
    通义千问 Provider implementation.
    
    支持的模型:
    - qwen-turbo: 快速响应模型（免费额度）
    - qwen-plus: 增强模型
    - qwen-max: 旗舰模型
    - qwen-long: 长文本模型
    
    免费额度: 新用户赠送免费tokens
    API文档: https://help.aliyun.com/zh/dashscope/
    """
    
    API_BASE = "https://dashscope.aliyuncs.com/api/v1/services/aigc/text-generation/generation"
    
    def __init__(self, config: ProviderConfig):
        self.config = config
        self._model = config.model or "qwen-turbo"
        self._api_key = config.api_key
        self._client = httpx.AsyncClient(timeout=60.0)
    
    @property
    def name(self) -> str:
        return "qwen"
    
    @property
    def display_name(self) -> str:
        return "通义千问"
    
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
        """Generate a response using 通义千问 API."""
        if not self.available:
            return "通义千问 API Key未配置。请设置 QWEN_API_KEY 环境变量。\n获取API Key: https://dashscope.console.aliyun.com/"
        
        try:
            messages = [{"role": "user", "content": prompt}]
            return await self._chat(messages)
        except Exception as e:
            logger.error(f"通义千问 API error: {e}")
            raise
    
    async def generate_with_history(self, messages: List[ChatMessage]) -> str:
        """Generate a response with conversation history."""
        if not self.available:
            return "通义千问 API Key未配置。"
        
        formatted_messages = [
            {"role": msg.role, "content": msg.content}
            for msg in messages
        ]
        
        return await self._chat(formatted_messages)
    
    async def _chat(self, messages: List[Dict[str, str]]) -> str:
        """Call 通义千问 chat API."""
        headers = {
            "Authorization": f"Bearer {self._api_key}",
            "Content-Type": "application/json",
        }
        
        payload = {
            "model": self._model,
            "input": {
                "messages": messages
            },
            "parameters": {
                "max_tokens": self.config.max_tokens,
                "temperature": self.config.temperature,
                "result_format": "message"
            }
        }
        
        response = await self._client.post(self.API_BASE, headers=headers, json=payload)
        
        if response.status_code != 200:
            error_msg = response.text
            logger.error(f"通义千问 API error: {response.status_code} - {error_msg}")
            raise Exception(f"API error: {response.status_code}")
        
        data = response.json()
        return data["output"]["choices"][0]["message"]["content"]
    
    async def stream_generate(self, prompt: str, callback: Callable[[str], None]) -> None:
        """Stream a response."""
        if not self.available:
            callback("通义千问 API Key未配置。")
            return
        
        headers = {
            "Authorization": f"Bearer {self._api_key}",
            "Content-Type": "application/json",
            "X-DashScope-SSE": "enable",
        }
        
        payload = {
            "model": self._model,
            "input": {
                "messages": [{"role": "user", "content": prompt}]
            },
            "parameters": {
                "result_format": "message"
            }
        }
        
        async with self._client.stream("POST", self.API_BASE, headers=headers, json=payload) as response:
            async for line in response.aiter_lines():
                if line.startswith("data:"):
                    data_str = line[5:].strip()
                    if data_str:
                        try:
                            data = json.loads(data_str)
                            output = data.get("output", {})
                            choices = output.get("choices", [])
                            if choices:
                                delta = choices[0].get("message", {})
                                content = delta.get("content", "")
                                if content:
                                    callback(content)
                        except json.JSONDecodeError:
                            pass
    
    async def close(self):
        """Close the HTTP client."""
        await self._client.aclose()
