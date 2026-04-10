# eira-infrastructure 基础设施模块

数据库、AI 配置、Redis、OSS 等基础设施。

## 核心配置

### AI 配置 (AiConfig.java)

```java
// OllamaChatModel - 对话模型 (qwen2.5:7b)
// OllamaEmbeddingModel - 向量化模型 (Qwen3-Embedding)
```

### Redis 配置 (RedisConfig.java)

### OSS 配置 (OssConfig.java)

## 核心组件

### RecruitmentAgent

招聘 Agent 接口，提供对话能力。

### RedisChatMemory

Redis 会话记忆管理，支持多轮对话。

## 工具类

### ScheduleTools（日程安排工具）

| 工具 | 说明 |
|------|------|
| `bookInterview` | 安排面试 |
| `cancelInterview` | 取消面试 |
| `getInterviewHistory` | 获取面试历史 |

### EmailTools（邮件工具）

| 工具 | 说明 |
|------|------|
| `sendOfferEmail` | 发送 Offer 邮件 |
| `sendRejectionEmail` | 发送拒绝邮件 |
| `sendInterviewInvitationEmail` | 发送面试邀请邮件 |

### ResumeSearchTools（简历搜索工具）

| 工具 | 说明 |
|------|------|
| `semanticSearchResume` | 向量语义搜索简历（支持自然语言查询） |
| `searchResumeByText` | 文本模糊搜索（按姓名、技能、学历等关键词） |
| `getResumeDetail` | 获取候选人详细信息 |

## Redis 数据库规划

| DB | 用途 | 前缀 |
|----|------|------|
| DB0 | 简历向量库 | `embedding:resume:` |
| DB1 | 面试对话记忆 | `chat:memory:` |
| DB3 | 知识库向量 | `embedding:knowledge:` |

## 实体类

| 实体 | 说明 |
|------|------|
| `Candidate` | 候选人实体 |
| `Interview` | 面试记录实体 |
