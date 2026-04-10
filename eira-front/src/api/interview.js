import axios from 'axios'

const apiClient = axios.create({
  baseURL: '/api/interview',
  timeout: 0  // 不限制超时时间
})

// AI 面试对话
export const chat = (candidateId, message) => {
  console.log('chat called:', { candidateId, message })
  return apiClient.post(`/chat?candidateId=${candidateId}`, { message })
}

// AI 面试对话 - 流式（SSE）
export const chatStream = (candidateId, message) => {
  console.log('chatStream called:', { candidateId, message })

  // 使用 fetch 实现流式读取
  const url = `/api/interview/chat/stream?candidateId=${candidateId}`
  return fetch(url, {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
      'Accept': 'text/event-stream'
    },
    body: JSON.stringify({ message })
  })
}

// 生成面试题
export const generateQuestions = (candidateId) => {
  console.log('generateQuestions called:', { candidateId })
  return apiClient.post(`/generate?candidateId=${candidateId}`)
}

// 分析候选人优缺点
export const analyzeProsCons = (candidateId, interviewNotes) => {
  return apiClient.post(`/pros-cons?candidateId=${candidateId}`, { interviewNotes: interviewNotes || '' })
}

export default {
  chat,
  chatStream,
  generateQuestions,
  analyzeProsCons
}
