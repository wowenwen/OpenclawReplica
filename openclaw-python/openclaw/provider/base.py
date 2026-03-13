"""
OpenClaw AI Provider Base.

Defines the interface for AI providers.
"""

from abc import ABC, abstractmethod
from typing import List, Callable, Optional
from openclaw.provider.message import ChatMessage


class AIProvider(ABC):
    """
    AI Provider interface.
    
    Defines the interface for AI model providers.
    OpenClaw supports multiple AI backends:
    - OpenAI (GPT-4, GPT-3.5)
    - Anthropic (Claude)
    - Local models (Ollama, LM Studio)
    - Custom endpoints
    """
    
    @property
    @abstractmethod
    def name(self) -> str:
        """Get the provider name."""
        pass
    
    @property
    @abstractmethod
    def available(self) -> bool:
        """Check if the provider is available."""
        pass
    
    @abstractmethod
    async def generate(self, prompt: str) -> str:
        """
        Generate a response for the given prompt.
        
        Args:
            prompt: The input prompt
            
        Returns:
            The generated response
        """
        pass
    
    @abstractmethod
    async def generate_with_history(self, messages: List[ChatMessage]) -> str:
        """
        Generate a response with conversation history.
        
        Args:
            messages: The conversation messages
            
        Returns:
            The generated response
        """
        pass
    
    @abstractmethod
    async def stream_generate(
        self,
        prompt: str,
        callback: Callable[[str], None]
    ) -> None:
        """
        Stream a response for the given prompt.
        
        Args:
            prompt: The input prompt
            callback: The callback for each chunk
        """
        pass
    
    @property
    @abstractmethod
    def model(self) -> str:
        """Get the model identifier being used."""
        pass
    
    @model.setter
    def model(self, value: str):
        """Set the model to use."""
        pass
