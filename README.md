# LangChain4j Spring Boot 示例项目

这是一个基于 Spring Boot 和 LangChain4j 构建的 AI 聊天应用示例，展示了如何使用 LangChain4j 框架快速构建具有高级 AI 功能的应用程序。

## 项目概述

该项目演示了如何将 LangChain4j 与 Spring Boot 集成，实现以下核心功能：
- 流式 AI 对话
- 对话记忆管理
- 向量嵌入与检索 (RAG)
- 工具调用能力
- 多用户对话隔离

## 功能特性

### 核心功能

| 功能 | 描述 |
|------|------|
| 流式对话 | 实时流式返回 AI 响应，提升用户体验 |
| 对话记忆 | 支持单用户和多用户对话记忆管理 |
| 向量检索 | 集成 RAG 功能，可检索和利用外部知识库 |
| 工具调用 | 支持 AI 调用外部工具（如天气查询、退票功能等） |
| MCP 支持 | 集成 Model Context Protocol，扩展模型能力 |

### 高级特性

- **分层对话管理**：支持不同类型的对话上下文配置
- **动态工具注册**：可灵活添加和管理 AI 可用的工具
- **可配置的向量存储**：支持自定义向量存储实现
- **响应式编程**：基于 WebFlux 实现响应式 API

## 技术栈

- **框架**：Spring Boot 3.5.9
- **语言**：Java 17
- **AI 框架**：LangChain4j 1.9.1
- **向量存储**：内存向量存储（可扩展）
- **Web 框架**：Spring WebFlux
- **构建工具**：Maven

## 项目结构

```
src/
├── main/
│   ├── java/com/fickle/langchanin4j/
│   │   ├── config/          # AI 配置类
│   │   │   ├── AiConfig.java                 # 核心 AI 配置
│   │   │   └── PersistentChatMemoryStore.java # 对话记忆存储接口
│   │   ├── controller/      # API 控制器
│   │   │   └── ChatController.java           # 聊天接口控制器
│   │   ├── service/         # 业务服务
│   │   │   ├── EmbeddingService.java         # 向量嵌入服务
│   │   │   └── ToolsService.java             # AI 工具服务
│   │   └── Langchanin4jApplication.java      # 应用入口
│   └── resources/
│       ├── rag/             # RAG 资源文件
│       │   └── test.txt
│       └── application.yaml # 应用配置
└── test/                    # 测试代码
```

## 快速开始

### 环境要求

- JDK 17 或更高版本
- Maven 3.6 或更高版本

### 配置

1. 在 `application.yaml` 中配置 AI 模型参数：

```yaml
spring:
  application:
    name: langchanin4j
langchain4j:
  community:
    dashscope:
      streaming-chat-model:
        api-key: "your-api-key"
        model-name: "qwen-max"
      embedding-model:
        api-key: "your-api-key"
        # model默认 text-embedding-v3
```

### 运行项目

```bash
# 编译并运行项目
mvn spring-boot:run
```

## API 文档

### 对话接口

#### 1. 基础流式对话

```http
GET /ai/stream?message=你好
```

**响应格式**：`text/stream;charset=UTF-8`

**功能**：无记忆的基础流式对话

#### 2. 带记忆的对话

```http
GET /ai/memory/chat?message=你好
```

**响应格式**：`text/plain;charset=UTF-8`

**功能**：带上下文记忆的对话

#### 3. 带记忆的流式对话

```http
GET /ai/memory/streamChat?message=你好
```

**响应格式**：`text/stream;charset=UTF-8`

**功能**：带上下文记忆的流式对话

#### 4. 基于用户ID的对话

```http
GET /ai/memoryId/chat?message=你好&userId=123
```

**响应格式**：`text/plain;charset=UTF-8`

**功能**：基于用户ID的隔离对话，不同用户有独立的对话记忆

#### 5. 基于用户ID的流式对话

```http
GET /ai/memoryId/streamChat?message=你好&userId=123
```

**响应格式**：`text/stream;charset=UTF-8`

**功能**：基于用户ID的隔离流式对话

## 核心组件说明

### 1. AiConfig

核心配置类，定义了多种对话助手配置：

- **Assistant**：基础对话助手
- **AssistantUnique**：支持用户ID隔离的对话助手
- **assistantUniqueStoreFunctionCallEmbedding**：完整功能的对话助手，支持工具调用和向量检索

### 2. ChatController

API 控制器，提供各种对话接口：

- 基础流式对话接口
- 带记忆的对话接口
- 基于用户ID的对话接口

### 3. EmbeddingService

向量嵌入服务，负责：

- 初始化向量存储
- 解析和嵌入本地文档
- 提供向量检索功能

### 4. ToolsService

AI 工具服务，定义了 AI 可调用的工具：

- 天气查询工具
- 退票工具

## 工作原理

