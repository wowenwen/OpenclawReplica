"""
OpenClaw Plugin Module.

Plugins are extensions that can be loaded at runtime.
"""

from openclaw.plugin.manager import PluginManager
from openclaw.plugin.base import Plugin
from openclaw.plugin.context import PluginContext

__all__ = [
    "PluginManager",
    "Plugin",
    "PluginContext",
]
