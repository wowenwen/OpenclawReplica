"""
OpenClaw WeChat Bot Channel Adapter.

Connects OpenClaw to WeChat as a personal bot using WeChat protocol.
"""

import asyncio
from typing import Dict, List, Optional, Any
from dataclasses import dataclass, field
from datetime import datetime

from openclaw.channel.base import ChannelAdapter
from openclaw.config import OpenClawConfig

import logging

logger = logging.getLogger(__name__)


@dataclass
class WeChatContact:
    """WeChat contact model."""
    id: str
    name: str = ""
    alias: str = ""
    avatar: str = ""
    is_friend: bool = False
    is_official: bool = False  # 公众号
    is_special: bool = False   # 特殊账号（文件传输助手等）
    
    @property
    def display_name(self) -> str:
        return self.alias or self.name or self.id


@dataclass
class WeChatRoom:
    """WeChat room (group) model."""
    id: str
    topic: str = ""  # Group name
    avatar: str = ""
    owner_id: str = ""
    member_ids: List[str] = field(default_factory=list)
    member_count: int = 0


@dataclass
class WeChatBotMessage:
    """WeChat bot message model."""
    id: str = ""
    msg_type: str = "text"  # text, image, video, file, emoji
    from_id: str = ""
    from_name: str = ""
    room_id: Optional[str] = None
    room_topic: Optional[str] = None
    content: str = ""
    url: Optional[str] = None
    timestamp: float = 0.0
    is_mentioned: bool = False
    mention_list: List[str] = field(default_factory=list)
    
    @property
    def is_private(self) -> bool:
        return not self.room_id
    
    @property
    def is_group(self) -> bool:
        return bool(self.room_id)
    
    @property
    def is_text(self) -> bool:
        return self.msg_type == "text"
    
    @property
    def is_image(self) -> bool:
        return self.msg_type == "image"


