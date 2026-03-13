"""
OpenClaw Agent Runner.

Processes messages through the AI agent pipeline.
"""

import asyncio
from enum import Enum
from typing import Dict, List, Any, Optional
from dataclasses import dataclass, field
from datetime import datetime
import time

from openclaw.config import OpenClawConfig
from openclaw.skill import SkillRegistry
from openclaw.provider import AIProviderManager
from openclaw.agent.context import AgentContext

import logging

logger = logging.getLogger(__name__)


class AgentStatus(Enum):
    """Agent status enumeration."""
    STARTING = "starting"
    READY = "ready"
    PROCESSING = "processing"
    PAUSED = "paused"
    SHUTTING_DOWN = "shutting_down"
    STOPPED = "stopped"
    ERROR = "error"


class AgentRunner:
    """
    Agent Runner.
    
    Processes messages through the AI agent pipeline:
    1. Parse and validate the incoming message
    2. Check for skill triggers
    3. Execute relevant skills
    4. Generate AI response if needed
    5. Return the response
    """
    
    def __init__(
        self,
        config: OpenClawConfig,
        skill_registry: SkillRegistry,
        provider_manager: AIProviderManager,
    ):
        self.config = config
        self.skill_registry = skill_registry
        self.provider_manager = provider_manager
        
        self._status = AgentStatus.STARTING
        self._conversation_history: Dict[str, List[Dict[str, str]]] = {}
        self._executor = asyncio.ThreadPoolExecutor(max_workers=config.max_agent_threads)
    
    @property
    def status(self) -> AgentStatus:
        """Get current agent status."""
        return self._status
    
    async def start(self):
        """Start the agent runner."""
        logger.info("Starting Agent Runner...")
        self._status = AgentStatus.READY
        logger.info(f"Agent Runner started with {self.config.max_agent_threads} threads")
    
    async def stop(self):
        """Stop the agent runner."""
        logger.info("Stopping Agent Runner...")
        self._status = AgentStatus.SHUTTING_DOWN
        
        self._executor.shutdown(wait=True)
        
        self._status = AgentStatus.STOPPED
        logger.info("Agent Runner stopped")
    
    async def process_message(
        self,
        user_id: str,
        channel: str,
        content: str,
        context: Optional[AgentContext] = None,
    ) -> str:
        """
        Process a message from a user.
        
        Args:
            user_id: The user ID
            channel: The channel type
            content: The message content
            context: Additional context for processing
            
        Returns:
            The agent's response
        """
        self._status = AgentStatus.PROCESSING
        
        try:
            logger.info(f"Processing message from user {user_id} on {channel}: {content[:50]}...")
            
            # Validate message
            if not content or not content.strip():
                return "I didn't receive any message. How can I help you?"
            
            # Check message length
            if len(content) > self.config.max_message_length:
                return f"Your message is too long. Please keep it under {self.config.max_message_length} characters."
            
            # Check for skill triggers
            skill_response = await self._check_and_execute_skills(user_id, content, context)
            if skill_response:
                return skill_response
            
            # Process through AI provider
            response = await self._generate_ai_response(user_id, channel, content, context)
            
            # Update conversation history
            self._update_conversation_history(user_id, "user", content)
            self._update_conversation_history(user_id, "assistant", response)
            
            return response
            
        except Exception as e:
            logger.error(f"Error processing message for user {user_id}: {e}")
            return "I encountered an error while processing your message. Please try again."
        finally:
            self._status = AgentStatus.READY
    
    async def execute_skill(
        self,
        user_id: str,
        skill_name: str,
        params: Any,
    ) -> str:
        """Execute a skill for a user."""
        logger.info(f"Executing skill '{skill_name}' for user {user_id}")
        
        skill = self.skill_registry.get_skill(skill_name)
        if skill is None:
            return f"Skill not found: {skill_name}"
        
        try:
            return await skill.execute(params)
        except Exception as e:
            logger.error(f"Error executing skill '{skill_name}': {e}")
            return f"Error executing skill: {e}"
    
    async def _check_and_execute_skills(
        self,
        user_id: str,
        content: str,
        context: Optional[AgentContext],
    ) -> Optional[str]:
        """Check for skill triggers and execute."""
        # Check for command prefix
        if content.startswith("/"):
            parts = content[1:].split(maxsplit=1)
            skill_name = parts[0]
            args = parts[1] if len(parts) > 1 else ""
            
            skill = self.skill_registry.get_skill(skill_name)
            if skill:
                try:
                    return await skill.execute({
                        "user_id": user_id,
                        "args": args,
                        "context": context,
                    })
                except Exception as e:
                    logger.error(f"Error executing skill {skill_name}: {e}")
                    return f"Error executing skill: {e}"
        
        # Check for skill triggers (keywords, patterns, etc.)
        for skill in self.skill_registry.get_all_skills():
            if skill.should_trigger(content):
                try:
                    return await skill.execute({
                        "user_id": user_id,
                        "content": content,
                        "context": context,
                    })
                except Exception as e:
                    logger.error(f"Error executing triggered skill {skill.name}: {e}")
        
        return None
    
    async def _generate_ai_response(
        self,
        user_id: str,
        channel: str,
        content: str,
        context: Optional[AgentContext],
    ) -> str:
        """Generate AI response."""
        try:
            # Get conversation history
            history = self._conversation_history.get(user_id, [])
            
            # Build the prompt with context
            prompt_lines = [
                "You are OpenClaw, a helpful AI assistant.",
                f"You are communicating via {channel}.",
                "Be concise, helpful, and friendly.",
                "",
            ]
            
            # Add recent conversation history
            history_limit = 10
            start = max(0, len(history) - history_limit)
            for msg in history[start:]:
                prompt_lines.append(f"{msg['role']}: {msg['content']}")
            
            prompt_lines.append(f"user: {content}")
            prompt_lines.append("assistant:")
            
            prompt = "\n".join(prompt_lines)
            
            # Call AI provider
            return await self.provider_manager.generate_response(
                self.config.default_provider, prompt
            )
            
        except Exception as e:
            logger.error(f"Error generating AI response: {e}")
            return "I'm having trouble connecting to my AI backend. Please try again later."
    
    def _update_conversation_history(self, user_id: str, role: str, content: str):
        """Update conversation history."""
        if user_id not in self._conversation_history:
            self._conversation_history[user_id] = []
        
        self._conversation_history[user_id].append({
            "role": role,
            "content": content,
            "timestamp": datetime.now().isoformat(),
        })
        
        # Limit history size
        history = self._conversation_history[user_id]
        while len(history) > 100:
            history.pop(0)
    
    def get_conversation_history(self, user_id: str) -> List[Dict[str, str]]:
        """Get conversation history for a user."""
        return self._conversation_history.get(user_id, [])
    
    def clear_conversation_history(self, user_id: str):
        """Clear conversation history for a user."""
        if user_id in self._conversation_history:
            del self._conversation_history[user_id]
