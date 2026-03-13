"""
OpenClaw WebSocket Handler.

Handles WebSocket connections for real-time communication.
"""

import asyncio
import json
import time
import uuid
from typing import Dict, Any, Optional, Set
from dataclasses import dataclass, field
from fastapi import WebSocket, WebSocketDisconnect

from openclaw.config import OpenClawConfig
from openclaw.agent import AgentRunner
from openclaw.security import SecurityManager

import logging

logger = logging.getLogger(__name__)


@dataclass
class Connection:
    """WebSocket connection data."""
    connection_id: str
    websocket: WebSocket
    authenticated: bool = False
    user_id: Optional[str] = None
    connected_at: float = field(default_factory=time.time)


class WebSocketHandler:
    """
    WebSocket Handler for real-time communication.
    
    Handles WebSocket connections from messaging platforms and clients.
    Implements the OpenClaw message protocol for bidirectional communication.
    
    Message Format:
    {
        "type": "message" | "command" | "response" | "error",
        "channel": "websocket",
        "userId": "unique user identifier",
        "content": "message content or command payload",
        "timestamp": "ISO 8601 timestamp",
        "metadata": { ... optional metadata ... }
    }
    """
    
    def __init__(
        self,
        config: OpenClawConfig,
        agent_runner: AgentRunner,
        security_manager: SecurityManager,
    ):
        self.config = config
        self.agent_runner = agent_runner
        self.security_manager = security_manager
        
        # Active connections
        self.connections: Dict[str, Connection] = {}
        self.user_connections: Dict[str, Set[str]] = {}  # user_id -> connection_ids
    
    async def handle_connection(self, websocket: WebSocket):
        """Handle a new WebSocket connection."""
        await websocket.accept()
        
        connection_id = self._generate_connection_id()
        connection = Connection(
            connection_id=connection_id,
            websocket=websocket,
        )
        
        self.connections[connection_id] = connection
        logger.info(f"WebSocket connection established: {connection_id}")
        
        try:
            while True:
                # Receive message
                data = await websocket.receive_text()
                
                try:
                    message = json.loads(data)
                    await self._handle_message(connection, message)
                except json.JSONDecodeError:
                    await self._send_error(connection, "Invalid JSON format")
                except Exception as e:
                    logger.error(f"Error handling message: {e}")
                    await self._send_error(connection, str(e))
                    
        except WebSocketDisconnect:
            logger.info(f"WebSocket disconnected: {connection_id}")
        except Exception as e:
            logger.error(f"WebSocket error: {e}")
        finally:
            await self._cleanup_connection(connection)
    
    async def _handle_message(self, connection: Connection, message: Dict[str, Any]):
        """Handle incoming WebSocket message."""
        msg_type = message.get("type", "message")
        
        if msg_type == "auth":
            await self._handle_auth(connection, message)
        elif msg_type == "message":
            await self._handle_user_message(connection, message)
        elif msg_type == "command":
            await self._handle_command(connection, message)
        else:
            await self._send_error(connection, f"Unknown message type: {msg_type}")
    
    async def _handle_auth(self, connection: Connection, message: Dict[str, Any]):
        """Handle authentication message."""
        token = message.get("token", "")
        user_id = message.get("userId", "")
        
        if self.security_manager.validate_token(token):
            connection.authenticated = True
            connection.user_id = user_id
            
            # Track user connections
            if user_id not in self.user_connections:
                self.user_connections[user_id] = set()
            self.user_connections[user_id].add(connection.connection_id)
            
            await self._send_response(connection, {
                "type": "auth_response",
                "status": "success",
                "connectionId": connection.connection_id,
                "message": "Authentication successful",
            })
            
            logger.info(f"WebSocket authenticated: {connection.connection_id} (user: {user_id})")
        else:
            await self._send_response(connection, {
                "type": "auth_response",
                "status": "error",
                "message": "Invalid token",
            })
    
    async def _handle_user_message(self, connection: Connection, message: Dict[str, Any]):
        """Handle user message."""
        if not connection.authenticated:
            await self._send_error(connection, "Not authenticated")
            return
        
        user_id = connection.user_id or "anonymous"
        channel = message.get("channel", "websocket")
        content = message.get("content", "")
        
        logger.info(f"Processing message from user {user_id}: {content[:50]}...")
        
        # Send acknowledgment
        await self._send_response(connection, {
            "type": "ack",
            "message": "Message received and processing",
            "timestamp": int(time.time() * 1000),
        })
        
        # Process through agent
        try:
            response = await self.agent_runner.process_message(user_id, channel, content)
            
            await self._send_response(connection, {
                "type": "response",
                "userId": user_id,
                "content": response,
                "timestamp": int(time.time() * 1000),
            })
        except Exception as e:
            logger.error(f"Error processing message: {e}")
            await self._send_error(connection, f"Failed to process message: {e}")
    
    async def _handle_command(self, connection: Connection, message: Dict[str, Any]):
        """Handle command message."""
        command = message.get("command", "")
        
        if command == "ping":
            await self._send_response(connection, {
                "type": "pong",
                "timestamp": int(time.time() * 1000),
            })
        elif command == "status":
            await self._send_response(connection, {
                "type": "status",
                "status": "running",
                "connections": len(self.connections),
                "timestamp": int(time.time() * 1000),
            })
        else:
            await self._send_error(connection, f"Unknown command: {command}")
    
    async def _send_response(self, connection: Connection, data: Dict[str, Any]):
        """Send response to connection."""
        try:
            await connection.websocket.send_json(data)
        except Exception as e:
            logger.error(f"Error sending response: {e}")
    
    async def _send_error(self, connection: Connection, message: str):
        """Send error response."""
        await self._send_response(connection, {
            "type": "error",
            "message": message,
            "timestamp": int(time.time() * 1000),
        })
    
    async def _cleanup_connection(self, connection: Connection):
        """Clean up disconnected connection."""
        if connection.connection_id in self.connections:
            del self.connections[connection.connection_id]
        
        if connection.user_id and connection.user_id in self.user_connections:
            self.user_connections[connection.user_id].discard(connection.connection_id)
            if not self.user_connections[connection.user_id]:
                del self.user_connections[connection.user_id]
    
    def _generate_connection_id(self) -> str:
        """Generate unique connection ID."""
        return f"conn-{uuid.uuid4().hex[:8]}"
    
    async def broadcast(self, message: Dict[str, Any]):
        """Broadcast message to all connections."""
        for connection in self.connections.values():
            try:
                await connection.websocket.send_json(message)
            except Exception as e:
                logger.error(f"Error broadcasting to {connection.connection_id}: {e}")
    
    async def send_to_user(self, user_id: str, message: Dict[str, Any]):
        """Send message to all connections of a user."""
        if user_id not in self.user_connections:
            return
        
        for conn_id in self.user_connections[user_id]:
            if conn_id in self.connections:
                try:
                    await self.connections[conn_id].websocket.send_json(message)
                except Exception as e:
                    logger.error(f"Error sending to user {user_id}: {e}")