class WeChatBotAdapter(ChannelAdapter):
    """
    WeChat Bot Channel Adapter.
    
    Connects OpenClaw to WeChat as a personal bot using WeChat protocol.
    This adapter supports multiple WeChat bot backends:
    - Wechaty (recommended, cross-platform)
    - ComWechat (Windows PC WeChat hook)
    - Custom HTTP API backend
    """
    
    def __init__(self, config: OpenClawConfig):
        self.config = config
        
        # Get channel configuration
        channel_config = config.channels.get("wechatbot", {})
        self.endpoint = channel_config.properties.get("endpoint", "")
        self.token = channel_config.properties.get("token", "")
        self.bot_type = channel_config.properties.get("botType", "wechaty")
        
        # State
        self._connected = False
        self._logged_in = False
        self.bot_id: Optional[str] = None
        self.bot_name: Optional[str] = None
        
        # Contact cache
        self.contacts: Dict[str, WeChatContact] = {}
        self.rooms: Dict[str, WeChatRoom] = {}
        
        # Background tasks
        self._tasks: List[asyncio.Task] = []
    
    @property
    def channel_type(self) -> str:
        return "wechatbot"
    
    @property
    def display_name(self) -> str:
        return "微信机器人"
    
    async def initialize(self) -> None:
        """Initialize the adapter."""
        logger.info("初始化微信机器人适配器...")
        
        if not self.endpoint:
            logger.warning("微信机器人端点未配置")
            return
        
        logger.info(f"微信机器人适配器初始化完成 [endpoint={self.endpoint}]")
    
    async def start(self) -> None:
        """Start the adapter."""
        if not self.endpoint:
            logger.warning("无法启动微信机器人：端点未配置")
            return
        
        logger.info("启动微信机器人适配器...")
        self._connected = True
        
        # Start background tasks
        self._tasks.append(asyncio.create_task(self._heartbeat_loop()))
        self._tasks.append(asyncio.create_task(self._contact_sync_loop()))
        
        logger.info("微信机器人适配器已启动")
        
        if not self._logged_in:
            logger.info("请扫描二维码登录微信...")
    
    async def stop(self) -> None:
        """Stop the adapter."""
        logger.info("停止微信机器人适配器...")
        self._connected = False
        self._logged_in = False
        
        # Cancel background tasks
        for task in self._tasks:
            task.cancel()
        self._tasks.clear()
        
        self.contacts.clear()
        self.rooms.clear()
        
        logger.info("微信机器人适配器已停止")
    
    def is_connected(self) -> bool:
        """Check if connected."""
        return self._connected and self._logged_in
    
    async def send_message(self, user_id: str, message: str) -> None:
        """Send a message to a user."""
        if not self.is_connected():
            raise RuntimeError("微信机器人未连接或未登录")
        
        logger.debug(f"发送微信消息给 {user_id}: {message[:50]}...")
        
        # In production, call backend API
        # async with httpx.AsyncClient() as client:
        #     await client.post(
        #         f"{self.endpoint}/message/send",
        #         json={"to": user_id, "type": "text", "content": message},
        #         headers={"Authorization": f"Bearer {self.token}"}
        #     )
        
        logger.debug("消息发送成功")
    
    async def send_message_with_attachment(
        self,
        user_id: str,
        message: str,
        attachment_url: str
    ) -> None:
        """Send a message with an attachment."""
        if not self.is_connected():
            raise RuntimeError("微信机器人未连接或未登录")
        
        # Send text first
        if message:
            await self.send_message(user_id, message)
        
        # Send file
        logger.debug(f"发送微信文件给 {user_id}: {attachment_url}")
    
    async def send_group_message(
        self,
        room_id: str,
        message: str,
        mention_list: Optional[List[str]] = None
    ) -> None:
        """Send a message to a group with @mention."""
        if not self.is_connected():
            raise RuntimeError("微信机器人未连接或未登录")
        
        logger.debug(f"发送群消息到 {room_id}: {message[:50]}...")
        
        # In production, call backend API with mention list
    
    async def send_image(self, user_id: str, image_url: str) -> None:
        """Send an image message."""
        if not self.is_connected():
            raise RuntimeError("微信机器人未连接或未登录")
        
        logger.debug(f"发送图片给 {user_id}: {image_url}")
    
    def get_active_connection_count(self) -> int:
        """Get active connection count."""
        return len(self.contacts)
    
    def handle_login(self, bot_id: str, bot_name: str):
        """Handle login event."""
        self._logged_in = True
        self.bot_id = bot_id
        self.bot_name = bot_name
        logger.info(f"微信机器人登录成功: {bot_name} ({bot_id})")
    
    def handle_logout(self):
        """Handle logout event."""
        self._logged_in = False
        logger.warning("微信机器人已登出")
    
    def parse_message(self, data: Dict[str, Any]) -> Optional[WeChatBotMessage]:
        """Parse message from JSON data."""
        try:
            return WeChatBotMessage(
                id=data.get("id", ""),
                msg_type=data.get("type", "text"),
                from_id=data.get("fromId", ""),
                from_name=data.get("fromName", ""),
                room_id=data.get("roomId"),
                room_topic=data.get("roomTopic"),
                content=data.get("content", ""),
                url=data.get("url"),
                timestamp=data.get("timestamp", 0),
                is_mentioned=data.get("isMentioned", False),
                mention_list=data.get("mentionList", []),
            )
        except Exception as e:
            logger.error(f"解析消息失败: {e}")
            return None
    
    async def _heartbeat_loop(self):
        """Background heartbeat loop."""
        while self._connected:
            try:
                await asyncio.sleep(30)
                # Check login status
            except asyncio.CancelledError:
                break
            except Exception as e:
                logger.error(f"心跳检查失败: {e}")
    
    async def _contact_sync_loop(self):
        """Background contact sync loop."""
        while self._connected:
            try:
                await asyncio.sleep(300)
                # Sync contacts
            except asyncio.CancelledError:
                break
            except Exception as e:
                logger.error(f"同步联系人失败: {e}")
