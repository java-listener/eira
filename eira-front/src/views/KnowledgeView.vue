<template>
  <div class="knowledge-container">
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
      <el-tabs v-model="activeTab" class="knowledge-tabs">
        <!-- 知识问答 -->
        <el-tab-pane label="知识问答" name="qa">
          <div class="qa-section">
            <el-card class="qa-card">
              <template #header>
                <div class="card-header">
                  <span>企业知识问答</span>
                  <el-tag type="info">基于文档的智能问答</el-tag>
                </div>
              </template>

              <!-- 问答区域 -->
              <div class="chat-container" ref="chatContainer">
                <div v-if="messages.length === 0" class="empty-qa">
                  <el-icon :size="60"><ChatDotRound /></el-icon>
                  <p>输入您的问题，系统将根据已上传的文档进行回答</p>
                  <div class="example-questions">
                    <el-tag
                      v-for="(q, index) in exampleQuestions"
                      :key="index"
                      class="example-tag"
                      @click="askQuestion(q)"
                    >
                      {{ q }}
                    </el-tag>
                  </div>
                </div>

                <div v-else class="messages">
                  <div
                    v-for="(msg, index) in messages"
                    :key="index"
                    :class="['message', msg.role]"
                  >
                    <div class="message-avatar">
                      <el-avatar :size="36" :icon="msg.role === 'user' ? User : ChatDotRound" />
                    </div>
                    <div class="message-content">
                      <div class="message-header">
                        <span class="message-name">
                          {{ msg.role === 'user' ? '我' : 'AI 助手' }}
                        </span>
                        <span v-if="msg.role === 'assistant' && msg.queryType" class="query-type">
                          <el-tag size="small" type="info">{{ getQueryTypeText(msg.queryType) }}</el-tag>
                        </span>
                      </div>
                      <div class="message-body">
                        <div v-if="msg.isLoading" class="loading-state">
                          <el-icon class="is-loading"><Loading /></el-icon>
                          <span>{{ msg.loadingText || '思考中...' }}</span>
                        </div>
                        <div v-else class="answer-content">
                          <p v-for="(line, i) in msg.content.split('\n')" :key="i">{{ line }}</p>
                        </div>
                      </div>
                    </div>
                  </div>
                </div>
              </div>

              <!-- 输入区域 -->
              <div class="input-area">
                <el-input
                  v-model="inputQuestion"
                  type="textarea"
                  :rows="2"
                  placeholder="输入问题，例如：入职体检报销标准是什么？"
                  @keydown.enter.ctrl="sendQuestion"
                />
                <div class="input-actions">
                  <el-button @click="clearHistory">清空</el-button>
                  <el-button type="primary" :disabled="!inputQuestion.trim() || loading" @click="sendQuestion">
                    <el-icon><Promotion /></el-icon>
                    提问
                  </el-button>
                </div>
              </div>
            </el-card>
          </div>
        </el-tab-pane>

        <!-- 文档管理 -->
        <el-tab-pane label="文档管理" name="documents">
          <div class="documents-section">
            <el-card class="documents-card">
              <template #header>
                <div class="card-header">
                  <span>知识库文档</span>
                  <el-button type="primary" @click="showUploadDialog">
                    <el-icon><Upload /></el-icon>
                    上传文档
                  </el-button>
                </div>
              </template>

              <!-- 文档列表 -->
              <el-table :data="documents" style="width: 100%" v-loading="loadingDocuments">
                <el-table-column prop="title" label="文档标题" min-width="150" />
                <el-table-column prop="docType" label="类型" width="120">
                  <template #default="{ row }">
                    <el-tag :type="getDocTypeTag(row.docType)" size="small">
                      {{ getDocTypeText(row.docType) }}
                    </el-tag>
                  </template>
                </el-table-column>
                <el-table-column prop="summary" label="摘要" min-width="150" show-overflow-tooltip />
                <el-table-column prop="createdAt" label="上传时间" width="180">
                  <template #default="{ row }">
                    {{ formatDate(row.createdAt) }}
                  </template>
                </el-table-column>
                <el-table-column label="操作" width="120" fixed="right">
                  <template #default="{ row }">
                    <el-button type="danger" size="small" text @click="handleDelete(row)">
                      删除
                    </el-button>
                  </template>
                </el-table-column>
              </el-table>
            </el-card>
          </div>
        </el-tab-pane>
      </el-tabs>
    </main>

    <!-- 上传对话框 -->
    <el-dialog
      v-model="uploadDialogVisible"
      title="上传知识库文档"
      width="500px"
    >
      <el-form :model="uploadForm" label-width="100px">
        <el-form-item label="文档标题">
          <el-input v-model="uploadForm.title" placeholder="请输入文档标题" />
        </el-form-item>
        <el-form-item label="文档类型">
          <el-select v-model="uploadForm.docType" placeholder="请选择文档类型">
            <el-option label="员工手册" value="HANDBOOK" />
            <el-option label="公司政策" value="POLICY" />
            <el-option label="流程制度" value="PROCEDURE" />
            <el-option label="其他" value="OTHER" />
          </el-select>
        </el-form-item>
        <el-form-item label="文档摘要">
          <el-input
            v-model="uploadForm.summary"
            type="textarea"
            :rows="3"
            placeholder="请输入文档摘要（可选）"
          />
        </el-form-item>
        <el-form-item label="上传文件">
          <el-upload
            ref="uploadRef"
            class="upload-component"
            drag
            :auto-upload="false"
            :limit="1"
            :on-change="handleFileChange"
            :file-list="fileList"
            accept=".pdf,.doc,.docx,.txt"
          >
            <el-icon class="upload-icon"><UploadFilled /></el-icon>
            <div>拖拽文件到此处或点击上传</div>
            <div class="upload-hint">支持 PDF、Word、TXT 格式</div>
          </el-upload>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="uploadDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="uploading" @click="handleUpload">上传</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, nextTick } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  DataBoard,
  User,
  Document,
  ChatDotRound,
  Loading,
  Promotion,
  Upload,
  UploadFilled
} from '@element-plus/icons-vue'
import { queryKnowledge, queryKnowledgeStream, getDocumentList, uploadDocument, deleteDocument } from '@/api/knowledge'

