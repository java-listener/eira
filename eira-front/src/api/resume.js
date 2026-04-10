import axios from 'axios'

const apiClient = axios.create({
  baseURL: '/api',
  timeout: 0  // 不限制超时时间
})

// 简历上传
export const uploadResume = (formData) => {
  return apiClient.post('/resume/upload', formData, {
    headers: { 'Content-Type': 'multipart/form-data' }
  })
}

// 获取简历列表
export const getResumeList = (params) => {
  return apiClient.get('/resume/list', { params })
}

// 获取简历详情
export const getResumeDetail = (id) => {
  return apiClient.get(`/resume/${id}`)
}

// 简历搜索 (GET /api/resume/search?query=xxx)
export const searchResumes = (query, topK = 10) => {
  return apiClient.get('/resume/search', {
    params: { query, topK }
  })
}

// 语义匹配搜索 (同 searchResumes)
export const semanticSearch = (query, topK = 10) => {
  return apiClient.get('/resume/search', {
    params: { query, topK }
  })
}

// 删除简历
export const deleteResume = (id) => {
  return apiClient.delete(`/resume/${id}`)
}

// 更新候选人状态
export const updateCandidateStatus = (id, status) => {
  return apiClient.put(`/resume/${id}/status`, null, {
    params: { status }
  })
}

export default {
  uploadResume,
  getResumeList,
  getResumeDetail,
  searchResumes,
  semanticSearch,
  deleteResume,
  updateCandidateStatus
}
