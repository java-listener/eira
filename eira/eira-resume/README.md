# eira-resume 简历模块

简历上传、解析、向量化和语义搜索。

**端口**: 8081

## 核心功能

### 1. 简历上传

```
POST /api/resume/upload
```

**流程**:
1. 接收简历文件 (PDF/Word)
2. DocumentParserService 解析文档提取文本
3. ResumeParsingAI 调用 DeepSeek 提取结构化信息
4. 上传到阿里云 OSS
5. 保存到 MySQL 数据库
6. EmbeddingService 将简历文本向量化存储到 Redis

### 2. 语义搜索

```
GET /api/resume/search?keyword=找个懂Java的研究生
```

**流程**:
1. 将用户查询向量化
2. Redis 向量检索（余弦相似度）
3. 返回匹配的候选人列表

## API 接口

| 接口 | 方法 | 说明 |
|------|------|------|
| `/api/resume/upload` | POST | 上传简历 |
| `/api/resume/search` | GET | 语义搜索 |
| `/api/resume/{id}` | GET | 获取简历详情 |
| `/api/resume/{id}/status` | PUT | 更新状态 |
| `/api/resume/{id}` | DELETE | 删除简历 |

## 核心服务

| 服务 | 说明 |
|------|------|
| `ResumeService` | 简历处理服务 |
| `EmbeddingService` | 向量化服务 |
| `DocumentParserService` | 文档解析服务（PDF/DOC/DOCX） |

## 支持的文件格式

- PDF (.pdf)
- Word (.doc, .docx)
