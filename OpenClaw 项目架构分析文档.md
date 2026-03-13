# OpenClaw 项目架构分析文档

## 目录

1. [项目概述](#1-项目概述)
2. [架构设计](#2-架构设计)
3. [核心模块分析](#3-核心模块分析)
4. [代理模式详解](#4-代理模式详解)
5. [数据流分析](#5-数据流分析)
6. [Java版本详解](#6-java版本详解)
7. [Python版本详解](#7-python版本详解)
8. [对比分析](#8-对比分析)
9. [扩展指南](#9-扩展指南)
10. [部署指南](#10-部署指南)

---

## 1. 项目概述

### 1.1 什么是OpenClaw

OpenClaw是一个**自托管的AI助手网关**，采用Hub-and-Spoke（轮毂-辐条）架构设计。它作为中央枢纽，连接各种消息渠道（微信、WhatsApp、Slack等）与AI模型提供商，实现统一的AI助手服务。

### 1.2 核心特性

| 特性 | 描述 |
|------|------|
| **多渠道接入** | 支持微信机器人、WebSocket、HTTP API等多种消息渠道 |
| **多AI提供商** | 支持智谱AI、通义千问、文心一言、DeepSeek等国内大模型 |
| **技能系统** | 模块化的技能扩展机制，支持自定义技能 |
| **插件架构** | 运行时加载插件，动态扩展功能 |
| **安全认证** | JWT Token认证，会话管理 |
| **持久化存储** | RocksDB高性能存储 |

### 1.3 项目版本

| 版本 | 语言 | 代码量 | 特点 |
|------|------|--------|------|
| **Java版** | Java 17+ | ~4,936行 | Netty高性能，依赖注入 |
| **Python版** | Python 3.10+ | ~4,576行 | FastAPI异步，国内大模型 |

---

## 2. 架构设计

### 2.1 整体架构图

```
┌─────────────────────────────────────────────────────────────────────────┐
│                           OpenClaw Gateway                               │
│  ┌───────────────────────────────────────────────────────────────────┐  │
│  │                      Gateway Server (Hub)                          │  │
│  │  ┌─────────────────────────────────────────────────────────────┐  │  │
│  │  │              HTTP / WebSocket Server                         │  │  │
│  │  │  ┌──────────┐ ┌──────────┐ ┌──────────┐ ┌──────────┐       │  │  │
│  │  │  │ 微信机器人 │ │WebSocket │ │ HTTP API │ │  更多...  │       │  │  │
│  │  │  └─────┬────┘ └─────┬────┘ └─────┬────┘ └─────┬────┘       │  │  │
│  │  └────────┼────────────┼────────────┼────────────┼─────────────┘  │  │
│  │           │            │            │            │                 │  │
│  │  ┌────────┴────────────┴────────────┴────────────┴─────────────┐  │  │
│  │  │                    Channel Manager                            │  │  │
│  │  │         (渠道适配器管理 - Spoke Pattern)                       │  │  │
│  │  └──────────────────────────┬───────────────────────────────────┘  │  │
│  └─────────────────────────────┼──────────────────────────────────────┘  │
│                                │                                          │
│  ┌─────────────────────────────┴──────────────────────────────────────┐  │
│  │                       Agent Runner                                  │  │
│  │  ┌───────────────────────────────────────────────────────────────┐ │  │
│  │  │                     Skill Registry                             │ │  │
│  │  │  ┌─────────┐ ┌─────────┐ ┌─────────┐ ┌─────────┐ ┌─────────┐ │ │  │
│  │  │  │  Help   │ │  Time   │ │ Weather │ │ Calc    │ │ Custom  │ │ │  │
│  │  │  └─────────┘ └─────────┘ └─────────┘ └─────────┘ └─────────┘ │ │  │
│  │  └───────────────────────────────────────────────────────────────┘ │  │
│  └─────────────────────────────┬──────────────────────────────────────┘  │
│                                │                                          │
│  ┌─────────────────────────────┴──────────────────────────────────────┐  │
│  │                   AI Provider Manager                               │  │
│  │  ┌─────────┐ ┌─────────┐ ┌─────────┐ ┌─────────┐ ┌─────────┐      │  │
│  │  │ 智谱AI  │ │ 通义千问 │ │ 文心一言 │ │ DeepSeek│ │ Moonshot│      │  │
│  │  └─────────┘ └─────────┘ └─────────┘ └─────────┘ └─────────┘      │  │
│  └────────────────────────────────────────────────────────────────────┘  │
│                                                                           │
│  ┌────────────────────────────────────────────────────────────────────┐  │
│  │  ┌─────────────┐ ┌─────────────┐ ┌─────────────┐ ┌─────────────┐  │  │
│  │  │   Security  │ │   Storage   │ │   Plugin    │ │   Config    │  │  │
│  │  │   Manager   │ │   Service   │ │   Manager   │ │   Manager   │  │  │
│  │  └─────────────┘ └─────────────┘ └─────────────┘ └─────────────┘  │  │
│  └────────────────────────────────────────────────────────────────────┘  │
└─────────────────────────────────────────────────────────────────────────┘
```

### 2.2 Hub-and-Spoke 架构模式

OpenClaw采用**Hub-and-Spoke（轮毂-辐条）**架构模式：

```
                    ┌─────────────────┐
                    │   微信机器人     │
                    └────────┬────────┘
                             │
    ┌──────────┐             │            ┌──────────┐
    │ WhatsApp │─────────────┼────────────│  Slack   │
    └──────────┘             │            └──────────┘
                             │
                    ┌────────┴────────┐
                    │                  │
                    │   OpenClaw Hub   │
                    │   (Gateway)      │
                    │                  │
                    └────────┬────────┘
                             │
    ┌──────────┐             │            ┌──────────┐
    │ Discord  │─────────────┼────────────│ Telegram │
    └──────────┘             │            └──────────┘
                             │
                    ┌────────┴────────┐
                    │   HTTP API      │
                    └─────────────────┘
```

**优势：**
- **集中管理**：所有消息渠道通过统一入口处理
- **松耦合**：各渠道适配器独立，互不影响
- **易扩展**：新增渠道只需实现适配器接口
- **统一调度**：AI处理、技能执行集中管理

---

## 3. 核心模块分析

### 3.1 模块总览

```
┌─────────────────────────────────────────────────────────────────┐
│                        OpenClaw 核心模块                         │
├─────────────────────────────────────────────────────────────────┤
│                                                                 │
│  ┌─────────────┐   ┌─────────────┐   ┌─────────────┐          │
│  │   Gateway   │   │   Channel   │   │    Agent    │          │
│  │   网关服务   │   │   渠道适配   │   │   代理运行   │          │
│  └─────────────┘   └─────────────┘   └─────────────┘          │
│                                                                 │
│  ┌─────────────┐   ┌─────────────┐   ┌─────────────┐          │
│  │   Skill     │   │  Provider   │   │  Security   │          │
│  │   技能系统   │   │   AI提供商   │   │   安全管理   │          │
│  └─────────────┘   └─────────────┘   └─────────────┘          │
│                                                                 │
│  ┌─────────────┐   ┌─────────────┐   ┌─────────────┐          │
│  │  Storage    │   │   Plugin    │   │   Config    │          │
│  │   存储服务   │   │   插件系统   │   │   配置管理   │          │
│  └─────────────┘   └─────────────┘   └─────────────┘          │
│                                                                 │
└─────────────────────────────────────────────────────────────────┘
```

### 3.2 模块职责

| 模块 | 职责 | 关键类/接口 |
|------|------|-------------|
| **Gateway** | HTTP/WebSocket服务器，处理所有网络请求 | GatewayServer, HttpHandler, WebSocketHandler |
| **Channel** | 消息渠道适配，连接各种消息平台 | ChannelAdapter, ChannelManager, WeChatBotAdapter |
| **Agent** | 消息处理流水线，协调技能和AI | AgentRunner, AgentContext, AgentStatus |
| **Skill** | 技能注册与执行，扩展AI能力 | Skill, SkillRegistry, DefaultSkills |
| **Provider** | AI模型提供商管理，统一调用接口 | AIProvider, ProviderManager, ZhipuProvider |
| **Security** | 认证授权，Token管理 | SecurityManager, JWT验证 |
| **Storage** | 数据持久化，会话存储 | StorageService, RocksDBStorage |
| **Plugin** | 插件加载与管理 | Plugin, PluginManager, PluginContext |
| **Config** | 配置加载与管理 | OpenClawConfig, ProviderConfig |

---

## 4. 代理模式详解

### 4.1 代理模式概述

OpenClaw中使用了多种代理模式：

#### 4.1.1 渠道代理 (Channel Adapter Proxy)

```
┌──────────────────────────────────────────────────────────────┐
│                    Channel Adapter Pattern                    │
├──────────────────────────────────────────────────────────────┤
│                                                              │
│  ┌─────────────┐      ┌─────────────┐      ┌─────────────┐ │
│  │   微信服务器  │      │  Channel    │      │  OpenClaw   │ │
│  │             │      │  Adapter    │      │   Gateway   │ │
│  │  发送消息 ───┼─────►│  (代理)     ├─────►│             │ │
│  │             │      │             │      │             │ │
│  │  ◄──────────┼──────┤  转换响应   │◄─────┤  AI响应     │ │
│  │             │      │             │      │             │ │
│  └─────────────┘      └─────────────┘      └─────────────┘ │
│                                                              │
│  适配器职责：                                                 │
│  1. 接收外部平台消息                                          │
│  2. 转换为统一消息格式                                        │
│  3. 调用Gateway处理                                          │
│  4. 将响应转换回平台格式                                      │
│                                                              │
└──────────────────────────────────────────────────────────────┘
```

#### 4.1.2 AI提供商代理 (Provider Proxy)

```
┌──────────────────────────────────────────────────────────────┐
│                    AI Provider Proxy Pattern                  │
├──────────────────────────────────────────────────────────────┤
│                                                              │
│  ┌─────────────┐      ┌─────────────┐      ┌─────────────┐ │
│  │   Agent     │      │  Provider   │      │   AI API    │ │
│  │   Runner    │      │  Manager    │      │ (智谱/通义)  │ │
│  │             │      │  (代理)     │      │             │ │
│  │  请求AI ────┼─────►│             ├─────►│             │ │
│  │             │      │  路由选择   │      │  处理请求   │ │
│  │             │      │             │      │             │ │
│  │  ◄──────────┼──────┤  统一响应   │◄─────┤  返回结果   │ │
│  │             │      │             │      │             │ │
│  └─────────────┘      └─────────────┘      └─────────────┘ │
│                                                              │
│  代理职责：                                                   │
│  1. 统一AI调用接口                                           │
│  2. 路由到不同AI提供商                                       │
│  3. 处理认证和限流                                           │
│  4. 统一响应格式                                             │
│                                                              │
└──────────────────────────────────────────────────────────────┘
```

### 4.2 接口设计

#### 4.2.1 ChannelAdapter 接口

```java
// Java版本
public interface ChannelAdapter {
    String getChannelType();           // 获取渠道类型
    String getDisplayName();           // 获取显示名称
    void initialize() throws Exception; // 初始化
    void start() throws Exception;      // 启动
    void stop();                        // 停止
    boolean isConnected();              // 是否连接
    void sendMessage(String userId, String message) throws Exception;  // 发送消息
    void sendMessageWithAttachment(String userId, String message, String attachmentUrl) throws Exception;
    int getActiveConnectionCount();     // 获取连接数
}
```

```python
# Python版本
class ChannelAdapter(ABC):
    @property
    @abstractmethod
    def channel_type(self) -> str: pass
    
    @property
    @abstractmethod
    def display_name(self) -> str: pass
    
    @abstractmethod
    async def initialize(self) -> None: pass
    
    @abstractmethod
    async def start(self) -> None: pass
    
    @abstractmethod
    async def stop(self) -> None: pass
    
    @abstractmethod
    def is_connected(self) -> bool: pass
    
    @abstractmethod
    async def send_message(self, user_id: str, message: str) -> None: pass
```

#### 4.2.2 AIProvider 接口

```java
// Java版本
public interface AIProvider {
    String getName();                   // 提供商名称
    boolean isAvailable();              // 是否可用
    String getModel();                  // 当前模型
    void setModel(String model);        // 设置模型
    String generate(String prompt) throws Exception;  // 生成响应
    String generateWithHistory(List<ChatMessage> messages) throws Exception;
    void streamGenerate(String prompt, Consumer<String> callback) throws Exception;
}
```

```python
# Python版本
class AIProvider(ABC):
    @property
    @abstractmethod
    def name(self) -> str: pass
    
    @property
    @abstractmethod
    def available(self) -> bool: pass
    
    @property
    @abstractmethod
    def model(self) -> str: pass
    
    @abstractmethod
    async def generate(self, prompt: str) -> str: pass
    
    @abstractmethod
    async def generate_with_history(self, messages: List[ChatMessage]) -> str: pass
    
    @abstractmethod
    async def stream_generate(self, prompt: str, callback: Callable[[str], None]) -> None: pass
```

### 4.3 代理实现示例

#### 4.3.1 微信机器人适配器

```
┌─────────────────────────────────────────────────────────────────┐
│                  WeChatBotAdapter 代理实现                       │
├─────────────────────────────────────────────────────────────────┤
│                                                                 │
│  外部消息流程：                                                   │
│                                                                 │
│  1. 微信用户发送消息                                              │
│         │                                                       │
│         ▼                                                       │
│  2. Wechaty/ComWechat 后端接收                                   │
│         │                                                       │
│         ▼                                                       │
│  3. POST 到 OpenClaw /wechatbot/message                         │
│         │                                                       │
│         ▼                                                       │
│  4. WeChatBotHttpHandler 接收                                    │
│         │                                                       │
│         ├──► parse_message() 解析JSON                           │
│         │                                                       │
│         ├──► AgentRunner.process_message() 处理                 │
│         │         │                                             │
│         │         ├──► 检查技能触发                              │
│         │         ├──► 调用AI生成响应                           │
│         │         │                                             │
│         ▼                                                       │
│  5. WeChatBotAdapter.send_message() 发送响应                     │
│         │                                                       │
│         ▼                                                       │
│  6. 微信用户收到回复                                              │
│                                                                 │
└─────────────────────────────────────────────────────────────────┘
```

---

## 5. 数据流分析

### 5.1 消息处理流程

```
┌─────────────────────────────────────────────────────────────────────────┐
│                        OpenClaw 消息处理流程                             │
├─────────────────────────────────────────────────────────────────────────┤
│                                                                         │
│  ┌──────────┐    ┌──────────┐    ┌──────────┐    ┌──────────┐         │
│  │  用户    │    │  渠道    │    │  网关    │    │  代理    │         │
│  │  发送    │───►│  适配    │───►│  接收    │───►│  运行    │         │
│  │  消息    │    │  器      │    │  请求    │    │  器      │         │
│  └──────────┘    └──────────┘    └──────────┘    └────┬─────┘         │
│                                                       │                │
│                                                       ▼                │
│  ┌──────────────────────────────────────────────────────────────────┐ │
│  │                      Agent Runner 处理                            │ │
│  │                                                                  │ │
│  │   ┌─────────────┐                                               │ │
│  │   │ 1. 验证消息  │                                               │ │
│  │   │    - 检查长度                                                │ │
│  │   │    - 检查格式                                                │ │
│  │   └──────┬──────┘                                               │ │
│  │          │                                                       │ │
│  │          ▼                                                       │ │
│  │   ┌─────────────┐                                               │ │
│  │   │ 2. 技能匹配  │                                               │ │
│  │   │    - 检查命令前缀 /                                          │ │
│  │   │    - 检查关键词触发                                          │ │
│  │   │    - 执行匹配的技能                                          │ │
│  │   └──────┬──────┘                                               │ │
│  │          │                                                       │ │
│  │          ├─────► 如果技能匹配，返回技能结果                        │ │
│  │          │                                                       │ │
│  │          ▼                                                       │ │
│  │   ┌─────────────┐                                               │ │
│  │   │ 3. AI处理   │                                               │ │
│  │   │    - 构建对话历史                                            │ │
│  │   │    - 调用AI提供商                                            │ │
│  │   │    - 生成响应                                                │ │
│  │   └──────┬──────┘                                               │ │
│  │          │                                                       │ │
│  │          ▼                                                       │ │
│  │   ┌─────────────┐                                               │ │
│  │   │ 4. 更新历史  │                                               │ │
│  │   │    - 保存用户消息                                            │ │
│  │   │    - 保存AI响应                                              │ │
│  │   └──────┬──────┘                                               │ │
│  │          │                                                       │ │
│  └──────────┼──────────────────────────────────────────────────────┘ │
│             │                                                          │
│             ▼                                                          │
│  ┌──────────┐    ┌──────────┐    ┌──────────┐    ┌──────────┐         │
│  │  返回    │◄───│  渠道    │◄───│  网关    │◄───│  响应    │         │
│  │  用户    │    │  适配    │    │  发送    │    │  结果    │         │
│  │          │    │  器      │    │          │    │          │         │
│  └──────────┘    └──────────┘    └──────────┘    └──────────┘         │
│                                                                         │
└─────────────────────────────────────────────────────────────────────────┘
```

### 5.2 技能执行流程

```
┌─────────────────────────────────────────────────────────────────┐
│                      技能执行流程                                │
├─────────────────────────────────────────────────────────────────┤
│                                                                 │
│  用户输入: "/weather 北京"                                       │
│                                                                 │
│  ┌─────────────────────────────────────────────────────────┐   │
│  │ 1. 解析命令                                               │   │
│  │    - 提取技能名: "weather"                                │   │
│  │    - 提取参数: "北京"                                     │   │
│  └───────────────────────────┬─────────────────────────────┘   │
│                              │                                  │
│                              ▼                                  │
│  ┌─────────────────────────────────────────────────────────┐   │
│  │ 2. 查找技能                                               │   │
│  │    - SkillRegistry.get_skill("weather")                  │   │
│  │    - 返回 WeatherSkill 实例                               │   │
│  └───────────────────────────┬─────────────────────────────┘   │
│                              │                                  │
│                              ▼                                  │
│  ┌─────────────────────────────────────────────────────────┐   │
│  │ 3. 执行技能                                               │   │
│  │    - WeatherSkill.execute({"args": "北京"})              │   │
│  │    - 调用天气API                                          │   │
│  │    - 格式化响应                                           │   │
│  └───────────────────────────┬─────────────────────────────┘   │
│                              │                                  │
│                              ▼                                  │
│  ┌─────────────────────────────────────────────────────────┐   │
│  │ 4. 返回结果                                               │   │
│  │    "🌤️ 北京 的天气: 晴，温度 25°C"                        │   │
│  └─────────────────────────────────────────────────────────┘   │
│                                                                 │
└─────────────────────────────────────────────────────────────────┘
```

### 5.3 AI调用流程

```
┌─────────────────────────────────────────────────────────────────┐
│                      AI调用流程                                  │
├─────────────────────────────────────────────────────────────────┤
│                                                                 │
│  用户输入: "你好，请介绍一下自己"                                 │
│                                                                 │
│  ┌─────────────────────────────────────────────────────────┐   │
│  │ 1. 构建对话上下文                                          │   │
│  │    - 系统提示词                                            │   │
│  │    - 对话历史                                              │   │
│  │    - 当前用户输入                                          │   │
│  └───────────────────────────┬─────────────────────────────┘   │
│                              │                                  │
│                              ▼                                  │
│  ┌─────────────────────────────────────────────────────────┐   │
│  │ 2. 选择AI提供商                                            │   │
│  │    - 默认提供商: zhipu                                     │   │
│  │    - 检查可用性                                            │   │
│  └───────────────────────────┬─────────────────────────────┘   │
│                              │                                  │
│                              ▼                                  │
│  ┌─────────────────────────────────────────────────────────┐   │
│  │ 3. 调用AI API                                              │   │
│  │    - POST https://open.bigmodel.cn/api/paas/v4/chat      │   │
│  │    - Headers: Authorization: Bearer {api_key}            │   │
│  │    - Body: {model, messages, max_tokens, temperature}    │   │
│  └───────────────────────────┬─────────────────────────────┘   │
│                              │                                  │
│                              ▼                                  │
│  ┌─────────────────────────────────────────────────────────┐   │
│  │ 4. 解析响应                                                │   │
│  │    - 提取 content                                          │   │
│  │    - 处理错误                                              │   │
│  └───────────────────────────┬─────────────────────────────┘   │
│                              │                                  │
│                              ▼                                  │
│  ┌─────────────────────────────────────────────────────────┐   │
│  │ 5. 返回AI响应                                              │   │
│  │    "你好！我是OpenClaw，一个自托管的AI助手..."              │   │
│  └─────────────────────────────────────────────────────────┘   │
│                                                                 │
└─────────────────────────────────────────────────────────────────┘
```

---

## 6. Java版本详解

### 6.1 项目结构

```
openclaw-java/
├── pom.xml                              # Maven配置
├── README.md                            # 项目文档
├── run.sh                               # 运行脚本
└── src/
    ├── main/
    │   ├── java/ai/openclaw/
    │   │   ├── OpenClawApplication.java    # 主入口
    │   │   ├── OpenClawModule.java         # 依赖注入模块
    │   │   │
    │   │   ├── config/
    │   │   │   └── OpenClawConfig.java     # 配置管理
    │   │   │
    │   │   ├── gateway/
    │   │   │   ├── GatewayServer.java      # 网关接口
    │   │   │   ├── DefaultGatewayServer.java # Netty服务器
    │   │   │   ├── HttpServerHandler.java  # HTTP处理器
    │   │   │   └── WebSocketFrameHandler.java # WebSocket处理器
    │   │   │
    │   │   ├── channel/
    │   │   │   ├── ChannelAdapter.java     # 渠道适配器接口
    │   │   │   ├── ChannelManager.java     # 渠道管理接口
    │   │   │   ├── DefaultChannelManager.java # 默认实现
    │   │   │   ├── WeChatBotChannelAdapter.java # 微信机器人
    │   │   │   └── WeChatBotHttpHandler.java # 微信HTTP处理
    │   │   │
    │   │   ├── agent/
    │   │   │   ├── AgentRunner.java        # 代理运行器接口
    │   │   │   ├── DefaultAgentRunner.java # 默认实现
    │   │   │   ├── AgentContext.java       # 代理上下文
    │   │   │   └── AgentStatus.java        # 状态枚举
    │   │   │
    │   │   ├── skill/
    │   │   │   ├── Skill.java              # 技能接口
    │   │   │   ├── SkillRegistry.java      # 技能注册表接口
    │   │   │   └── DefaultSkillRegistry.java # 默认实现
    │   │   │
    │   │   ├── provider/
    │   │   │   ├── AIProvider.java         # AI提供商接口
    │   │   │   ├── AIProviderManager.java  # 提供商管理接口
    │   │   │   ├── DefaultAIProviderManager.java # 默认实现
    │   │   │   └── ChatMessage.java        # 聊天消息
    │   │   │
    │   │   ├── security/
    │   │   │   ├── SecurityManager.java    # 安全管理接口
    │   │   │   └── DefaultSecurityManager.java # JWT实现
    │   │   │
    │   │   ├── storage/
    │   │   │   ├── StorageService.java     # 存储服务接口
    │   │   │   └── RocksDBStorageService.java # RocksDB实现
    │   │   │
    │   │   └── plugin/
    │   │       ├── Plugin.java             # 插件接口
    │   │       ├── PluginManager.java      # 插件管理接口
    │   │       ├── DefaultPluginManager.java # 默认实现
    │   │       └── PluginContext.java      # 插件上下文
    │   │
    │   └── resources/
    │       ├── application.conf            # 配置文件
    │       └── logback.xml                 # 日志配置
    │
    └── test/
        └── java/ai/openclaw/
            └── OpenClawTest.java           # 单元测试
```

### 6.2 核心类详解

#### 6.2.1 GatewayServer

```java
/**
 * 网关服务器 - OpenClaw的核心Hub
 * 
 * 职责：
 * 1. 启动Netty服务器监听HTTP/WebSocket请求
 * 2. 路由请求到对应的处理器
 * 3. 管理WebSocket连接
 * 4. 提供REST API端点
 */
public interface GatewayServer {
    void start() throws Exception;   // 启动服务器
    void stop();                      // 停止服务器
    boolean isRunning();              // 是否运行中
    int getPort();                    // 获取端口
}
```

#### 6.2.2 AgentRunner

```java
/**
 * 代理运行器 - 消息处理的核心
 * 
 * 职责：
 * 1. 接收来自渠道的消息
 * 2. 检查并执行技能
 * 3. 调用AI生成响应
 * 4. 管理对话历史
 */
public interface AgentRunner {
    CompletableFuture<String> processMessage(
        String userId, 
        String channel, 
        String content
    );
    
    CompletableFuture<String> executeSkill(
        String userId, 
        String skillName, 
        Object params
    );
    
    AgentStatus getStatus();
    void start();
    void stop();
}
```

### 6.3 技术栈

| 组件 | 技术 | 说明 |
|------|------|------|
| 网络框架 | Netty | 高性能异步网络框架 |
| 依赖注入 | Google Guice | 轻量级DI框架 |
| 配置管理 | Typesafe Config | HOCON格式配置 |
| 日志 | Logback | SLF4J实现 |
| 存储 | RocksDB | 嵌入式KV存储 |
| 安全 | JWT | Token认证 |
| JSON | Jackson | JSON序列化 |

---

## 7. Python版本详解

### 7.1 项目结构

```
openclaw-python/
├── pyproject.toml                      # 项目配置
├── README.md                           # 项目文档
├── openclaw/
│   ├── __init__.py
│   ├── cli.py                          # 命令行入口
│   │
│   ├── config/
│   │   └── __init__.py                 # 配置管理 (Pydantic)
│   │
│   ├── gateway/
│   │   ├── __init__.py
│   │   ├── server.py                   # FastAPI服务器
│   │   ├── http_handler.py             # HTTP处理器
│   │   └── websocket_handler.py        # WebSocket处理器
│   │
│   ├── channel/
│   │   ├── __init__.py
│   │   ├── base.py                     # 渠道适配器基类
│   │   ├── manager.py                  # 渠道管理器
│   │   └── wechatbot.py                # 微信机器人适配器
│   │
│   ├── agent/
│   │   ├── __init__.py
│   │   ├── runner.py                   # 代理运行器
│   │   └── context.py                  # 代理上下文
│   │
│   ├── skill/
│   │   ├── __init__.py
│   │   ├── base.py                     # 技能基类
│   │   ├── registry.py                 # 技能注册表
│   │   └── builtin.py                  # 内置技能
│   │
│   ├── provider/
│   │   ├── __init__.py
│   │   ├── base.py                     # AI提供商基类
│   │   ├── manager.py                  # 提供商管理器
│   │   ├── message.py                  # 聊天消息
│   │   ├── zhipu.py                    # 智谱AI
│   │   ├── qwen.py                     # 通义千问
│   │   ├── wenxin.py                   # 文心一言
│   │   ├── spark.py                    # 讯飞星火
│   │   ├── moonshot.py                 # Moonshot
│   │   ├── deepseek.py                 # DeepSeek
│   │   └── mock_provider.py            # Mock测试
│   │
│   ├── security/
│   │   ├── __init__.py
│   │   └── manager.py                  # 安全管理器
│   │
│   ├── storage/
│   │   ├── __init__.py
│   │   └── service.py                  # 存储服务
│   │
│   └── plugin/
│       ├── __init__.py
│       ├── base.py                     # 插件基类
│       ├── manager.py                  # 插件管理器
│       └── context.py                  # 插件上下文
│
├── tests/
│   └── test_openclaw.py                # 单元测试
│
└── examples/
    ├── custom_skill.py                 # 自定义技能示例
    └── wechat_bot.py                   # 微信机器人示例
```

### 7.2 核心类详解

#### 7.2.1 GatewayServer

```python
class GatewayServer:
    """
    网关服务器 - FastAPI实现
    
    职责：
    1. 启动FastAPI + Uvicorn服务器
    2. 注册HTTP和WebSocket路由
    3. 管理应用生命周期
    4. 提供REST API
    """
    
    def __init__(self, config, agent_runner, skill_registry, ...):
        self.config = config
        self.app: Optional[FastAPI] = None
        
    def create_app(self) -> FastAPI:
        """创建FastAPI应用"""
        
    async def start(self):
        """启动服务器"""
        
    async def stop(self):
        """停止服务器"""
```

#### 7.2.2 AgentRunner

```python
class AgentRunner:
    """
    代理运行器 - 异步消息处理
    
    职责：
    1. 异步处理消息
    2. 技能匹配与执行
    3. AI调用
    4. 对话历史管理
    """
    
    async def process_message(
        self,
        user_id: str,
        channel: str,
        content: str,
        context: Optional[AgentContext] = None,
    ) -> str:
        """处理消息"""
        
    async def execute_skill(
        self,
        user_id: str,
        skill_name: str,
        params: Any,
    ) -> str:
        """执行技能"""
```

### 7.3 支持的国内大模型

| 提供商 | 模型 | API端点 | 免费额度 |
|--------|------|---------|----------|
| 智谱AI | glm-4-flash | open.bigmodel.cn | ✅ |
| 通义千问 | qwen-turbo | dashscope.aliyuncs.com | ✅ |
| 文心一言 | ernie-bot-turbo | aip.baidubce.com | ✅ |
| 讯飞星火 | spark-v3.5 | spark-api.xf-yun.com | ✅ |
| Moonshot | moonshot-v1-8k | api.moonshot.cn | ✅ |
| DeepSeek | deepseek-chat | api.deepseek.com | ✅ |

### 7.4 技术栈

| 组件 | 技术 | 说明 |
|------|------|------|
| Web框架 | FastAPI | 现代异步Web框架 |
| ASGI服务器 | Uvicorn | 高性能ASGI服务器 |
| 数据验证 | Pydantic | 数据模型验证 |
| HTTP客户端 | httpx | 异步HTTP客户端 |
| 安全 | PyJWT | JWT认证 |
| CLI | Typer + Rich | 命令行界面 |
| 配置 | Pydantic Settings | 环境变量配置 |

---

## 8. 对比分析

### 8.1 架构对比

| 方面 | Java版本 | Python版本 |
|------|----------|------------|
| **网络框架** | Netty (自定义) | FastAPI + Uvicorn |
| **并发模型** | 线程池 + EventLoop | asyncio协程 |
| **依赖注入** | Google Guice | 无（手动管理） |
| **配置格式** | HOCON | YAML/环境变量 |
| **类型系统** | 静态类型 | 类型提示 (Type Hints) |

### 8.2 功能对比

| 功能 | Java版本 | Python版本 |
|------|----------|------------|
| **HTTP API** | ✅ | ✅ |
| **WebSocket** | ✅ | ✅ |
| **微信机器人** | ✅ | ✅ |
| **技能系统** | ✅ | ✅ |
| **AI提供商** | Mock | 6个国内大模型 |
| **插件系统** | ✅ | ✅ |
| **安全认证** | JWT | JWT |
| **持久化存储** | RocksDB | RocksDB/内存 |

### 8.3 性能对比

| 指标 | Java版本 | Python版本 |
|------|----------|------------|
| **启动时间** | ~2秒 | ~1秒 |
| **内存占用** | ~100MB | ~50MB |
| **并发连接** | 10,000+ | 1,000+ |
| **响应延迟** | <10ms | <20ms |

### 8.4 适用场景

| 场景 | 推荐版本 | 原因 |
|------|----------|------|
| **企业级部署** | Java | 高性能、稳定性 |
| **快速原型** | Python | 开发效率高 |
| **国内大模型** | Python | 已集成6个提供商 |
| **高并发场景** | Java | Netty性能优势 |
| **AI研究** | Python | 生态丰富 |

---

## 9. 扩展指南

### 9.1 添加新渠道适配器

#### Java版本

```java
// 1. 实现ChannelAdapter接口
public class TelegramAdapter implements ChannelAdapter {
    
    @Override
    public String getChannelType() {
        return "telegram";
    }
    
    @Override
    public String getDisplayName() {
        return "Telegram";
    }
    
    @Override
    public void initialize() throws Exception {
        // 初始化Telegram Bot API
    }
    
    @Override
    public void start() throws Exception {
        // 启动长轮询或Webhook
    }
    
    @Override
    public void stop() {
        // 停止服务
    }
    
    @Override
    public boolean isConnected() {
        return true;
    }
    
    @Override
    public void sendMessage(String userId, String message) throws Exception {
        // 发送Telegram消息
    }
    
    @Override
    public int getActiveConnectionCount() {
        return 0;
    }
}

// 2. 注册到ChannelManager
channelManager.registerAdapter(new TelegramAdapter(config));
```

#### Python版本

```python
# 1. 实现ChannelAdapter基类
from openclaw.channel.base import ChannelAdapter

class TelegramAdapter(ChannelAdapter):
    
    @property
    def channel_type(self) -> str:
        return "telegram"
    
    @property
    def display_name(self) -> str:
        return "Telegram"
    
    async def initialize(self) -> None:
        # 初始化Telegram Bot API
        pass
    
    async def start(self) -> None:
        # 启动轮询
        pass
    
    async def stop(self) -> None:
        pass
    
    def is_connected(self) -> bool:
        return True
    
    async def send_message(self, user_id: str, message: str) -> None:
        # 发送消息
        pass

# 2. 注册
channel_manager.register_adapter(TelegramAdapter(config))
```

### 9.2 添加新技能

#### Java版本

```java
public class TranslateSkill implements Skill {
    
    @Override
    public String getName() { return "translate"; }
    
    @Override
    public String getDescription() { return "翻译文本"; }
    
    @Override
    public String getVersion() { return "1.0.0"; }
    
    @Override
    public String getCategory() { return "utility"; }
    
    @Override
    public boolean shouldTrigger(String content) {
        return content.startsWith("/translate");
    }
    
    @Override
    public String execute(Object params) throws Exception {
        // 翻译逻辑
        return "翻译结果";
    }
}

// 注册
skillRegistry.registerSkill(new TranslateSkill());
```

#### Python版本

```python
from openclaw.skill.base import Skill

class TranslateSkill(Skill):
    
    @property
    def name(self) -> str:
        return "translate"
    
    @property
    def description(self) -> str:
        return "翻译文本"
    
    @property
    def category(self) -> str:
        return "utility"
    
    def should_trigger(self, content: str) -> bool:
        return content.startswith("/translate")
    
    async def execute(self, params) -> str:
        # 翻译逻辑
        return "翻译结果"

# 注册
skill_registry.register_skill(TranslateSkill())
```

### 9.3 添加新AI提供商

#### Python版本

```python
from openclaw.provider.base import AIProvider
from openclaw.provider.message import ChatMessage

class NewAIProvider(AIProvider):
    
    def __init__(self, config):
        self.config = config
        self._model = config.model
        self._api_key = config.api_key
    
    @property
    def name(self) -> str:
        return "newai"
    
    @property
    def display_name(self) -> str:
        return "NewAI"
    
    @property
    def available(self) -> bool:
        return self._api_key is not None
    
    @property
    def model(self) -> str:
        return self._model
    
    @model.setter
    def model(self, value: str):
        self._model = value
    
    async def generate(self, prompt: str) -> str:
        # 调用AI API
        import httpx
        async with httpx.AsyncClient() as client:
            response = await client.post(
                "https://api.newai.com/v1/chat",
                headers={"Authorization": f"Bearer {self._api_key}"},
                json={"model": self._model, "prompt": prompt}
            )
            return response.json()["result"]
    
    async def generate_with_history(self, messages: list) -> str:
        # 带历史的生成
        pass
    
    async def stream_generate(self, prompt: str, callback) -> None:
        # 流式生成
        pass
```

---

## 10. 部署指南

### 10.1 Java版本部署

#### 方式1：直接运行

```bash
# 构建
cd openclaw-java
mvn clean package

# 运行
java -jar target/openclaw-java-1.0.0-SNAPSHOT.jar

# 带参数运行
java -jar target/openclaw-java-1.0.0-SNAPSHOT.jar \
  --port 9090 \
  --debug
```

#### 方式2：Docker部署

```dockerfile
# Dockerfile
FROM openjdk:17-jdk-slim

WORKDIR /app
COPY target/openclaw-java-1.0.0-SNAPSHOT.jar app.jar

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "app.jar"]
```

```bash
# 构建镜像
docker build -t openclaw-java .

# 运行容器
docker run -d \
  --name openclaw \
  -p 8080:8080 \
  -e WECHATBOT_ENDPOINT=http://host.docker.internal:3000 \
  openclaw-java
```

### 10.2 Python版本部署

#### 方式1：直接运行

```bash
# 安装
cd openclaw-python
pip install -e .

# 运行
openclaw run

# 带参数
openclaw run --port 9090 --debug
```

#### 方式2：Docker部署

```dockerfile
# Dockerfile
FROM python:3.11-slim

WORKDIR /app
COPY . .

RUN pip install -e .

EXPOSE 8080

CMD ["openclaw", "run", "--host", "0.0.0.0"]
```

```bash
# 构建镜像
docker build -t openclaw-python .

# 运行容器
docker run -d \
  --name openclaw \
  -p 8080:8080 \
  -e ZHIPU_API_KEY=your_key \
  openclaw-python
```

#### 方式3：Systemd服务

```ini
# /etc/systemd/system/openclaw.service
[Unit]
Description=OpenClaw AI Assistant Gateway
After=network.target

[Service]
Type=simple
User=openclaw
WorkingDirectory=/opt/openclaw
Environment="ZHIPU_API_KEY=your_key"
ExecStart=/usr/local/bin/openclaw run
Restart=on-failure

[Install]
WantedBy=multi-user.target
```

```bash
# 启用服务
sudo systemctl enable openclaw
sudo systemctl start openclaw
```

### 10.3 微信机器人配置

#### Wechaty配置示例

```javascript
// wechaty-bot.js
const { WechatyBuilder } = require('wechaty')

const OPENCLAW_URL = 'http://localhost:8080'

const bot = WechatyBuilder.build()

bot.on('login', async (user) => {
  console.log(`登录成功: ${user}`)
  
  // 通知OpenClaw
  await fetch(`${OPENCLAW_URL}/wechatbot/event`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({
      type: 'login',
      botId: user.id,
      botName: user.name()
    })
  })
})

bot.on('message', async (message) => {
  // 转发消息到OpenClaw
  const response = await fetch(`${OPENCLAW_URL}/wechatbot/message`, {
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
  })
  
  console.log(await response.json())
})

bot.start()
```

---

## 附录

### A. API端点列表

| 端点 | 方法 | 描述 |
|------|------|------|
| `/` | GET | Web界面 |
| `/health` | GET | 健康检查 |
| `/api/status` | GET | 服务器状态 |
| `/api/channels` | GET | 渠道列表 |
| `/api/skills` | GET | 技能列表 |
| `/api/message` | POST | 发送消息 |
| `/ws` | WS | WebSocket连接 |
| `/wechatbot/message` | POST | 微信消息回调 |
| `/wechatbot/event` | POST | 微信事件回调 |
| `/wechatbot/status` | GET | 微信机器人状态 |

### B. 环境变量列表

| 变量 | 描述 | 默认值 |
|------|------|--------|
| `OPENCLAW_HOST` | 服务器主机 | 0.0.0.0 |
| `OPENCLAW_PORT` | 服务器端口 | 8080 |
| `OPENCLAW_DEBUG` | 调试模式 | false |
| `ZHIPU_API_KEY` | 智谱AI密钥 | - |
| `QWEN_API_KEY` | 通义千问密钥 | - |
| `WENXIN_API_KEY` | 文心一言密钥 | - |
| `DEEPSEEK_API_KEY` | DeepSeek密钥 | - |
| `WECHATBOT_ENDPOINT` | 微信机器人端点 | - |

### C. 技能命令列表

| 命令 | 描述 | 示例 |
|------|------|------|
| `/help` | 显示帮助 | `/help` |
| `/echo <msg>` | 回显消息 | `/echo 你好` |
| `/time` | 显示时间 | `/time` |
| `/status` | 系统状态 | `/status` |
| `/calc <expr>` | 计算 | `/calc 2+2` |
| `/weather <city>` | 天气 | `/weather 北京` |
| `/remind <time> <msg>` | 提醒 | `/remind 5m 开会` |
| `/note <content>` | 笔记 | `/note 重要事项` |

---

**文档版本**: 1.0.0  
**更新日期**: 2024年3月  
**作者**: OpenClaw Team
