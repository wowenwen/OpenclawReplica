"""
Tests for OpenClaw.
"""

import pytest


def test_import():
    """Test that we can import the main module."""
    import openclaw
    assert openclaw.__version__ == "1.0.0"


def test_config():
    """Test configuration loading."""
    from openclaw.config import OpenClawConfig
    
    config = OpenClawConfig()
    assert config.host == "0.0.0.0"
    assert config.port == 8080
    assert config.default_provider == "mock"


def test_config_providers():
    """Test that default providers are configured."""
    from openclaw.config import OpenClawConfig
    
    config = OpenClawConfig()
    
    # Check that all Chinese LLM providers are configured
    assert "zhipu" in config.providers
    assert "qwen" in config.providers
    assert "wenxin" in config.providers
    assert "spark" in config.providers
    assert "moonshot" in config.providers
    assert "deepseek" in config.providers


def test_skill_registry():
    """Test skill registry."""
    from openclaw.skill import SkillRegistry
    import asyncio
    
    registry = SkillRegistry()
    asyncio.run(registry.load_default_skills())
    
    assert registry.skill_count > 0
    assert registry.get_skill("help") is not None


def test_provider_manager():
    """Test provider manager."""
    from openclaw.provider import AIProviderManager
    from openclaw.config import OpenClawConfig
    
    config = OpenClawConfig()
    manager = AIProviderManager(config)
    
    # Check that mock provider is available
    assert manager.get_provider("mock") is not None
    
    # Check provider info
    info = manager.get_provider_info()
    assert len(info) > 0


def test_security_manager():
    """Test security manager."""
    from openclaw.security import SecurityManager
    from openclaw.config import OpenClawConfig
    
    config = OpenClawConfig()
    security = SecurityManager(config)
    
    # Test token generation and validation
    token = security.generate_token("user123")
    assert security.validate_token(token)
    assert security.get_user_id_from_token(token) == "user123"


@pytest.mark.asyncio
async def test_mock_provider():
    """Test mock provider."""
    from openclaw.provider import MockProvider
    
    provider = MockProvider()
    
    response = await provider.generate("你好！")
    assert "OpenClaw" in response or "你好" in response


@pytest.mark.asyncio
async def test_zhipu_provider():
    """Test Zhipu provider initialization."""
    from openclaw.provider.zhipu import ZhipuProvider
    from openclaw.config import ProviderConfig
    
    config = ProviderConfig(
        name="zhipu",
        model="glm-4-flash",
        api_key=None,  # No API key
    )
    
    provider = ZhipuProvider(config)
    
    # Should not be available without API key
    assert not provider.available
    
    # Should return error message
    response = await provider.generate("测试")
    assert "API Key" in response


@pytest.mark.asyncio
async def test_qwen_provider():
    """Test Qwen provider initialization."""
    from openclaw.provider.qwen import QwenProvider
    from openclaw.config import ProviderConfig
    
    config = ProviderConfig(
        name="qwen",
        model="qwen-turbo",
        api_key=None,
    )
    
    provider = QwenProvider(config)
    assert not provider.available


@pytest.mark.asyncio
async def test_deepseek_provider():
    """Test DeepSeek provider initialization."""
    from openclaw.provider.deepseek import DeepSeekProvider
    from openclaw.config import ProviderConfig
    
    config = ProviderConfig(
        name="deepseek",
        model="deepseek-chat",
        api_key=None,
    )
    
    provider = DeepSeekProvider(config)
    assert not provider.available


@pytest.mark.asyncio
async def test_agent_runner():
    """Test agent runner."""
    from openclaw.agent import AgentRunner
    from openclaw.skill import SkillRegistry
    from openclaw.provider import AIProviderManager
    from openclaw.config import OpenClawConfig
    
    config = OpenClawConfig()
    skill_registry = SkillRegistry()
    await skill_registry.load_default_skills()
    
    provider_manager = AIProviderManager(config)
    
    agent = AgentRunner(config, skill_registry, provider_manager)
    await agent.start()
    
    response = await agent.process_message("user1", "test", "你好！")
    assert len(response) > 0
    
    await agent.stop()


def test_wechat_bot_adapter():
    """Test WeChat Bot adapter."""
    from openclaw.channel.wechatbot import WeChatBotAdapter, WeChatBotMessage
    from openclaw.config import OpenClawConfig
    
    config = OpenClawConfig()
    adapter = WeChatBotAdapter(config)
    
    assert adapter.channel_type == "wechatbot"
    assert adapter.display_name == "微信机器人"
    
    # Test message parsing
    message_data = {
        "id": "msg-001",
        "type": "text",
        "fromId": "wxid_test",
        "fromName": "测试用户",
        "content": "你好",
    }
    
    message = adapter.parse_message(message_data)
    assert message is not None
    assert message.id == "msg-001"
    assert message.from_id == "wxid_test"
    assert message.content == "你好"
