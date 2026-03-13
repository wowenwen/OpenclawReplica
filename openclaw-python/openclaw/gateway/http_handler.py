"""
OpenClaw HTTP Handler.

Handles HTTP requests for the OpenClaw Gateway.
"""

import time
from typing import Any, Dict, Optional
from fastapi.responses import HTMLResponse, JSONResponse

from openclaw.config import OpenClawConfig
from openclaw.agent import AgentRunner
from openclaw.skill import SkillRegistry
from openclaw.channel import ChannelManager
from openclaw.security import SecurityManager

import logging

logger = logging.getLogger(__name__)


class HTTPHandler:
    """
    HTTP Handler for REST API endpoints.
    
    Provides management and monitoring endpoints for OpenClaw:
    - GET /health - Health check endpoint
    - GET /api/status - Server status and statistics
    - GET /api/channels - List connected channels
    - GET /api/skills - List available skills
    - POST /api/message - Send a message through the gateway
    - POST /wechatbot/message - WeChat Bot message callback
    - POST /wechatbot/event - WeChat Bot event callback
    - GET /wechatbot/status - WeChat Bot status
    """
    
    def __init__(
        self,
        config: OpenClawConfig,
        agent_runner: AgentRunner,
        skill_registry: SkillRegistry,
        channel_manager: ChannelManager,
        security_manager: SecurityManager,
    ):
        self.config = config
        self.agent_runner = agent_runner
        self.skill_registry = skill_registry
        self.channel_manager = channel_manager
        self.security_manager = security_manager
        self.start_time = time.time()
    
    def handle_root(self) -> HTMLResponse:
        """Handle root endpoint."""
        html = f"""
        <!DOCTYPE html>
        <html>
        <head>
            <title>OpenClaw Python - AI Assistant Gateway</title>
            <style>
                body {{ font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, sans-serif; 
                       max-width: 800px; margin: 50px auto; padding: 20px; background: #1a1a2e; color: #eee; }}
                h1 {{ color: #ff6b6b; }}
                .endpoint {{ background: #16213e; padding: 15px; margin: 10px 0; border-radius: 8px; }}
                code {{ background: #0f3460; padding: 2px 6px; border-radius: 4px; }}
                a {{ color: #4ecdc4; }}
                .section {{ margin-top: 30px; }}
            </style>
        </head>
        <body>
            <h1>🦞 OpenClaw Python</h1>
            <p>Your self-hosted AI assistant gateway is running!</p>
            
            <div class="section">
                <h2>API Endpoints</h2>
                <div class="endpoint">
                    <code>GET /health</code> - Health check
                </div>
                <div class="endpoint">
                    <code>GET /api/status</code> - Server status
                </div>
                <div class="endpoint">
                    <code>GET /api/channels</code> - List channels
                </div>
                <div class="endpoint">
                    <code>GET /api/skills</code> - List skills
                </div>
                <div class="endpoint">
                    <code>POST /api/message</code> - Send message
                </div>
                <div class="endpoint">
                    <code>WS /ws</code> - WebSocket endpoint
                </div>
            </div>
            
            <div class="section">
                <h2>微信机器人接入</h2>
                <p>配置微信机器人后端（Wechaty/ComWechat）推送消息到：</p>
                <div class="endpoint">
                    <code>POST /wechatbot/message</code> - 接收消息
                </div>
                <div class="endpoint">
                    <code>POST /wechatbot/event</code> - 接收事件
                </div>
                <div class="endpoint">
                    <code>GET /wechatbot/status</code> - 机器人状态
                </div>
            </div>
            
            <div class="section">
                <h2>Documentation</h2>
                <p>Visit <a href="https://docs.openclaw.ai">docs.openclaw.ai</a> for full documentation.</p>
            </div>
        </body>
        </html>
        """
        return HTMLResponse(content=html)
    
    def handle_health(self) -> Dict[str, Any]:
        """Handle health check endpoint."""
        return {
            "status": "healthy",
            "timestamp": int(time.time() * 1000),
            "version": "1.0.0",
        }
    
    async def handle_status(self) -> Dict[str, Any]:
        """Handle status endpoint."""
        return {
            "version": "1.0.0",
            "uptime": int(time.time() - self.start_time),
            "host": self.config.host,
            "port": self.config.port,
            "debug": self.config.debug,
            "agent_status": self.agent_runner.status.value,
            "skill_count": self.skill_registry.skill_count,
            "channel_count": len(self.channel_manager.get_all_adapters()),
        }
    
    async def handle_channels(self) -> Dict[str, Any]:
        """Handle channels endpoint."""
        adapters = self.channel_manager.get_all_adapters()
        return {
            "channels": [
                {
                    "type": adapter.channel_type,
                    "display_name": adapter.display_name,
                    "connected": adapter.is_connected(),
                }
                for adapter in adapters
            ]
        }
    
    async def handle_skills(self) -> Dict[str, Any]:
        """Handle skills endpoint."""
        skills = self.skill_registry.get_all_skills()
        return {
            "skills": [
                {
                    "name": skill.name,
                    "description": skill.description,
                    "version": skill.version,
                    "category": skill.category,
                }
                for skill in skills
            ]
        }
    
    async def handle_message(self, body: Dict[str, Any]) -> Dict[str, Any]:
        """Handle message endpoint."""
        user_id = body.get("userId", "anonymous")
        channel = body.get("channel", "api")
        content = body.get("content", "")
        
        # Process message asynchronously
        response = await self.agent_runner.process_message(user_id, channel, content)
        
        return {
            "status": "success",
            "response": response,
        }
    
    async def handle_wechatbot_message(self, body: Dict[str, Any]) -> Dict[str, Any]:
        """Handle WeChat Bot message callback."""
        logger.info(f"Received WeChat Bot message: {body.get('id', 'unknown')}")
        
        # Get WeChat Bot adapter
        adapter = self.channel_manager.get_adapter("wechatbot")
        if adapter is None:
            return {"status": "error", "message": "WeChat Bot adapter not configured"}
        
        # Parse message
        message = adapter.parse_message(body)
        if message is None:
            return {"status": "error", "message": "Invalid message format"}
        
        # Process through agent
        user_id = message.get("fromId", "")
        if message.get("roomId"):
            user_id = message["roomId"]  # Use room ID for group messages
        
        content = message.get("content", "")
        
        response = await self.agent_runner.process_message(user_id, "wechatbot", content)
        
        # Send response back
        if message.get("roomId"):
            # Group message - mention the sender
            await adapter.send_group_message(
                message["roomId"], response, [message.get("fromId")]
            )
        else:
            # Private message
            await adapter.send_message(user_id, response)
        
        return {"status": "success", "messageId": message.get("id")}
    
    async def handle_wechatbot_event(self, body: Dict[str, Any]) -> Dict[str, Any]:
        """Handle WeChat Bot event callback."""
        event_type = body.get("type", "unknown")
        logger.info(f"Received WeChat Bot event: {event_type}")
        
        adapter = self.channel_manager.get_adapter("wechatbot")
        if adapter is None:
            return {"status": "error", "message": "WeChat Bot adapter not configured"}
        
        # Handle different event types
        if event_type == "login":
            bot_id = body.get("botId", "")
            bot_name = body.get("botName", "")
            adapter.handle_login(bot_id, bot_name)
            logger.info(f"WeChat Bot logged in: {bot_name} ({bot_id})")
        
        elif event_type == "logout":
            adapter.handle_logout()
            logger.info("WeChat Bot logged out")
        
        elif event_type == "scan":
            qr_code_url = body.get("qrcodeUrl", "")
            logger.info(f"Please scan QR code: {qr_code_url}")
        
        return {"status": "success"}
    
    async def handle_wechatbot_status(self) -> Dict[str, Any]:
        """Handle WeChat Bot status endpoint."""
        adapter = self.channel_manager.get_adapter("wechatbot")
        
        if adapter is None:
            return {
                "connected": False,
                "message": "WeChat Bot adapter not configured",
            }
        
        return {
            "connected": adapter.is_connected(),
            "channel_type": adapter.channel_type,
            "display_name": adapter.display_name,
            "bot_id": getattr(adapter, "bot_id", None),
            "bot_name": getattr(adapter, "bot_name", None),
        }
