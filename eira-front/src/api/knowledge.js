import axios from 'axios'

const apiClient = axios.create({
  baseURL: '/api/knowledge',
  timeout: 0  // 不限制超时时间
})

// 上传文档到知识库
export const uploadDocument = (formData) => {
  return apiClient.post('/upload', formData, {
    headers: { 'Content-Type': 'multipart/form-data' }
  })
}

// 知识问答
export const queryKnowledge = (question) => {
  return apiClient.get('/qa', {
    params: { question }
  })
}

// 知识问答 - 流式（SSE）
export const queryKnowledgeStream = (question) => {
  return fetch(`/api/knowledge/qa/stream?question=${encodeURIComponent(question)}`, {
    method: 'GET',
    headers: {
      'Accept': 'text/event-stream'
    }
  })
}

// 获取文档列表
export const getDocumentList = () => {
  return apiClient.get('/list')
}

// 获取文档详情
export const getDocument = (id) => {
  return apiClient.get(`/${id}`)
}

// 按类型获取文档
export const getDocumentsByType = (docType) => {
  return apiClient.get(`/type/${docType}`)
}

// 删除文档
export const deleteDocument = (id) => {
  return apiClient.delete(`/${id}`)
}

export default {
  uploadDocument,
  queryKnowledge,
  queryKnowledgeStream,
  getDocumentList,
  getDocument,
  getDocumentsByType,
  deleteDocument
}
