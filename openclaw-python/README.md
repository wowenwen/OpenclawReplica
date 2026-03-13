# OpenClaw Python 🦞

A self-hosted AI assistant gateway - Python implementation.

## 概述

OpenClaw Python 是一个运行在自己设备上的个人AI助手。它将AI代理连接到您的消息渠道（微信机器人、WhatsApp、Slack、Discord等）。

### 架构

```
┌─────────────────────────────────────────────────────────────┐
│                     OpenClaw Gateway                         │
│  ┌─────────────────────────────────────────────────────────┐│
│  │              FastAPI + WebSocket Server                  ││
│  │  ┌─────────┐ ┌─────────┐ ┌─────────┐ ┌─────────┐       ││
│  │  │微信机器人│ │WhatsApp │ │ Slack   │ │Discord  │ ...   ││
│  │  └────┬────┘ └────┬────┘ └────┬────┘ └────┬────┘       ││
│  └───────┼───────────┼───────────┼───────────┼─────────────┘│
│          │           │           │           │               │
│  ┌───────┴───────────┴───────────┴───────────┴─────────────┐│
│  │                   Agent Runner                           ││
│  │  ┌─────────────────────────────────────────────────────┐││
│  │  │               Skill Registry                         │││
│  │  │  ┌────────┐ ┌────────┐ ┌────────┐ ┌────────┐       │││
│  │  │  │ Weather│ │ GitHub │ │Calendar│ │ Custom │ ...   │││
│  │  │  └────────┘ └────────┘ └────────┘ └────────┘       │││
│  │  └─────────────────────────────────────────────────────┘││
│  └─────────────────────────────────────────────────────────┘│
│                          │                                   │
│  ┌───────────────────────┴─────────────────────────────────┐│
│  │               AI Provider Manager                        ││
│  │  ┌────────┐ ┌──────────┐ ┌────────┐ ┌────────┐         ││
│  │  │ 智谱AI │ │ 通义千问 │ │ 文心   │ │ DeepSeek│ ...    ││
│  │  └────────┘ └──────────┘ └────────┘ └────────┘         ││
│  └─────────────────────────────────────────────────────────┘│
└─────────────────────────────────────────────────────────────┘
```

## 特性

- **FastAPI 网关**: 现代异步HTTP/WebSocket服务器
- **多渠道支持**: 连接微信机器人、WhatsApp、Slack、Discord等
- **技能系统**: 模块化插件扩展功能
- **国内大模型**: 支持智谱AI、通义千问、文心一言、讯飞星火、Moonshot、DeepSeek
- **插件架构**: 运行时加载自定义插件
- **安全**: JWT认证、Token验证
- **异步**: 完全异步高性能

## 支持的国内大模型

| 提供商 | 模型 | 免费额度 | 推荐度 |
|--------|------|----------|--------|
| **智谱AI (GLM)** | glm-4-flash | ✅ 新用户免费 | ⭐⭐⭐⭐⭐ |
| **通义千问** | qwen-turbo | ✅ 免费额度 | ⭐⭐⭐⭐⭐ |
| **文心一言** | ernie-bot-turbo | ✅ 免费额度 | ⭐⭐⭐⭐ |
| **讯飞星火** | spark-v3.5 | ✅ 免费额度 | ⭐⭐⭐⭐ |
| **Moonshot (Kimi)** | moonshot-v1-8k | ✅ 免费额度 | ⭐⭐⭐⭐ |
| **DeepSeek** | deepseek-chat | ✅ 免费额度 | ⭐⭐⭐⭐ |

## 环境要求

- Python 3.10 或更高版本
- pip 或 poetry

## 安装

```bash
# 使用 pip
pip install openclaw

# 或从源码安装
git clone https://github.com/openclaw/openclaw-python
cd openclaw-python
pip install -e ".[dev]"
```

## 运行

```bash
# 使用默认设置运行
openclaw run

# 带参数运行
openclaw run --host 0.0.0.0 --port 8080 --debug

# 显示帮助
openclaw --help
```

### 命令行选项

```
Usage: openclaw run [OPTIONS]

  运行 OpenClaw 网关服务器。

Options:
  -h, --host TEXT       绑定主机 [默认: 0.0.0.0]
  -p, --port INTEGER    监听端口 [默认: 8080]
  -c, --config TEXT     配置文件路径
  -t, --token TEXT      网关认证令牌
  -d, --debug           启用调试模式
  --help                显示帮助信息
```

## 配置国内大模型

### 环境变量配置

```bash
# 智谱AI (GLM) - 推荐
export ZHIPU_API_KEY="your_zhipu_api_key"

# 通义千问
export QWEN_API_KEY="your_qwen_api_key"

# 文心一言
export WENXIN_API_KEY="your_wenxin_api_key"
export WENXIN_SECRET_KEY="your_wenxin_secret_key"

# 讯飞星火
export SPARK_APP_ID="your_app_id"
export SPARK_API_KEY="your_api_key"
export SPARK_API_SECRET="your_api_secret"

# Moonshot (Kimi)
export MOONSHOT_API_KEY="your_moonshot_api_key"

# DeepSeek
export DEEPSEEK_API_KEY="your_deepseek_api_key"
```

### 配置文件

创建 `config.yaml`:

