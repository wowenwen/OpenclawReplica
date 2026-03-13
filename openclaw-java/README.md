# OpenClaw Java 🦞

A self-hosted AI assistant gateway - Java implementation.

## Overview

OpenClaw Java is a personal AI assistant that runs on your own devices. It connects AI agents to your messaging channels (微信机器人、WhatsApp、Slack、Discord, and more).

### Architecture

OpenClaw follows a hub-and-spoke architecture:

```
┌─────────────────────────────────────────────────────────────┐
│                     OpenClaw Gateway                         │
│  ┌─────────────────────────────────────────────────────────┐│
│  │                   WebSocket Server                       ││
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
│  │  │ OpenAI │ │Anthropic │ │ Local  │ │ Custom │ ...     ││
│  │  └────────┘ └──────────┘ └────────┘ └────────┘         ││
│  └─────────────────────────────────────────────────────────┘│
└─────────────────────────────────────────────────────────────┘
```

## Features

- **WebSocket Gateway**: Real-time bidirectional communication
- **Multi-Channel Support**: Connect to 微信机器人、WhatsApp、Slack、Discord, etc.
- **Skills System**: Modular plugins to extend capabilities
- **Multiple AI Providers**: OpenAI, Anthropic, local models
- **Plugin Architecture**: Load custom plugins at runtime
- **Secure**: JWT-based authentication, token validation
- **Persistent Storage**: RocksDB for high-performance storage

## Requirements

- Java 17 or higher
- Maven 3.8+

## Building

```bash
mvn clean package
```

## Running

```bash
java -jar target/openclaw-java-1.0.0-SNAPSHOT.jar
```

### Command Line Options

```
Usage: openclaw [-c=<configPath>] [-p=<port>] [--host=<host>] [--token=<token>] [--debug]
  -c, --config=<configPath>   Configuration file path (default: application.conf)
  -p, --port=<port>           Gateway server port (default: 8080)
  --host=<host>               Gateway server host (default: 0.0.0.0)
  --token=<token>             Gateway authentication token
  --debug                     Enable debug mode
```

## API Endpoints

| Endpoint | Method | Description |
|----------|--------|-------------|
| `/health` | GET | Health check |
| `/api/status` | GET | Server status |
| `/api/channels` | GET | List connected channels |
| `/api/skills` | GET | List available skills |
| `/api/message` | POST | Send a message |
| `/wechatbot/message` | POST | WeChat Bot message callback |
| `/wechatbot/event` | POST | WeChat Bot event callback |
| `/wechatbot/status` | GET | WeChat Bot status |
| `/ws` | WS | WebSocket endpoint |

## 微信机器人接入

### 支持的后端

OpenClaw Java 支持多种微信机器人后端：

| 后端 | 说明 | 推荐度 |
|------|------|--------|
| **Wechaty** | 跨平台微信机器人框架，支持多协议 | ⭐⭐⭐⭐⭐ |
| **ComWechat** | Windows PC微信Hook方案 | ⭐⭐⭐⭐ |
| **ntchat** | Python微信机器人库 | ⭐⭐⭐ |
| **自定义** | 任何支持HTTP推送的后端 | ⭐⭐⭐ |

### 配置步骤

#### 方式一：使用 Wechaty（推荐）

1. **部署 Wechaty 服务**

