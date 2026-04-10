# eira-action 行动模块

意图识别和自动工具调用。

## 核心功能

### 1. 意图识别

自动识别用户输入的意图（安排面试、发送邮件等）。

### 2. 自动工具调用

根据识别到的意图，自动调用相应的工具执行操作。

## API 接口

| 接口 | 方法 | 说明 |
|------|------|------|
| `/api/action/execute` | POST | 执行指令（自动意图识别） |
| `/api/action/chat` | POST | 对话 |
| `/api/action/schedule` | POST | 安排面试 |
| `/api/action/send-offer` | POST | 发送 Offer |
| `/api/action/send-rejection` | POST | 发送拒绝邮件 |

## 使用示例

```
用户: "帮我安排李四明天下午3点面试"
↓
ActionAgent 识别意图 (bookInterview tool)
↓
ScheduleTools.bookInterview() 执行
↓
创建 interview 记录
↓
更新 candidate 状态为 INTERVIEWING
↓
EmailTools 发送面试邀请邮件
```

## 核心服务

| 服务 | 说明 |
|------|------|
| `ActionService` | 执行服务 |
