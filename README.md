# EIRA - 智能招聘系统

基于 AI 的智能招聘助手，融合 RAG 检索、Agent 工具调用、LLM 对话等能力。

## 项目结构

```
eira/
├── eira-common/          # 公共模块（枚举、DTO、基类）
├── eira-infrastructure/   # 基础设施（数据库、Redis、AI配置）
├── eira-resume/          # 简历模块（解析、上传、语义搜索）
├── eira-interview/        # 面试模块（AI对话、工具调用）
├── eira-action/           # 行动模块（意图识别、自动工具调用）
├── eira-knowledge/        # 知识库模块（RAG问答、文档管理）
└── eira-front/           # Vue3 前端
```

## 功能模块

### 模块一：简历管理
- 简历上传与解析（PDF、Word、TXT）
- AI 结构化信息提取
- **语义搜索简历**（基于向量检索）

### 模块二：面试 Copilot
- **动态生成面试题**（基于简历内容）
- **沉浸式辅助对话**（Chat Memory）
- 自动安排面试（Function Calling）

### 模块三：Action Core
- **意图识别与工具调用**（自动识别用户意图并执行相应操作）
- **简历语义搜索**（向量检索 + 文本搜索）
- **自动发送 Offer 邮件**
- **自动发送拒绝邮件**
- **面试邀请邮件**
- **自动安排面试**

### 模块四：企业知识库
- 文档上传与管理
- **RAG 智能问答**
- Query Routing（查人/查文档自动路由）

## 快速启动

### 1. 环境要求

- JDK 21+
- Maven 3.8+
- Node.js 18+
- MySQL 8.0+
- Redis 7.0+
- Ollama（向量模型服务）
- DeepSeek API Key

### 2. 数据库初始化

```sql
-- 创建数据库
CREATE DATABASE IF NOT EXISTS eira DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

-- 候选人表
CREATE TABLE IF NOT EXISTS candidates (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  name VARCHAR(100) COMMENT '姓名',
  phone VARCHAR(20) COMMENT '手机号',
  email VARCHAR(100) COMMENT '邮箱',
  skills VARCHAR(500) COMMENT '核心技能',
  education VARCHAR(50) COMMENT '学历',
  experience_years INT COMMENT '工作年限',
  raw_resume_text TEXT COMMENT '原始简历文本',
  resume_file_path VARCHAR(500) COMMENT '简历文件路径',
  resume_interview_questions TEXT COMMENT 'AI生成的面试题',
  resume_ai_analysis TEXT COMMENT 'AI分析优缺点',
  status VARCHAR(20) DEFAULT 'NEW' COMMENT '状态：NEW/INTERVIEWING/HIRED/REJECTED',
  created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted TINYINT DEFAULT 0,
  INDEX idx_name (name),
  INDEX idx_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='候选人表';

-- 面试记录表
CREATE TABLE IF NOT EXISTS interviews (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  candidate_id BIGINT NOT NULL COMMENT '候选人ID',
  interview_time DATETIME COMMENT '面试时间',
  interviewer_name VARCHAR(100) COMMENT '面试官姓名',
  interview_type VARCHAR(20) COMMENT '面试类型：TECH/HR/FINAL',
  interview_notes TEXT COMMENT '面试记录',
  ai_suggestions TEXT COMMENT 'AI评估建议',
  offer_salary VARCHAR(50) COMMENT 'Offer薪资',
  offer_sent TINYINT DEFAULT 0 COMMENT '是否已发送Offer',
  status VARCHAR(20) DEFAULT 'SCHEDULED' COMMENT '状态：SCHEDULED/COMPLETED/CANCELLED/OFFERED',
  created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted TINYINT DEFAULT 0,
  INDEX idx_candidate (candidate_id),
  INDEX idx_interview_time (interview_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='面试记录表';
```

### 3. 配置修改

修改各模块 `application.yml` 中的数据库和 Redis 配置：

```yaml
spring:
  datasource:
    druid:
      url: jdbc:mysql://localhost:3306/eira?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai
      username: root
      password: 你的密码

  data:
    redis:
      host: 你的Redis地址
      port: 6379
```

### 4. 配置 DeepSeek

在 `application.yml` 中配置 DeepSeek API：

```yaml
deepseek:
  api-key: your-api-key
  base-url: https://api.deepseek.com
  model: deepseek-chat
  timeout: 30s
```

### 5. 启动 Ollama（仅向量模型）

```bash
# 安装 Ollama
# 下载向量模型
ollama pull hf.co/Qwen/Qwen3-Embedding-0.6B-GGUF:latest

# 验证
ollama list
```