```bash
# 使用 Docker 部署 Wechaty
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

或在配置文件中：

```hocon
channels {
  wechatbot {
    enabled = true
    endpoint = "http://localhost:3000"
    token = "your-token"
    botType = "wechaty"
  }
}
```

3. **配置 Webhook 回调**

在 Wechaty 中配置消息推送到 OpenClaw：

```javascript
// Wechaty 配置
bot.on('message', async (message) => {
  // 推送到 OpenClaw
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

#### 方式二：使用 ComWechat（Windows）

1. **安装 ComWechat**

下载并安装 [ComWechat](https://github.com/ljc545w/ComWechat)

2. **配置 HTTP 推送**

在 ComWechat 配置中设置消息推送地址：

```
http://your-server:8080/wechatbot/message
```

### 消息格式

OpenClaw 接收的微信消息格式：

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
  "mentionList": ["wxid_mentioned"]
}
```

### 支持的消息类型

| 类型 | 说明 |
|------|------|
| `text` | 文本消息 |
| `image` | 图片消息 |
| `video` | 视频消息 |
| `file` | 文件消息 |
| `emoji` | 表情消息 |
| `link` | 链接消息 |

### 事件类型

| 事件 | 说明 |
|------|------|
| `login` | 机器人登录成功 |
| `logout` | 机器人登出 |
| `scan` | 扫码登录 |
| `friend` | 好友事件 |
| `room_join` | 入群事件 |
| `room_leave` | 退群事件 |

### 发送消息

通过适配器发送消息：

```java
// 发送私聊消息
wechatBotAdapter.sendMessage("wxid_xxx", "你好！");

// 发送群消息并@人
wechatBotAdapter.sendGroupMessage("room@chatroom", "大家好！", List.of("wxid_xxx"));

// 发送图片
wechatBotAdapter.sendImage("wxid_xxx", "https://example.com/image.jpg");
```

## WebSocket Protocol

Connect to `ws://localhost:8080/ws` and send JSON messages:

### Authentication
```json
{
  "type": "auth",
  "token": "your-token",
  "userId": "user-123"
}
```

### Send Message
```json
{
  "type": "message",
  "channel": "websocket",
  "content": "Hello, OpenClaw!"
}
```

## Built-in Skills

| Skill | Command | Description |
|-------|---------|-------------|
| Help | `/help` | Show available skills |
| Echo | `/echo <message>` | Echo back your message |
| Time | `/time` | Show current time |
| Status | `/status` | Show system status |
| Calculator | `/calc <expression>` | Perform calculations |
| Weather | `/weather <location>` | Get weather info |
| Reminder | `/remind <time> <message>` | Set a reminder |
| Note | `/note <content>` | Take a note |

## Configuration

Edit `application.conf` to customize:

```hocon
# Server settings
host = "0.0.0.0"
port = 8080

# AI Provider
defaultProvider = "openai"

providers {
  openai {
    endpoint = "https://api.openai.com/v1"
    model = "gpt-4"
    apiKey = "${OPENAI_API_KEY}"
  }
}

# WeChat Bot configuration
channels {
  wechatbot {
    enabled = true
    endpoint = "${WECHATBOT_ENDPOINT}"
    token = "${WECHATBOT_TOKEN}"
    botType = "wechaty"
  }
}
```

## Environment Variables

| Variable | Description |
|----------|-------------|
| `OPENAI_API_KEY` | OpenAI API key |
| `ANTHROPIC_API_KEY` | Anthropic API key |
| `WECHATBOT_ENDPOINT` | WeChat Bot backend endpoint |
| `WECHATBOT_TOKEN` | WeChat Bot API token |
| `OPENCLAW_DEBUG` | Enable debug logging |

## Creating Custom Skills

```java
public class MySkill implements Skill {
    @Override
    public String getName() { return "myskill"; }
    
    @Override
    public String getDescription() { return "My custom skill"; }
    
    @Override
    public String getVersion() { return "1.0.0"; }
    
    @Override
    public String getCategory() { return "custom"; }
    
    @Override
    public boolean shouldTrigger(String content) {
        return content.toLowerCase().startsWith("/myskill");
    }
    
    @Override
    public String execute(Object params) throws Exception {
        // Your skill logic here
        return "Skill executed!";
    }
}
```

## Creating Plugins

```java
public class MyPlugin implements Plugin {
    @Override
    public String getName() { return "my-plugin"; }
    
    @Override
    public String getVersion() { return "1.0.0"; }
    
    @Override
    public void initialize(PluginContext context) {
        // Register skills, channels, etc.
        context.getSkillRegistry().registerSkill(new MySkill());
    }
    
    @Override
    public void start() { }
    
    @Override
    public void stop() { }
}
```

## License

MIT License

## Credits

- Original OpenClaw: https://github.com/openclaw/openclaw
- This Java implementation is inspired by the TypeScript version
- Wechaty: https://github.com/wechaty/wechaty
