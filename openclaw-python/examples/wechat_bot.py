"""
OpenClaw Example: WeChat Bot Integration

This example shows how to integrate with Wechaty.
"""

import asyncio
import httpx
from openclaw.config import OpenClawConfig
from openclaw.agent import AgentRunner
from openclaw.skill import SkillRegistry
from openclaw.provider import AIProviderManager


class WechatyBridge:
    """
    Bridge between Wechaty and OpenClaw.
    
    This class receives messages from Wechaty and forwards them
    to OpenClaw for processing.
    """
    
    def __init__(
        self,
        openclaw_url: str = "http://localhost:8080",
        wechaty_endpoint: str = "http://localhost:3000",
    ):
        self.openclaw_url = openclaw_url
        self.wechaty_endpoint = wechaty_endpoint
        self.client = httpx.AsyncClient()
    
    async def send_to_openclaw(self, message: dict) -> dict:
        """Send a message to OpenClaw."""
        response = await self.client.post(
            f"{self.openclaw_url}/wechatbot/message",
            json=message,
        )
        return response.json()
    
    async def send_event_to_openclaw(self, event: dict) -> dict:
        """Send an event to OpenClaw."""
        response = await self.client.post(
            f"{self.openclaw_url}/wechatbot/event",
            json=event,
        )
        return response.json()
    
    async def send_message_to_wechat(self, user_id: str, message: str):
        """Send a message through Wechaty."""
        await self.client.post(
            f"{self.wechaty_endpoint}/message/send",
            json={
                "to": user_id,
                "type": "text",
                "content": message,
            }
        )


# Example Wechaty handler
"""
// Wechaty side (JavaScript/TypeScript)

import { WechatyBuilder } from 'wechaty'

const bot = WechatyBuilder.build()
const OPENCLAW_URL = 'http://localhost:8080'

bot.on('login', async (user) => {
  // Notify OpenClaw about login
  await fetch(`${OPENCLAW_URL}/wechatbot/event`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({
      type: 'login',
      botId: user.id,
      botName: user.name(),
    })
  })
})

bot.on('message', async (message) => {
  // Forward message to OpenClaw
  const response = await fetch(`${OPENCLAW_URL}/wechatbot/message`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({
      id: message.id,
      type: message.type(),
      fromId: message.talker().id,
      fromName: message.talker().name(),
      roomId: message.room()?.id,
      roomTopic: message.room()?.topic,
      content: message.text(),
      timestamp: Date.now(),
      isMentioned: await message.mentionSelf(),
    })
  })
  
  console.log(await response.json())
})

bot.start()
"""


async def main():
    """Example main function."""
    config = OpenClawConfig()
    
    # Initialize OpenClaw components
    skill_registry = SkillRegistry()
    await skill_registry.load_default_skills()
    
    provider_manager = AIProviderManager(config)
    agent_runner = AgentRunner(config, skill_registry, provider_manager)
    await agent_runner.start()
    
    # Create bridge
    bridge = WechatyBridge()
    
    # Simulate receiving a message
    message = {
        "id": "msg-001",
        "type": "text",
        "fromId": "wxid_test",
        "fromName": "测试用户",
        "content": "你好！",
        "timestamp": 1234567890,
    }
    
    result = await bridge.send_to_openclaw(message)
    print(f"OpenClaw response: {result}")
    
    await agent_runner.stop()


if __name__ == "__main__":
    asyncio.run(main())
