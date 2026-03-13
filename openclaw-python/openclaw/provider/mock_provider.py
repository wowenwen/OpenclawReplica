"""
Mock Provider for testing and demo.
"""

from typing import List, Callable
import asyncio
from openclaw.provider.base import AIProvider
from openclaw.provider.message import ChatMessage

import logging

logger = logging.getLogger(__name__)


class MockProvider(AIProvider):
    """Mock Provider for testing and demo."""
    
    def __init__(self):
        self._model = "mock-model"
    
    @property
    def name(self) -> str:
        return "mock"
    
    @property
    def available(self) -> bool:
        return True
    
    @property
    def model(self) -> str:
        return self._model
    
    @model.setter
    def model(self, value: str):
        self._model = value
    
    async def generate(self, prompt: str) -> str:
        """Generate a simulated response."""
        # Simulate processing delay
        await asyncio.sleep(0.1)
        
        prompt_lower = prompt.lower()
        
        if "hello" in prompt_lower or "hi" in prompt_lower:
            return "Hello! I'm OpenClaw, your personal AI assistant. How can I help you today?"
        
        if "help" in prompt_lower:
            return "I'm here to help! You can ask me questions, use commands like /help to see available skills, or just chat with me. What would you like to do?"
        
        if "who are you" in prompt_lower or "what are you" in prompt_lower:
            return "I'm OpenClaw, a self-hosted AI assistant running on your own infrastructure. I can help with various tasks through my skills system. Try /help to see what I can do!"
        
        # Default response
        content = prompt.split("user:")[-1].strip() if "user:" in prompt else prompt
        if len(content) > 100:
            content = content[:100] + "..."
        
        return f"I understand you said: \"{content}\"\n\nTo get real AI responses, configure an AI provider (OpenAI, Anthropic, or local model)."
    
    async def generate_with_history(self, messages: List[ChatMessage]) -> str:
        """Generate a response with conversation history."""
        # Get the last user message
        for msg in reversed(messages):
            if msg.role == "user":
                return await self.generate(msg.content)
        return await self.generate("Hello")
    
    async def stream_generate(self, prompt: str, callback: Callable[[str], None]) -> None:
        """Stream a response word by word."""
        response = await self.generate(prompt)
        words = response.split()
        for word in words:
            callback(word + " ")
            await asyncio.sleep(0.05)