### 6. 启动后端服务

```bash
cd D:\面试\练手项目\eira

# 编译
mvn clean compile -DskipTests

# 启动各模块（需要分别在不同终端）
# 终端1：简历模块 (端口 8081)
mvn spring-boot:run -pl eira-resume

# 终端2：面试模块 (端口 8082)
mvn spring-boot:run -pl eira-interview

# 终端3：行动模块 (端口 8083)
mvn spring-boot:run -pl eira-action

# 终端4：知识库模块 (端口 8084)
mvn spring-boot:run -pl eira-knowledge
```

> **注意**：eira-infrastructure 不需要单独启动，它是其他模块的依赖。

### 7. 启动前端

```bash
cd D:\面试\eira-front
npm install
npm run dev
```

访问 http://localhost:5173

## 使用 Prompt 列表

### 1. 简历结构化提取 Prompt

```java
@SystemMessage("你是一个专业的简历解析助手，擅长从简历文本中提取关键信息...")
@UserMessage("请从以下简历内容中提取结构化信息，返回 JSON 格式：\n" +
    "{\n" +
    "  \"name\": \"姓名\",\n" +
    "  \"phone\": \"手机号\",\n" +
    "  \"email\": \"邮箱\",\n" +
    "  \"education\": \"学历\",\n" +
    "  \"experienceYears\": 工作年限数字,\n" +
    "  \"skills\": \"核心技能（用逗号分隔）\"\n" +
    "}\n\n简历内容：\n{{resumeText}}")
```

### 2. 面试题生成 Prompt

```java
@SystemMessage("你是一位专业的技术面试官，负责根据候选人简历生成针对性的面试题。")
@UserMessage("【候选人简历】\n{{resumeText}}\n请根据以上简历内容，生成针对性的面试题。")
```

### 3. 面试对话 Prompt

```
【候选人简历摘要】
{resumeText}

【面试对话历史】
{history}

面试官：{userMessage}
AI助手（技术顾问）：
```

### 4. RAG 问答 Prompt

```java
String.format("""
    你是一个专业的企业知识助手。请根据以下上下文内容回答用户的问题。

    要求：
    1. 如果上下文中包含相关信息，请基于上下文进行回答
    2. 如果上下文中没有相关信息，请说明"我没有找到相关的信息"
    3. 回答要准确、简洁、有条理

    %s

    用户问题：%s

    回答：
    """, context, question);
```

### 5. Query Routing Prompt

```java
String prompt = String.format("""
    请判断以下用户查询属于哪种类型，只能返回选项编号（1、2 或 3）：

    1. SEARCH_CANDIDATE - 当用户询问候选人、简历、人才、面试等相关内容
    2. SEARCH_KNOWLEDGE - 当用户询问公司政策、流程、制度、手册、福利等知识库相关内容
    3. GENERAL_CHAT - 当用户进行普通对话、问候、闲聊或不涉及上述两类的问题

    用户查询：%s

    请只返回选项编号（1、2 或 3），不要返回其他内容。
    """, query);
```

### 6. 优缺点分析 Prompt

```java
@SystemMessage("你是一位专业的人力资源分析师，负责分析候选人的优劣势。")
@UserMessage("【简历内容】\n%s\n【面试记录】（可选）\n%s\n请分析该候选人的优缺点。")
```

## 使用 Tools 列表

### 1. ScheduleTools（日程安排工具）

| 工具方法 | 描述 | 参数 |
|---------|------|------|
| `bookInterview` | 安排面试、创建面试记录、更新候选人状态、自动发送邀请邮件 | candidateName, timeString, interviewer, interviewType |
| `cancelInterview` | 取消已安排的面试 | candidateName |
| `getInterviewHistory` | 查询候选人的面试历史 | candidateName |

### 2. EmailTools（邮件发送工具）

| 工具方法 | 描述 | 参数 |
|---------|------|------|
| `sendOfferEmail` | 发送Offer邮件，更新候选人状态为【已入职】 | candidateName, salary |
| `sendRejectionEmail` | 发送拒绝邮件，更新候选人状态为【已拒绝】 | candidateName |
| `sendInterviewInvitationEmail` | 发送面试邀请邮件 | candidateName, interviewTime |
| `previewInterviewInvitationEmail` | 生成面试邀请邮件内容预览 | candidateName, interviewTime |
| `previewEmail` | 生成邮件内容预览 | candidateName, salary, emailType |

