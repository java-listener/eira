<template>
  <div class="dashboard-container">
    <!-- 左侧导航 -->
    <aside class="sidebar">
      <div class="logo">
        <h2>EIRA</h2>
        <span>智能招聘系统</span>
      </div>
      <el-menu
        :default-active="activeMenu"
        class="sidebar-menu"
        @select="handleMenuSelect"
      >
        <el-menu-item index="dashboard">
          <el-icon><DataBoard /></el-icon>
          <span>招聘工作台</span>
        </el-menu-item>
        <el-menu-item index="candidates">
          <el-icon><User /></el-icon>
          <span>人才智库</span>
        </el-menu-item>
        <el-menu-item index="knowledge">
          <el-icon><Document /></el-icon>
          <span>企业知识库</span>
        </el-menu-item>
      </el-menu>
    </aside>

    <!-- 主内容区 -->
    <main class="main-content">
      <!-- 顶部统计卡片 -->
      <header class="header">
        <div class="stats-cards">
          <el-card class="stat-card" shadow="hover">
            <div class="stat-content">
              <el-icon class="stat-icon pending"><Document /></el-icon>
              <div class="stat-info">
                <span class="stat-value">{{ stats.pendingResumes }}</span>
                <span class="stat-label">待筛选简历</span>
              </div>
            </div>
          </el-card>
          <el-card class="stat-card" shadow="hover">
            <div class="stat-content">
              <el-icon class="stat-icon interview"><Calendar /></el-icon>
              <div class="stat-info">
                <span class="stat-value">{{ stats.todayInterviews }}</span>
                <span class="stat-label">今日面试</span>
              </div>
            </div>
          </el-card>
          <el-card class="stat-card" shadow="hover">
            <div class="stat-content">
              <el-icon class="stat-icon processed"><SuccessFilled /></el-icon>
              <div class="stat-info">
                <span class="stat-value">{{ stats.processedToday }}</span>
                <span class="stat-label">今日处理</span>
              </div>
            </div>
          </el-card>
        </div>
      </header>

      <!-- 文件上传区域 -->
      <section class="upload-section">
        <el-card class="upload-card">
          <template #header>
            <div class="card-header">
              <span>简历上传</span>
              <el-button type="primary" @click="triggerUpload">
                <el-icon><Upload /></el-icon>
                选择文件
              </el-button>
            </div>
          </template>

          <el-upload
            ref="uploadRef"
            class="resume-uploader"
            drag
            :auto-upload="false"
            :on-change="handleFileChange"
            :on-remove="handleFileRemove"
            :file-list="fileList"
            multiple
            accept=".pdf,.doc,.docx,.txt"
          >
            <el-icon class="upload-icon"><UploadFilled /></el-icon>
            <div class="upload-text">
              <span>拖拽简历文件到此处</span>
              <span class="upload-hint">或点击选择文件，支持 PDF、Word、TXT 格式</span>
            </div>
          </el-upload>

          <div class="upload-actions">
            <el-button type="success" :loading="uploading" @click="submitUpload">
              开始解析
            </el-button>
            <el-button @click="clearFiles">清空</el-button>
          </div>
        </el-card>
      </section>

      <!-- 解析状态列表 -->
      <section class="status-section">
        <el-card class="status-card">
          <template #header>
            <div class="card-header">
              <span>解析状态</span>
              <el-tag type="info">{{ uploadQueue.length }} 个文件</el-tag>
            </div>
          </template>

          <el-table :data="uploadQueue" style="width: 100%" v-loading="processing">
            <el-table-column prop="fileName" label="文件名" min-width="150" />
            <el-table-column prop="candidateName" label="候选人" min-width="100">
              <template #default="{ row }">
                <span v-if="row.candidateName">{{ row.candidateName }}</span>
                <span v-else>-</span>
              </template>
            </el-table-column>
            <el-table-column prop="status" label="状态" width="100">
              <template #default="{ row }">
                <el-tag :type="getStatusType(row.status)">
                  {{ getStatusText(row.status) }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="progress" label="进度" width="200">
              <template #default="{ row }">
                <el-progress
                  v-if="row.status === 'parsing'"
                  :percentage="row.progress || 0"
                  :stroke-width="8"
                />
                <span v-else>-</span>
              </template>
            </el-table-column>
            <el-table-column prop="message" label="信息" min-width="150" />
            <el-table-column label="操作" width="100" fixed="right">
              <template #default="{ row }">
                <el-button
                  v-if="row.status === 'done'"
                  type="primary"
                  size="small"
                  @click="viewDetail(row)"
                >
                  查看
                </el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-card>
      </section>
    </main>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { uploadResume, getResumeList } from '@/api/resume'

const router = useRouter()
const uploadRef = ref()
const fileList = ref([])
const uploading = ref(false)
const processing = ref(false)

const activeMenu = ref('dashboard')

const stats = reactive({
  pendingResumes: 0,
  todayInterviews: 0,
  processedToday: 0
})

const uploadQueue = ref([])

const triggerUpload = () => {
  // 触发文件选择
}

const handleFileChange = (file, files) => {
  fileList.value = files
}

const handleFileRemove = (file, files) => {
  fileList.value = files
}

const clearFiles = () => {
  fileList.value = []
  uploadQueue.value = []
}

const submitUpload = async () => {
  if (fileList.value.length === 0) {
    ElMessage.warning('请先选择文件')
    return
  }

  uploading.value = true
  processing.value = true

  for (const file of fileList.value) {
    const queueItem = {
      fileName: file.name,
      status: 'pending',
      progress: 0,
      message: '等待中...',
      rawFile: file.raw
    }
    uploadQueue.value.push(queueItem)
  }

  for (let i = 0; i < uploadQueue.value.length; i++) {
    const item = uploadQueue.value[i]
    item.status = 'parsing'
    item.message = '解析中...'

    const formData = new FormData()
    formData.append('file', item.rawFile)

    try {
      const response = await uploadResume(formData)
      item.status = 'done'
      item.message = response.data?.message || '已结构化入库'
      item.candidateName = response.data?.candidateName || ''
      item.candidateId = response.data?.candidateId
    } catch (error) {
      item.status = 'error'
      // 显示更详细的错误信息
      if (error.response) {
        item.message = `服务器错误 (${error.response.status}): ${error.response.data?.message || error.message}`
      } else if (error.request) {
        item.message = '无法连接到后端服务，请检查后端是否启动'
      } else {
        item.message = error.message || '解析失败'
      }
    }
  }

  uploading.value = false
  processing.value = false
}

const getStatusType = (status) => {
  const types = {
    pending: 'info',
    parsing: 'warning',
    done: 'success',
    error: 'danger'
  }
  return types[status] || 'info'
}

const getStatusText = (status) => {
  const texts = {
    pending: '等待中',
    parsing: '解析中...',
    done: '已结构化入库',
    error: '解析失败'
  }
  return texts[status] || status
}

const viewDetail = (row) => {
  if (row.candidateId) {
    router.push(`/candidate/${row.candidateId}`)
  }
}

const handleMenuSelect = (index) => {
  if (index === 'dashboard') {
    router.push('/dashboard')
  } else if (index === 'candidates') {
    router.push('/candidates')
  } else if (index === 'knowledge') {
    router.push('/knowledge')
  }
}

const loadStats = async () => {
  try {
    const response = await getResumeList({ page: 1, pageSize: 1000 })
    const data = response.data.data || []
    // 状态: NEW=待筛选, INTERVIEWING=面试中, HIRED=已入职, REJECTED=已拒绝
    stats.pendingResumes = data.filter(r => r.status === 'NEW').length
    stats.processedToday = data.filter(r => r.status === 'INTERVIEWING' || r.status === 'HIRED' || r.status === 'REJECTED').length
    stats.todayInterviews = data.filter(r => r.status === 'INTERVIEWING').length
  } catch (error) {
    console.error('加载统计失败:', error)
  }
}

onMounted(() => {
  loadStats()
})
</script>

<style scoped>
.dashboard-container {
  display: flex;
  height: 100vh;
  background-color: #f5f7fa;
}

.sidebar {
  width: 240px;
  background-color: #304156;
  color: #fff;
}

.logo {
  padding: 20px;
  text-align: center;
  border-bottom: 1px solid #3d4a5c;
}

.logo h2 {
  margin: 0;
  font-size: 24px;
  color: #409eff;
}

.logo span {
  font-size: 12px;
  color: #8a97b0;
}

.sidebar-menu {
  border-right: none;
  background-color: #304156;
}

.sidebar-menu :deep(.el-menu-item) {
  color: #bfcbd9;
}

.sidebar-menu :deep(.el-menu-item:hover),
.sidebar-menu :deep(.el-menu-item.is-active) {
  background-color: #263445;
  color: #409eff;
}

.main-content {
  flex: 1;
  padding: 20px;
  overflow-y: auto;
}

.header {
  margin-bottom: 20px;
}

.stats-cards {
  display: flex;
  gap: 20px;
}

.stat-card {
  flex: 1;
}

.stat-content {
  display: flex;
  align-items: center;
  gap: 15px;
}

.stat-icon {
  font-size: 40px;
}

.stat-icon.pending {
  color: #e6a23c;
}

.stat-icon.interview {
  color: #409eff;
}

.stat-icon.processed {
  color: #67c23a;
}

.stat-info {
  display: flex;
  flex-direction: column;
}

.stat-value {
  font-size: 28px;
  font-weight: bold;
  color: #303133;
}

.stat-label {
  font-size: 14px;
  color: #909399;
}

.upload-section {
  margin-bottom: 20px;
}

.upload-card {
  border-radius: 8px;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.resume-uploader {
  width: 100%;
}

.resume-uploader :deep(.el-upload-dragger) {
  width: 100%;
  height: 200px;
  display: flex;
  flex-direction: column;
  justify-content: center;
  align-items: center;
}

.upload-icon {
  font-size: 60px;
  color: #c0c4cc;
  margin-bottom: 15px;
}

.upload-text {
  text-align: center;
}

.upload-text span {
  font-size: 16px;
  color: #606266;
}

.upload-hint {
  font-size: 12px !important;
  color: #909399 !important;
  margin-top: 5px;
}

.upload-actions {
  margin-top: 20px;
  text-align: center;
}

.status-section {
  margin-bottom: 20px;
}

.status-card {
  border-radius: 8px;
}
</style>
