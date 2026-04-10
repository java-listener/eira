# eira-interview 面试模块

面试题生成、AI 对话辅助、面试记录管理。

## 核心功能

### 1. 面试题生成

```
POST /api/interview/generate
```

基于候选人简历，动态生成针对性的面试题目。

### 2. AI 对话辅助

```
POST /api/interview/chat
POST /api/interview/chat/stream
```

基于简历内容和对话历史，提供 AI 辅助面试支持。

### 3. 面试安排

```
POST /api/interview/schedule
```

创建和管理面试记录。

## API 接口

| 接口 | 方法 | 说明 |
|------|------|------|
| `/api/interview/generate` | POST | 生成面试题 |
| `/api/interview/chat` | POST | AI 对话 |
| `/api/interview/chat/stream` | POST | 流式对话 |
| `/api/interview/schedule` | POST | 安排面试 |

## 核心服务

| 服务 | 说明 |
|------|------|
| `InterviewService` | 面试管理服务 |
| `InterviewChatService` | 面试对话服务 |
| `InterviewQuestionService` | 面试题生成服务 |

## 技术特点

- 使用 @SystemMessage 和 @UserMessage 注解构建 Prompt Templates
- Redis ChatMemory 维护对话上下文
- 支持流式响应 (SSE)