### 3. ResumeExtractor（简历信息提取工具）

| 工具方法 | 描述 | 参数 |
|---------|------|------|
| `extractCandidateInfo` | 从简历文本中提取候选人完整信息 | memoryId, resumeText |
| `extractName` | 提取简历中的姓名 | resumeText |
| `extractPhone` | 提取简历中的手机号码 | resumeText |
| `extractEmail` | 提取简历中的电子邮箱地址 | resumeText |
| `extractExperienceYears` | 提取工作年限（返回数字） | resumeText |
| `extractEducation` | 提取最高学历 | resumeText |
| `extractSkills` | 提取核心技能列表 | resumeText |

### 4. ResumeSearchTools（简历搜索工具）

| 工具方法 | 描述 | 参数 |
|---------|------|------|
| `searchResume` | 智能搜索简历（返回格式化文本） | query |
| `searchResumeJson` | 智能搜索简历（返回结构化JSON） | query |
| `getResumeDetail` | 获取候选人详细信息 | candidateName |

**智能搜索特性**：
- **意图分析**：使用 DeepSeek 分析搜索意图（关键词/向量/混合）
- **混合搜索**：结合向量语义搜索 + 关键词搜索
- **智能推荐**：当结果为空或质量不佳时，自动从原始简历内容中智能匹配推荐

## 演示功能说明

### 演示一：语义搜索简历

**场景**：用户输入自然语言描述，系统返回匹配的候选人列表。

**步骤**：
1. 进入"人才智库"页面
2. 输入搜索条件，如："找一个懂 Java 和 AI 的研究生"
3. 系统进行向量检索，返回匹配度最高的候选人
4. 点击候选人卡片，查看详细信息

**技术实现**：
- 用户输入 → 向量化 → Redis 向量检索 → 返回匹配结果
- 支持按匹配度排序

### 演示二：对话中自动触发工具（安排面试）

**场景**：用户与 AI 对话过程中，AI 自动识别意图并调用工具。

**步骤**：
1. 进入候选人详情页
2. 在对话框输入："帮我安排明天下午3点面试"
3. AI 识别为"安排面试"意图
4. AI 自动调用 `bookInterview` 工具
5. 系统创建面试记录并发送邀请邮件

**技术实现**：
- LangChain4j @Tool 注解
- Function Calling 机制
- 自动邮件发送

### 演示三：RAG 知识问答

**步骤**：
1. 进入"企业知识库"页面
2. 上传员工手册等文档
3. 在问答区域输入："入职体检报销标准是什么？"
4. 系统检索相关文档片段
5. AI 基于文档内容生成答案

## Redis 数据库规划

| DB | 用途 | 前缀 |
|----|------|------|
| DB0 | 简历向量库 | `embedding:resume:` |
| DB1 | 面试对话记忆 | `chat:memory:` |
| DB3 | 知识库向量 | `embedding:knowledge:` |

## API 接口

### 简历模块 (port 8081)
- `POST /api/resume/upload` - 上传简历
- `GET /api/resume/search` - 语义搜索
- `GET /api/resume/{id}` - 获取详情

### 面试模块 (port 8082)
- `POST /api/interview/generate` - 生成面试题
- `POST /api/interview/chat` - AI 对话
- `POST /api/interview/chat/stream` - 流式对话
- `POST /api/interview/schedule` - 安排面试

### 行动模块 (port 8083)
- `POST /api/action/execute` - 执行指令（自动意图识别）
- `POST /api/action/chat` - 对话
- `POST /api/action/schedule` - 安排面试
- `POST /api/action/send-offer` - 发送 Offer
- `POST /api/action/send-rejection` - 发送拒绝邮件

### 知识库模块 (port 8084)
- `POST /api/knowledge/upload` - 上传文档
- `GET /api/knowledge/qa` - RAG 问答
- `GET /api/knowledge/list` - 文档列表

## 技术栈

| 类别 | 技术 |
|------|------|
| 后端框架 | Spring Boot 3.4.0 |
| ORM框架 | MyBatis-Plus 3.5.9 |
| AI框架 | LangChain4j 1.0.1-beta6 |
| LLM | DeepSeek (deepseek-chat) |
| 向量模型 | Qwen3-Embedding-0.6B-GGUF (Ollama) |
| 数据库 | MySQL 8.0 + Redis 7.0 |
| 向量存储 | Redis (RediSearch) |
| 文件存储 | 阿里云 OSS |
| 文档解析 | Apache PDFBox + Apache POI |
| 前端 | Vue 3 + Element Plus + Axios |
