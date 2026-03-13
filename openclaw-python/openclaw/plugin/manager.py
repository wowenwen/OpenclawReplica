"""
OpenClaw Plugin Manager.

Manages plugins that extend OpenClaw functionality.
"""

import asyncio
from typing import Dict, List, Optional
from pathlib import Path
import importlib.util

from openclaw.plugin.base import Plugin
from openclaw.plugin.context import PluginContext

import logging

logger = logging.getLogger(__name__)


class PluginManager:
    """
    Plugin Manager.
    
    Manages plugins that extend OpenClaw functionality.
    Plugins can add:
    - New channel adapters
    - New skills
    - New AI providers
    - Custom HTTP endpoints
    - Background tasks
    """
    
    def __init__(self, context: PluginContext):
        self.context = context
        self._plugins: Dict[str, Plugin] = {}
        self._states: Dict[str, bool] = {}
    
    def load_plugins(self):
        """Load plugins from the configured directory."""
        skills_path = self.context.config.skills_path
        plugins_dir = Path(skills_path)
        
        if not plugins_dir.exists():
            logger.info(f"Plugins directory does not exist: {skills_path}")
            return
        
        logger.info(f"Loading plugins from: {skills_path}")
        
        # Look for Python files
        for py_file in plugins_dir.glob("**/*.py"):
            if py_file.name.startswith("_"):
                continue
            
            try:
                self._load_plugin_from_file(str(py_file))
            except Exception as e:
                logger.error(f"Failed to load plugin from {py_file}: {e}")
    
    def _load_plugin_from_file(self, path: str):
        """Load a plugin from a Python file."""
        # In production, use importlib to load the module
        # and discover Plugin subclasses
        logger.debug(f"Scanning for plugins in: {path}")
    
    def register_plugin(self, plugin: Plugin):
        """Register a plugin."""
        name = plugin.name
        
        if name in self._plugins:
            logger.warning(f"Plugin already registered: {name}")
            return
        
        self._plugins[name] = plugin
        self._states[name] = False
        
        logger.info(f"Registered plugin: {name} v{plugin.version} by {plugin.author}")
        
        # Auto-enable the plugin
        try:
            asyncio.create_task(self.enable_plugin(name))
        except Exception as e:
            logger.error(f"Failed to enable plugin {name}: {e}")
    
    def unregister_plugin(self, name: str):
        """Unregister a plugin."""
        if name in self._plugins:
            plugin = self._plugins[name]
            if self._states.get(name, False):
                asyncio.create_task(plugin.stop())
            
            del self._plugins[name]
            del self._states[name]
            
            logger.info(f"Unregistered plugin: {name}")
    
    def get_plugin(self, name: str) -> Optional[Plugin]:
        """Get a plugin by name."""
        return self._plugins.get(name)
    
    def get_all_plugins(self) -> List[Plugin]:
        """Get all registered plugins."""
        return list(self._plugins.values())
    
    async def enable_plugin(self, name: str):
        """Enable a plugin."""
        plugin = self._plugins.get(name)
        if plugin is None:
            logger.warning(f"Plugin not found: {name}")
            return
        
        if self._states.get(name, False):
            logger.debug(f"Plugin already enabled: {name}")
            return
        
        try:
            await plugin.initialize(self.context)
            await plugin.start()
            self._states[name] = True
            
            logger.info(f"Enabled plugin: {name} v{plugin.version}")
            
        except Exception as e:
            logger.error(f"Failed to enable plugin {name}: {e}")
            raise
    
    async def disable_plugin(self, name: str):
        """Disable a plugin."""
        plugin = self._plugins.get(name)
        if plugin is None:
            logger.warning(f"Plugin not found: {name}")
            return
        
        if not self._states.get(name, False):
            logger.debug(f"Plugin already disabled: {name}")
            return
        
        try:
            await plugin.stop()
            self._states[name] = False
            logger.info(f"Disabled plugin: {name}")
            
        except Exception as e:
            logger.error(f"Failed to disable plugin {name}: {e}")