const router = useRouter()

const activeMenu = ref('knowledge')
const activeTab = ref('qa')
const loading = ref(false)
const loadingDocuments = ref(false)
const uploading = ref(false)

const inputQuestion = ref('')
const chatContainer = ref()
const uploadRef = ref()

const messages = ref([])
const documents = ref([])
const fileList = ref([])

const uploadDialogVisible = ref(false)
const uploadForm = reactive({
  title: '',
  docType: 'PROCEDURE',
  summary: ''
})
const uploadFile = ref(null)

const exampleQuestions = [
  '入职体检报销标准是什么？',
  '年假怎么计算？',
  '加班费如何规定？',
  '员工福利有哪些？'
]

const handleMenuSelect = (index) => {
  if (index === 'dashboard') {
    router.push('/dashboard')
  } else if (index === 'candidates') {
    router.push('/candidates')
  }
}

const getQueryTypeText = (type) => {
  const map = {
    'SEARCH_KNOWLEDGE': '知识库检索',
    'SEARCH_CANDIDATE': '简历搜索',
    'GENERAL_CHAT': 'AI对话'
  }
  return map[type] || type
}

const getDocTypeText = (type) => {
  const map = {
    'HANDBOOK': '员工手册',
    'POLICY': '公司政策',
    'PROCEDURE': '流程制度',
    'OTHER': '其他'
  }
  return map[type] || type
}

const getDocTypeTag = (type) => {
  const map = {
    'HANDBOOK': 'success',
    'POLICY': 'warning',
    'PROCEDURE': 'primary',
    'OTHER': 'info'
  }
  return map[type] || 'info'
}

const formatDate = (dateStr) => {
  if (!dateStr) return '-'
  const date = new Date(dateStr)
  return date.toLocaleString('zh-CN')
}

const askQuestion = (question) => {
  inputQuestion.value = question
  sendQuestion()
}

const sendQuestion = async () => {
  if (!inputQuestion.value.trim()) return

  const question = inputQuestion.value.trim()
  inputQuestion.value = ''

  addMessage('user', question)
  const loadingIndex = addLoadingMessage('正在检索知识库...')

  try {
    // 使用 queryKnowledgeStream API 获取流式响应
    const response = await queryKnowledgeStream(question)
    handleStreamResponse(response, loadingIndex, '抱歉，服务出现错误：')
  } catch (error) {
    console.error('知识问答失败:', error)
    messages.value[loadingIndex].isLoading = false
    messages.value[loadingIndex].content = '抱歉，服务出现错误：' + (error.message || '未知错误')
  }

  scrollToBottom()
}

// 处理 SSE 流式响应
const handleStreamResponse = (response, loadingIndex, errorMsg) => {
  const reader = response.body.getReader()
  const decoder = new TextDecoder()
  let buffer = ''

  const processStream = () => {
    reader.read().then(({ done, value }) => {
      if (done) {
        if (buffer) {
          messages.value[loadingIndex].content += buffer
          scrollToBottom()
        }
        messages.value[loadingIndex].isLoading = false
        return
      }

      buffer += decoder.decode(value, { stream: true })
      messages.value[loadingIndex].content += buffer
      buffer = ''
      scrollToBottom()
      processStream()
    }).catch(error => {
      messages.value[loadingIndex].isLoading = false
      messages.value[loadingIndex].content = errorMsg + (error.message || '未知错误')
    })
  }

  processStream()
}

const addMessage = (role, content) => {
  messages.value.push({
    role,
    content,
    isLoading: false,
    queryType: null
  })
  scrollToBottom()
}

const addLoadingMessage = (loadingText) => {
  const index = messages.value.length
  messages.value.push({
    role: 'assistant',
    content: '',
    isLoading: true,
    loadingText,
    queryType: null
  })
  return index
}

