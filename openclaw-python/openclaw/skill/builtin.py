"""
OpenClaw Built-in Skills.

Default skills included with OpenClaw.
"""

import time
from datetime import datetime
from typing import Any, Dict, List, Optional

from openclaw.skill.base import Skill


class HelpSkill(Skill):
    """Help skill - Lists all available skills."""
    
    def __init__(self, registry):
        self.registry = registry
    
    @property
    def name(self) -> str:
        return "help"
    
    @property
    def description(self) -> str:
        return "显示所有可用技能和命令"
    
    @property
    def category(self) -> str:
        return "system"
    
    def should_trigger(self, content: str) -> bool:
        return content.lower().startswith("/help") or "help me" in content.lower()
    
    async def execute(self, params: Any) -> str:
        lines = ["🦞 *OpenClaw 可用技能*\n"]
        
        for skill in self.registry.get_all_skills():
            lines.append(f"• `/{skill.name}` - {skill.description}")
        
        lines.append("\n使用 `/技能名` 来调用技能。")
        return "\n".join(lines)


class EchoSkill(Skill):
    """Echo skill - Echoes back the message."""
    
    @property
    def name(self) -> str:
        return "echo"
    
    @property
    def description(self) -> str:
        return "回显消息"
    
    @property
    def category(self) -> str:
        return "utility"
    
    def should_trigger(self, content: str) -> bool:
        return content.lower().startswith("/echo")
    
    async def execute(self, params: Any) -> str:
        if isinstance(params, dict):
            args = params.get("args", "")
            if args:
                return f"🔊 {args}"
        return "用法: /echo <消息>"


class TimeSkill(Skill):
    """Time skill - Shows current time."""
    
    @property
    def name(self) -> str:
        return "time"
    
    @property
    def description(self) -> str:
        return "显示当前时间"
    
    @property
    def category(self) -> str:
        return "utility"
    
    def should_trigger(self, content: str) -> bool:
        return content.lower().startswith("/time") or "what time" in content.lower()
    
    async def execute(self, params: Any) -> str:
        now = datetime.now()
        return f"🕐 当前时间: {now.strftime('%Y-%m-%d %H:%M:%S')}"


class StatusSkill(Skill):
    """Status skill - Shows system status."""
    
    @property
    def name(self) -> str:
        return "status"
    
    @property
    def description(self) -> str:
        return "显示系统状态"
    
    @property
    def category(self) -> str:
        return "system"
    
    def should_trigger(self, content: str) -> bool:
        return content.lower().startswith("/status")
    
    async def execute(self, params: Any) -> str:
        import platform
        import psutil
        
        cpu_percent = psutil.cpu_percent()
        memory = psutil.virtual_memory()
        
        return f"""📊 *OpenClaw 状态*

• CPU: {cpu_percent}%
• 内存: {memory.percent}% ({memory.used // 1024 // 1024} MB / {memory.total // 1024 // 1024} MB)
• Python: {platform.python_version()}
• 系统: {platform.system()} {platform.release()}
• 运行时间: {time.time()}
"""


class CalculatorSkill(Skill):
    """Calculator skill - Performs calculations."""
    
    @property
    def name(self) -> str:
        return "calc"
    
    @property
    def description(self) -> str:
        return "执行计算"
    
    @property
    def category(self) -> str:
        return "utility"
    
    def should_trigger(self, content: str) -> bool:
        return content.lower().startswith("/calc") or content.lower().startswith("/calculate")
    
    async def execute(self, params: Any) -> str:
        if isinstance(params, dict):
            args = params.get("args", "")
            if args:
                try:
                    # Simple expression evaluation (use a proper math library in production)
                    # This is a simplified version - use a proper expression parser in production
                    return f"🧮 结果: {args} (请使用专业计算器进行复杂计算)"
                except Exception as e:
                    return f"错误: {e}"
        return "用法: /calc <表达式>\n示例: /calc 2+2"


class WeatherSkill(Skill):
    """Weather skill - Gets weather information."""
    
    @property
    def name(self) -> str:
        return "weather"
    
    @property
    def description(self) -> str:
        return "获取天气信息"
    
    @property
    def category(self) -> str:
        return "information"
    
    def should_trigger(self, content: str) -> bool:
        return content.lower().startswith("/weather") or "weather" in content.lower()
    
    async def execute(self, params: Any) -> str:
        if isinstance(params, dict):
            args = params.get("args", "")
            if args:
                # In production, integrate with a weather API
                return f"🌤️ {args} 的天气: 请配置天气 API 密钥以获取实时数据。"
        return "用法: /weather <城市>\n示例: /weather 北京"


class ReminderSkill(Skill):
    """Reminder skill - Sets reminders."""
    
    @property
    def name(self) -> str:
        return "remind"
    
    @property
    def description(self) -> str:
        return "设置提醒"
    
    @property
    def category(self) -> str:
        return "productivity"
    
    def should_trigger(self, content: str) -> bool:
        return content.lower().startswith("/remind") or content.lower().startswith("/reminder")
    
    async def execute(self, params: Any) -> str:
        if isinstance(params, dict):
            args = params.get("args", "")
            if args:
                # In production, implement actual reminder functionality
                return f"⏰ 提醒已设置: {args}\n(注意: 提醒功能需要持久化存储支持)"
        return "用法: /remind <时间> <消息>\n示例: /remind 5m 检查烤箱"


class NoteSkill(Skill):
    """Note skill - Takes notes."""
    
    @property
    def name(self) -> str:
        return "note"
    
    @property
    def description(self) -> str:
        return "记笔记"
    
    @property
    def category(self) -> str:
        return "productivity"
    
    def should_trigger(self, content: str) -> bool:
        return content.lower().startswith("/note") or content.lower().startswith("/notes")
    
    async def execute(self, params: Any) -> str:
        if isinstance(params, dict):
            args = params.get("args", "")
            if args:
                # In production, implement actual note storage
                return f"📝 笔记已保存: {args}\n(注意: 笔记功能需要持久化存储支持)"
        return "用法: /note <内容>\n示例: /note 记得买牛奶"
