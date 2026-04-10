# eira-knowledge 知识库模块

企业知识库管理、RAG 问答、Query Routing。

**端口**: 8084

## 核心功能

### 1. 文档上传

```
POST /api/knowledge/upload
```

上传企业文档（PDF、Word 等），解析后向量化存储。

### 2. RAG 智能问答

```
GET /api/knowledge/qa
GET /api/knowledge/qa/stream
```

基于文档内容的智能问答。

### 3. Query Routing

自动识别用户查询类型：

| 类型 | 说明 |
|------|------|
| `SEARCH_CANDIDATE` | 搜索候选人 |
| `SEARCH_KNOWLEDGE` | 搜索知识库 |
| `GENERAL_CHAT` | 通用对话 |

## API 接口

| 接口 | 方法 | 说明 |
|------|------|------|
| `/api/knowledge/upload` | POST | 上传文档 |
| `/api/knowledge/qa` | GET | RAG 问答 |
| `/api/knowledge/qa/stream` | GET | 流式问答 |
| `/api/knowledge/list` | GET | 文档列表 |

## 核心服务

| 服务 | 说明 |
|------|------|
| `KnowledgeService` | 知识库服务 |
| `RagQueryService` | RAG 查询服务 |
| `QueryRouter` | 查询路由服务 |

## RAG 问答流程

```
用户提问 "入职体检报销标准"
    ↓
QueryRouter 识别为 SEARCH_KNOWLEDGE
    ↓
RagQueryService 向量检索相关文档
    ↓
构建 RAG Prompt (上下文 + 问题)
    ↓
Ollama LLM 生成答案
```

## 实体类

| 实体 | 说明 |
|------|------|
| `KnowledgeDocument` | 知识文档实体 |