const clearHistory = () => {
  messages.value = []
}

const scrollToBottom = () => {
  nextTick(() => {
    if (chatContainer.value) {
      chatContainer.value.scrollTop = chatContainer.value.scrollHeight
    }
  })
}

const showUploadDialog = () => {
  uploadDialogVisible.value = true
  uploadForm.title = ''
  uploadForm.docType = 'PROCEDURE'
  uploadForm.summary = ''
  fileList.value = []
  uploadFile.value = null
}

const handleFileChange = (file) => {
  uploadFile.value = file.raw
  if (!uploadForm.title) {
    uploadForm.title = file.name.replace(/\.[^.]+$/, '')
  }
}

const handleUpload = async () => {
  if (!uploadFile.value) {
    ElMessage.warning('请选择要上传的文件')
    return
  }
  if (!uploadForm.title.trim()) {
    ElMessage.warning('请输入文档标题')
    return
  }

  uploading.value = true

  try {
    const formData = new FormData()
    formData.append('file', uploadFile.value)
    formData.append('title', uploadForm.title)
    formData.append('docType', uploadForm.docType)
    if (uploadForm.summary) {
      formData.append('summary', uploadForm.summary)
    }

    await uploadDocument(formData)
    ElMessage.success('文档上传成功')
    uploadDialogVisible.value = false
    loadDocuments()
  } catch (error) {
    console.error('上传失败:', error)
    ElMessage.error('上传失败：' + (error.message || '未知错误'))
  } finally {
    uploading.value = false
  }
}

const handleDelete = async (row) => {
  try {
    await ElMessageBox.confirm(
      `确定要删除文档"${row.title}"吗？`,
      '删除确认',
      {
        confirmButtonText: '确定删除',
        cancelButtonText: '取消',
        type: 'warning'
      }
    )

    await deleteDocument(row.id)
    ElMessage.success('删除成功')
    loadDocuments()
  } catch (error) {
    if (error !== 'cancel') {
      console.error('删除失败:', error)
      ElMessage.error('删除失败')
    }
  }
}

const loadDocuments = async () => {
  loadingDocuments.value = true
  try {
    const response = await getDocumentList()
    documents.value = response.data?.data || []
  } catch (error) {
    console.error('加载文档列表失败:', error)
  } finally {
    loadingDocuments.value = false
  }
}

onMounted(() => {
  loadDocuments()
})
</script>

<style scoped>
.knowledge-container {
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

.knowledge-tabs {
  height: 100%;
}

.knowledge-tabs :deep(.el-tabs__content) {
  height: calc(100vh - 80px);
  overflow-y: auto;
}

/* 问答区域 */
.qa-section {
  height: 100%;
}

.qa-card {
  height: 100%;
  display: flex;
  flex-direction: column;
}

.qa-card :deep(.el-card__body) {
  flex: 1;
  display: flex;
  flex-direction: column;
  overflow: hidden;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.chat-container {
  flex: 1;
  overflow-y: auto;
  padding: 20px;
  background-color: #f5f7fa;
}

.empty-qa {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  height: 100%;
  color: #909399;
}

.empty-qa p {
  margin: 20px 0;
  font-size: 16px;
}

.example-questions {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  justify-content: center;
}

.example-tag {
  cursor: pointer;
}

.messages {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.message {
  display: flex;
  gap: 12px;
}

.message.user {
  flex-direction: row-reverse;
}

.message-avatar {
  flex-shrink: 0;
}

.message-content {
  max-width: 75%;
}

.message-header {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 5px;
}

.message.user .message-header {
  flex-direction: row-reverse;
}

.message-name {
  font-size: 13px;
  font-weight: 500;
  color: #606266;
}

.query-type {
  margin-left: 8px;
}

.message-body {
  background-color: #fff;
  padding: 12px 16px;
  border-radius: 12px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.06);
}

.message.user .message-body {
  background-color: #409eff;
  color: #fff;
}

.message-body p {
  margin: 0;
  line-height: 1.6;
  font-size: 14px;
}

.loading-state {
  display: flex;
  align-items: center;
  gap: 8px;
  color: #909399;
}

.input-area {
  padding: 15px;
  background-color: #fff;
  border-top: 1px solid #ebeef5;
}

.input-actions {
  display: flex;
  justify-content: flex-end;
  gap: 10px;
  margin-top: 10px;
}

/* 文档管理 */
.documents-section {
  height: 100%;
}

.documents-card {
  height: 100%;
}

.documents-card :deep(.el-card__body) {
  overflow-y: auto;
}

/* 上传对话框 */
.upload-component {
  width: 100%;
}

.upload-component :deep(.el-upload-dragger) {
  width: 100%;
  padding: 30px;
}

.upload-icon {
  font-size: 40px;
  color: #c0c4cc;
  margin-bottom: 10px;
}

.upload-hint {
  font-size: 12px;
  color: #909399;
  margin-top: 5px;
}
</style>
