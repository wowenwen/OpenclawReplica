"""
OpenClaw Security Manager.

Handles authentication, authorization, and security.
"""

import hashlib
import time
from typing import Optional, Set, Dict
import jwt

from openclaw.config import OpenClawConfig

import logging

logger = logging.getLogger(__name__)


class SecurityManager:
    """
    Security Manager.
    
    Handles JWT-based authentication and basic authorization.
    """
    
    def __init__(self, config: OpenClawConfig):
        self.config = config
        
        # Get or generate secret key
        secret = config.gateway_token
        if not secret:
            secret = "openclaw-default-secret-key-change-in-production"
        
        self._secret_key = secret.encode()
        self._invalidated_tokens: Set[str] = set()
        self._user_permissions: Dict[str, Set[str]] = {}
        
        logger.info("Security manager initialized")
    
    def validate_token(self, token: str) -> bool:
        """Validate an authentication token."""
        if not token:
            return False
        
        # Check if token was invalidated
        if token in self._invalidated_tokens:
            return False
        
        # If no authentication required, accept any token
        if not self.config.authentication_required:
            return True
        
        # Check if it's the gateway token
        if token == self.config.gateway_token:
            return True
        
        try:
            jwt.decode(token, self._secret_key, algorithms=["HS256"])
            return True
        except jwt.InvalidTokenError:
            return False
    
    def generate_token(
        self,
        user_id: str,
        expiration_ms: Optional[int] = None
    ) -> str:
        """Generate a new authentication token."""
        if expiration_ms is None:
            expiration_ms = self.config.session_timeout
        
        now = int(time.time() * 1000)
        
        payload = {
            "sub": user_id,
            "iat": now,
            "exp": now + expiration_ms,
            "type": "access",
        }
        
        token = jwt.encode(payload, self._secret_key, algorithm="HS256")
        logger.debug(f"Generated token for user: {user_id}")
        return token
    
    def get_user_id_from_token(self, token: str) -> Optional[str]:
        """Extract user ID from a token."""
        try:
            payload = jwt.decode(token, self._secret_key, algorithms=["HS256"])
            return payload.get("sub")
        except jwt.InvalidTokenError:
            return None
    
    def invalidate_token(self, token: str):
        """Invalidate a token."""
        self._invalidated_tokens.add(token)
        logger.debug("Token invalidated")
        
        # Clean up old invalidated tokens periodically
        if len(self._invalidated_tokens) > 10000:
            logger.info("Cleaning up invalidated tokens cache")
            self._invalidated_tokens.clear()
    
    def has_permission(self, user_id: str, permission: str) -> bool:
        """Check if a user has permission for an action."""
        permissions = self._user_permissions.get(user_id)
        if permissions is None:
            # Default: all authenticated users have basic permissions
            return True
        return permission in permissions or "*" in permissions
    
    def grant_permission(self, user_id: str, permission: str):
        """Grant a permission to a user."""
        if user_id not in self._user_permissions:
            self._user_permissions[user_id] = set()
        self._user_permissions[user_id].add(permission)
        logger.debug(f"Granted permission {permission} to user {user_id}")
    
    def revoke_permission(self, user_id: str, permission: str):
        """Revoke a permission from a user."""
        permissions = self._user_permissions.get(user_id)
        if permissions:
            permissions.discard(permission)
    
    @staticmethod
    def hash_password(password: str) -> str:
        """Hash a password."""
        return hashlib.sha256(password.encode()).hexdigest()
    
    @staticmethod
    def verify_password(password: str, hash_value: str) -> bool:
        """Verify a password against a hash."""
        computed = SecurityManager.hash_password(password)
        return computed == hash_value
