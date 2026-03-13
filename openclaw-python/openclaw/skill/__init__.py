"""
OpenClaw Skill Module.

Skills are modular plugins that extend the agent's capabilities.
"""

from openclaw.skill.registry import SkillRegistry
from openclaw.skill.base import Skill
from openclaw.skill.builtin import (
    HelpSkill,
    EchoSkill,
    TimeSkill,
    StatusSkill,
    CalculatorSkill,
    WeatherSkill,
    ReminderSkill,
    NoteSkill,
)

__all__ = [
    "SkillRegistry",
    "Skill",
    "HelpSkill",
    "EchoSkill",
    "TimeSkill",
    "StatusSkill",
    "CalculatorSkill",
    "WeatherSkill",
    "ReminderSkill",
    "NoteSkill",
]