```yaml
host: "0.0.0.0"
port: 8080
debug: false
default_provider: "zhipu"  # 默认使用智谱AI

providers:
  zhipu:
    name: "zhipu"
    model: "glm-4-flash"
    api_key: "${ZHIPU_API_KEY}"
  
  qwen:
    name: "qwen"
    model: "qwen-turbo"
    api_key: "${QWEN_API_KEY}"
  
  deepseek:
    name: "deepseek"
    model: "deepseek-chat"
    api_key: "${DEEPSEEK_API_KEY}"

channels:
  wechatbot:
    enabled: true
    properties:
      endpoint: "http://localhost:3000"
      token: "your-token"
```

### 获取API Key

| 提供商 | 获取地址 |
|--------|----------|
| 智谱AI | https://open.bigmodel.cn/ |
| 通义千问 | https://dashscope.console.aliyun.com/ |
| 文心一言 | https://console.bce.baidu.com/qianfan/ |
| 讯飞星火 | https://console.xfyun.cn/ |
| Moonshot | https://platform.moonshot.cn/ |
| DeepSeek | https://platform.deepseek.com/ |

## API 端点

| 端点 | 方法 | 描述 |
|------|------|------|
| `/` | GET | Web界面 |
| `/health` | GET | 健康检查 |
| `/api/status` | GET | 服务器状态 |
| `/api/channels` | GET | 渠道列表 |
| `/api/skills` | GET | 技能列表 |
| `/api/message` | POST | 发送消息 |
| `/ws` | WS | WebSocket端点 |
| `/wechatbot/message` | POST | 微信机器人消息回调 |
| `/wechatbot/event` | POST | 微信机器人事件回调 |

## 微信机器人接入

### 支持的后端

| 后端 | 说明 | 推荐度 |
|------|------|--------|
| **Wechaty** | 跨平台微信机器人框架 | ⭐⭐⭐⭐⭐ |
| **ComWechat** | Windows PC微信Hook | ⭐⭐⭐⭐ |
| **自定义** | 任何支持HTTP推送的后端 | ⭐⭐⭐ |

### 配置步骤

#### 使用 Wechaty（推荐）

1. **部署 Wechaty 服务**

```bash
docker run -d \
  --name wechaty \
  -p 3000:3000 \
  -e WECHATY_PUPPET=wechaty-puppet-wechat \
  -e WECHATY_TOKEN=your-token \
  wechaty/wechaty
```

2. **配置 OpenClaw**

```bash
export WECHATBOT_ENDPOINT=http://localhost:3000
export WECHATBOT_TOKEN=your-token
```

3. **配置 Webhook 回调**

在 Wechaty 中配置消息推送到 OpenClaw：

```javascript
bot.on('message', async (message) => {
  await fetch('http://localhost:8080/wechatbot/message', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({
      id: message.id,
      type: message.type(),
      fromId: message.talker().id,
      fromName: message.talker().name(),
      roomId: message.room()?.id,
      roomTopic: message.room()?.topic,
      content: message.text(),
      timestamp: Date.now()
    })
  });
});
```

### 消息格式

```json
{
  "id": "message-id",
  "type": "text",
  "fromId": "wxid_xxx",
  "fromName": "发送者昵称",
  "roomId": "xxx@chatroom",
  "roomTopic": "群名称",
  "content": "消息内容",
  "timestamp": 1234567890,
  "isMentioned": false,
  "mentionList": []
}
```

## 内置技能

| 技能 | 命令 | 描述 |
|------|------|------|
| 帮助 | `/help` | 显示所有可用技能 |
| 回显 | `/echo <消息>` | 回显消息 |
| 时间 | `/time` | 显示当前时间 |
| 状态 | `/status` | 显示系统状态 |
| 计算 | `/calc <表达式>` | 执行计算 |
| 天气 | `/weather <城市>` | 获取天气信息 |
| 提醒 | `/remind <时间> <消息>` | 设置提醒 |
| 笔记 | `/note <内容>` | 记笔记 |

## 创建自定义技能

```python
from openclaw.skill import Skill
from typing import Any

class MySkill(Skill):
    @property
    def name(self) -> str:
        return "myskill"
    
    @property
    def description(self) -> str:
        return "我的自定义技能"
    
    @property
    def category(self) -> str:
        return "custom"
    
    def should_trigger(self, content: str) -> bool:
        return content.lower().startswith("/myskill")
    
    async def execute(self, params: Any) -> str:
        # 你的技能逻辑
        return "技能执行成功！"
```

## 创建插件

```python
from openclaw.plugin import Plugin, PluginContext

class MyPlugin(Plugin):
    @property
    def name(self) -> str:
        return "my-plugin"
    
    @property
    def version(self) -> str:
        return "1.0.0"
    
    async def initialize(self, context: PluginContext) -> None:
        # 注册技能、渠道等
        context.skill_registry.register_skill(MySkill())
    
    async def start(self) -> None:
        pass
    
    async def stop(self) -> None:
        pass
```

## 开发

```bash
# 安装开发依赖
pip install -e ".[dev]"

# 运行测试
pytest

# 格式化代码
black openclaw
isort openclaw

# 类型检查
mypy openclaw
```

## 许可证

MIT License

## 致谢

- 原版 OpenClaw: https://github.com/openclaw/openclaw
- Wechaty: https://github.com/wechaty/wechaty
- 智谱AI: https://open.bigmodel.cn/
- 通义千问: https://tongyi.aliyun.com/
- DeepSeek: https://www.deepseek.com/
