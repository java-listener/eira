import axios from 'axios'

const apiClient = axios.create({
  baseURL: '/api/action',
  timeout: 0  // 不限制超时时间
})

// 执行指令（自动意图识别 + 工具调用）
export const execute = (message) => {
  return apiClient.post('/execute', message, {
    headers: { 'Content-Type': 'text/plain' }
  })
}

// 执行指令 - 流式（SSE）
export const executeStream = (message) => {
  return fetch('/api/action/execute/stream', {
    method: 'POST',
    headers: {
      'Content-Type': 'text/plain',
      'Accept': 'text/event-stream'
    },
    body: message
  })
}

// 对话（不涉及工具调用）
export const chat = (message) => {
  return apiClient.post('/chat', message, {
    headers: { 'Content-Type': 'text/plain' }
  })
}

// 对话 - 流式（SSE，不涉及工具调用）
export const chatStream = (message) => {
  return fetch('/api/action/chat/stream', {
    method: 'POST',
    headers: {
      'Content-Type': 'text/plain',
      'Accept': 'text/event-stream'
    },
    body: message
  })
}

// 安排面试
export const scheduleInterview = (candidateName, timeString, interviewer) => {
  return apiClient.post('/schedule', null, {
    params: { candidateName, timeString, interviewer }
  })
}

// 发送Offer邮件
export const sendOffer = (candidateName, salary) => {
  return apiClient.post('/send-offer', null, {
    params: { candidateName, salary }
  })
}

// 发送拒绝邮件
export const sendRejection = (candidateName) => {
  return apiClient.post('/send-rejection', null, {
    params: { candidateName }
  })
}

export default {
  execute,
  executeStream,
  chat,
  chatStream,
  scheduleInterview,
  sendOffer,
  sendRejection
}
