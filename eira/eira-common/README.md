# eira-common 公共模块

存放所有模块共享的代码。

## 模块结构

```
eira-common/
├── base/
│   ├── BaseController.java      # REST 控制器基类
│   └── BaseEntity.java          # MyBatis-Plus 实体基类
├── constants/
│   └── RedisKeys.java          # Redis Key 常量
├── enums/
│   ├── CandidateStatus.java     # 候选人状态枚举
│   ├── InterviewStatus.java     # 面试状态枚举
│   └── InterviewType.java      # 面试类型枚举
└── dto/
    ├── candidate/               # 候选人相关 DTO
    ├── interview/               # 面试相关 DTO
    ├── knowledge/               # 知识库相关 DTO
    ├── action/                  # 行动相关 DTO
    └── common/                  # 通用 DTO
```

## 枚举说明

### CandidateStatus（候选人状态）
- `NEW` - 新简历
- `INTERVIEWING` - 面试中
- `HIRED` - 已录用
- `REJECTED` - 已拒绝

### InterviewStatus（面试状态）
- `SCHEDULED` - 已安排
- `COMPLETED` - 已完成
- `CANCELLED` - 已取消
- `OFFERED` - 已发 Offer

### InterviewType（面试类型）
- `TECH` - 技术面试
- `HR` - HR 面试
- `FINAL` - 终面

## 公共 DTO

| DTO | 说明 |
|-----|------|
| `ApiResponse` | 统一 API 响应格式 |
| `PageDTO` | 分页查询响应 |
| `ChatMessageDTO` | 聊天消息格式 |