```mermaid
sequenceDiagram
    participant Client as 客户端
    participant Controller as ChatController
    participant Assistant as AI助手(AiConfig)
    participant Model as 聊天模型
    participant Memory as 对话记忆
    participant Tools as 工具服务
    participant Embedding as 向量检索
    
    Client->>Controller: 请求对话(/ai/streamChat)
    Controller->>Assistant: 调用AI助手
    Assistant->>Memory: 获取对话历史
    Assistant->>Embedding: 检索相关知识
    Assistant->>Model: 发送完整请求
    Model->>Tools: 调用外部工具(如有需要)
    Tools-->>Model: 返回工具结果
    Model-->>Assistant: 生成响应
    Assistant-->>Memory: 更新对话记忆
    Assistant-->>Controller: 流式返回响应
    Controller-->>Client: 流式推送结果
```

## 扩展与定制

### 添加新工具

在 `ToolsService` 类中添加新的工具方法，使用 `@Tool` 注解标记：

```java
@Tool("查询航班信息")
public String getFlightInfo(@P("航班号") String flightNumber) {
    // 实现航班信息查询逻辑
    return "航班信息...";
}
```

### 自定义向量存储

实现 `EmbeddingStore` 接口，替换默认的内存存储：

```java
@Component
public class CustomEmbeddingStore implements EmbeddingStore<TextSegment> {
    // 实现向量存储逻辑
}
```

### 实现对话持久化

完善 `PersistentChatMemoryStore` 类，实现对话记忆的持久化存储：

```java
@Override
public List<ChatMessage> getMessages(Object memoryId) {
    // 从数据库或缓存中获取对话历史
    return messageRepository.findByMemoryId(memoryId.toString());
}

@Override
public void updateMessages(Object memoryId, List<ChatMessage> messages) {
    // 将对话历史保存到数据库或缓存
    messageRepository.saveAll(messages.stream()
            .map(msg -> new Message(memoryId.toString(), msg))
            .collect(Collectors.toList()));
}
```

## 测试用例

以下是一些测试用例，展示了如何使用不同的 API 接口：

| 测试场景 | API | 请求参数 | 预期结果 |
|---------|-----|---------|---------|
| 基础对话 | /ai/stream | message=你好 | 返回问候语，无上下文记忆 |
| 带记忆对话 | /ai/memory/chat | message=你好 | 返回问候语，建立对话记忆 |
| 上下文对话 | /ai/memory/chat | message=我叫张三 | AI 会记住用户名字 |
| 多用户对话 | /ai/memoryId/chat | message=你好&userId=123 | 为用户123建立独立对话 |
| 多用户隔离 | /ai/memoryId/chat | message=你好&userId=456 | 为用户456建立独立对话，与用户123隔离 |
| 流式记忆对话 | /ai/memory/streamChat | message=介绍一下你自己 | 流式返回AI介绍，同时建立对话记忆 |
| 知识库查询 | /ai/memoryId/streamChat | message=如何取消航班&userId=123 | AI会检索知识库并返回取消航班的信息 |
| 工具调用 | /ai/memoryId/streamChat | message=查询北京天气&userId=123 | AI会调用天气查询工具并返回结果 |
| 复杂对话 | /ai/memoryId/streamChat | message=我想退票，我的航班号是CA1234&userId=123 | AI会调用退票工具处理请求 |
| 连续对话 | /ai/memoryId/streamChat | message=再帮我查一下上海天气&userId=123 | AI会记住用户之前的对话，并调用天气工具 |

## 性能优化建议

1. **向量存储优化**：生产环境建议使用专业的向量数据库（如 Pinecone、Milvus 等）
2. **对话记忆管理**：实现基于时间或大小的记忆清理策略
3. **异步处理**：使用异步方法处理耗时的 AI 请求
4. **缓存策略**：对频繁访问的知识库内容进行缓存
5. **限流保护**：添加 API 限流机制，防止过度请求

## 依赖说明

主要依赖版本：

```xml
<properties>
    <java.version>17</java.version>
    <langchain4j.community.version>1.9.1-beta17</langchain4j.community.version>
    <langchain4j.version>1.9.1</langchain4j.version>
    <z.ai.version>0.3.2</z.ai.version>
</properties>
```

## 许可证

本项目采用 MIT 许可证。

## 贡献

欢迎提交 Issue 和 Pull Request！

## 联系方式

如有问题或建议，请通过以下方式联系：

- 项目维护者：fickle
- 邮箱：[842155114@qq.com]

## 致谢

- [LangChain4j](https://github.com/langchain4j/langchain4j) - AI 应用开发框架
- [Spring Boot](https://spring.io/projects/spring-boot) - Java 开发框架
- [DashScope](https://help.aliyun.com/product/1011308.html) - 阿里云大模型服务

---

**注意**：本项目仅作为学习和演示用途，生产环境使用时请确保遵守相关服务提供商的条款和条件。