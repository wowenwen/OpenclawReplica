"""
OpenClaw Gateway Server.

A FastAPI-based gateway server that handles HTTP and WebSocket connections.
"""

import asyncio
import logging
from typing import Optional, Callable, Any
from contextlib import asynccontextmanager

from fastapi import FastAPI, Request
from fastapi.responses import HTMLResponse, JSONResponse
from fastapi.middleware.cors import CORSMiddleware
import uvicorn

from openclaw.config import OpenClawConfig
from openclaw.agent import AgentRunner
from openclaw.skill import SkillRegistry
from openclaw.channel import ChannelManager
from openclaw.provider import AIProviderManager
from openclaw.security import SecurityManager
from openclaw.storage import StorageService
from openclaw.gateway.websocket_handler import WebSocketHandler
from openclaw.gateway.http_handler import HTTPHandler

logger = logging.getLogger(__name__)


class GatewayServer:
    """
    OpenClaw Gateway Server.
    
    The Gateway is a WebSocket/HTTP server that connects to messaging platforms
    and control interfaces, dispatching each routed message to the Agent
    for processing.
    
    Features:
    - WebSocket server for real-time communication
    - HTTP REST API for management and configuration
    - SSL/TLS support for secure connections
    - Rate limiting and connection management
    - Authentication and authorization
    """
    
    def __init__(
        self,
        config: OpenClawConfig,
        agent_runner: AgentRunner,
        skill_registry: SkillRegistry,
        channel_manager: ChannelManager,
        provider_manager: AIProviderManager,
        security_manager: SecurityManager,
        storage: StorageService,
    ):
        self.config = config
        self.agent_runner = agent_runner
        self.skill_registry = skill_registry
        self.channel_manager = channel_manager
        self.provider_manager = provider_manager
        self.security_manager = security_manager
        self.storage = storage
        
        self.app: Optional[FastAPI] = None
        self.ws_handler: Optional[WebSocketHandler] = None
        self.http_handler: Optional[HTTPHandler] = None
        self._server: Optional[uvicorn.Server] = None
        
    @asynccontextmanager
    async def lifespan(self, app: FastAPI):
        """Application lifespan manager."""
        logger.info("🦞 OpenClaw Gateway starting up...")
        
        # Initialize storage
        await self.storage.initialize()
        logger.info("Storage initialized")
        
        # Load skills
        await self.skill_registry.load_default_skills()
        logger.info(f"Loaded {self.skill_registry.skill_count} skills")
        
        # Start channels
        await self.channel_manager.start_all()
        logger.info("Channels started")
        
        yield
        
        # Cleanup
        logger.info("🦞 OpenClaw Gateway shutting down...")
        await self.channel_manager.stop_all()
        await self.storage.close()
        logger.info("Gateway shutdown complete")
    
    def create_app(self) -> FastAPI:
        """Create and configure the FastAPI application."""
        self.app = FastAPI(
            title="OpenClaw",
            description="A self-hosted AI assistant gateway",
            version="1.0.0",
            lifespan=self.lifespan,
        )
        
        # Add CORS middleware
        self.app.add_middleware(
            CORSMiddleware,
            allow_origins=["*"],
            allow_credentials=True,
            allow_methods=["*"],
            allow_headers=["*"],
        )
        
        # Initialize handlers
        self.ws_handler = WebSocketHandler(
            self.config, self.agent_runner, self.security_manager
        )
        self.http_handler = HTTPHandler(
            self.config,
            self.agent_runner,
            self.skill_registry,
            self.channel_manager,
            self.security_manager,
        )
        
        # Register routes
        self._register_routes()
        
        return self.app
    
    def _register_routes(self):
        """Register all routes."""
        
        @self.app.get("/", response_class=HTMLResponse)
        async def root():
            return self.http_handler.handle_root()
        
        @self.app.get("/health")
        async def health():
            return self.http_handler.handle_health()
        
        @self.app.get("/api/status")
        async def status():
            return await self.http_handler.handle_status()
        
        @self.app.get("/api/channels")
        async def channels():
            return await self.http_handler.handle_channels()
        
        @self.app.get("/api/skills")
        async def skills():
            return await self.http_handler.handle_skills()
        
        @self.app.post("/api/message")
        async def message(request: Request):
            body = await request.json()
            return await self.http_handler.handle_message(body)
        
        # WebSocket endpoint
        @self.app.websocket("/ws")
        async def websocket_endpoint(websocket):
            await self.ws_handler.handle_connection(websocket)
        
        # WeChat Bot endpoints
        @self.app.post("/wechatbot/message")
        async def wechatbot_message(request: Request):
            body = await request.json()
            return await self.http_handler.handle_wechatbot_message(body)
        
        @self.app.post("/wechatbot/event")
        async def wechatbot_event(request: Request):
            body = await request.json()
            return await self.http_handler.handle_wechatbot_event(body)
        
        @self.app.get("/wechatbot/status")
        async def wechatbot_status():
            return await self.http_handler.handle_wechatbot_status()
    
    async def start(self):
        """Start the gateway server."""
        if self.app is None:
            self.create_app()
        
        config = uvicorn.Config(
            self.app,
            host=self.config.host,
            port=self.config.port,
            log_level="debug" if self.config.debug else "info",
        )
        
        self._server = uvicorn.Server(config)
        logger.info(f"Starting OpenClaw Gateway on {self.config.host}:{self.config.port}")
        
        await self._server.serve()
    
    async def stop(self):
        """Stop the gateway server."""
        if self._server:
            self._server.should_exit = True
            logger.info("Gateway server stopped")
    
    def run(self):
        """Run the gateway server (blocking)."""
        asyncio.run(self.start())
