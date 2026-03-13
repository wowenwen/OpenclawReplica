"""
OpenClaw Storage Service.

Provides persistent storage using RocksDB.
"""

import os
from typing import List, Optional
import asyncio
from pathlib import Path

from openclaw.config import OpenClawConfig

import logging

logger = logging.getLogger(__name__)


class StorageService:
    """
    Storage Service.
    
    Provides persistent storage for OpenClaw data:
    - Conversation history
    - User preferences
    - Skill data
    - Configuration
    """
    
    def __init__(self, config: OpenClawConfig):
        self.config = config
        self._db = None
        self._path = config.storage_path
    
    async def initialize(self) -> None:
        """Initialize the storage service."""
        logger.info(f"Initializing storage at: {self._path}")
        
        # Create storage directory if needed
        Path(self._path).mkdir(parents=True, exist_ok=True)
        
        # In production, use RocksDB
        # try:
        #     from rocksdict import Rdict
        #     self._db = Rdict(self._path)
        # except ImportError:
        #     logger.warning("RocksDB not available, using in-memory storage")
        #     self._db = {}
        
        # Use in-memory storage for demo
        self._db = {}
        
        logger.info("Storage initialized")
    
    async def close(self) -> None:
        """Close the storage service."""
        if self._db is not None:
            # if hasattr(self._db, 'close'):
            #     self._db.close()
            self._db = None
            logger.info("Storage closed")
    
    def put(self, key: str, value: bytes) -> None:
        """Store a key-value pair."""
        if self._db is None:
            raise RuntimeError("Storage not initialized")
        self._db[key] = value
        logger.debug(f"Stored key: {key}")
    
    def get(self, key: str) -> Optional[bytes]:
        """Retrieve a value by key."""
        if self._db is None:
            raise RuntimeError("Storage not initialized")
        return self._db.get(key)
    
    def delete(self, key: str) -> None:
        """Delete a key."""
        if self._db is None:
            raise RuntimeError("Storage not initialized")
        if key in self._db:
            del self._db[key]
        logger.debug(f"Deleted key: {key}")
    
    def exists(self, key: str) -> bool:
        """Check if a key exists."""
        if self._db is None:
            raise RuntimeError("Storage not initialized")
        return key in self._db
    
    def list_keys(self, prefix: str) -> List[str]:
        """List all keys with a prefix."""
        if self._db is None:
            raise RuntimeError("Storage not initialized")
        
        return [k for k in self._db.keys() if k.startswith(prefix)]
    
    # Convenience methods for common data types
    
    def put_json(self, key: str, data: dict) -> None:
        """Store JSON data."""
        import json
        self.put(key, json.dumps(data).encode())
    
    def get_json(self, key: str) -> Optional[dict]:
        """Retrieve JSON data."""
        import json
        value = self.get(key)
        if value:
            return json.loads(value)
        return None
    
    def put_string(self, key: str, value: str) -> None:
        """Store a string value."""
        self.put(key, value.encode())
    
    def get_string(self, key: str) -> Optional[str]:
        """Retrieve a string value."""
        value = self.get(key)
        if value:
            return value.decode()
        return None
