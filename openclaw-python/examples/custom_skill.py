"""
OpenClaw Example: Custom Skill

This example shows how to create a custom skill.
"""

import asyncio
from openclaw.skill import Skill
from typing import Any


class JokeSkill(Skill):
    """A skill that tells jokes."""
    
    jokes = [
        "为什么程序员总是分不清万圣节和圣诞节？因为 Oct 31 = Dec 25",
        "为什么Java开发者戴眼镜？因为他们看不见C#（C Sharp）",
        "程序员最讨厌什么？1. 写文档 2. 别人不写文档 3. 列表从1开始",
    ]
    
    @property
    def name(self) -> str:
        return "joke"
    
    @property
    def description(self) -> str:
        return "讲一个程序员笑话"
    
    @property
    def category(self) -> str:
        return "entertainment"
    
    def should_trigger(self, content: str) -> bool:
        return content.lower().startswith("/joke") or "讲个笑话" in content
    
    async def execute(self, params: Any) -> str:
        import random
        joke = random.choice(self.jokes)
        return f"😄 {joke}"


# Usage example
async def main():
    from openclaw.skill import SkillRegistry
    
    registry = SkillRegistry()
    await registry.load_default_skills()
    registry.register_skill(JokeSkill())
    
    # Test the skill
    skill = registry.get_skill("joke")
    result = await skill.execute({})
    print(result)


if __name__ == "__main__":
    asyncio.run(main())
