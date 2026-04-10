<template>
  <div class="detail-container">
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

    <!-- 主内容区 - 左右分栏 -->
    <main class="main-content">
      <!-- 左侧简历视图 -->
      <section class="resume-panel">
        <el-card class="resume-card">
          <template #header>
            <div class="card-header">
              <span>候选人信息</span>
              <div>
                <el-button type="danger" text @click="handleDelete">
                  <el-icon><Delete /></el-icon>
                  删除
                </el-button>
                <el-button text @click="goBack">
                  <el-icon><ArrowLeft /></el-icon>
                  返回
                </el-button>
              </div>
            </div>
          </template>

          <div class="resume-content" v-loading="loading">
            <div class="candidate-header">
              <el-avatar :size="80" src="https://placeholder.co/80" />
              <div class="candidate-basic">
                <h2>{{ candidate.name || '未知姓名' }}</h2>
                <p class="candidate-title">{{ candidate.skills || '职位未知' }}</p>
              </div>
            </div>

            <el-divider />

            <div class="info-section">
              <h3>基本信息</h3>
              <div class="info-grid">
                <div class="info-item">
                  <span class="label">工作年限：</span>
                  <span class="value">{{ candidate.experienceYears ? `${candidate.experienceYears}年` : '-' }}</span>
                </div>
                <div class="info-item">
                  <span class="label">学历：</span>
                  <span class="value">{{ candidate.education || '-' }}</span>
                </div>
                <div class="info-item">
                  <span class="label">电话：</span>
                  <span class="value">{{ candidate.phone || '-' }}</span>
                </div>
                <div class="info-item">
                  <span class="label">邮箱：</span>
                  <span class="value">{{ candidate.email || '-' }}</span>
                </div>
                <div class="info-item">
                  <span class="label">状态：</span>
                  <el-tag :type="getStatusType(candidate.status)" size="small">
                    {{ getStatusText(candidate.status) }}
                  </el-tag>
                  <el-button type="primary" link size="small" @click="showStatusDialog">
                    修改状态
                  </el-button>
                </div>
              </div>
            </div>

            <el-divider />

            <div class="info-section">
              <h3>技能标签</h3>
              <div class="skill-tags">
                <el-tag
                  v-for="(skill, index) in skillList"
                  :key="index"
                  size="small"
                  class="skill-tag"
                >
                  {{ skill }}
                </el-tag>
                <span v-if="!skillList.length">暂无技能信息</span>
              </div>
            </div>

            <el-divider />

            <div class="info-section">
              <h3>简历原文</h3>
              <div class="resume-original">
                <pre>{{ candidate.rawResumeText || '暂无简历原文' }}</pre>
              </div>
            </div>
          </div>
        </el-card>
      </section>

      <!-- 右侧 AI Copilot 对话 -->
      <section class="chat-panel">
        <el-card class="chat-card">
          <template #header>
            <div class="card-header">
              <span>AI Copilot</span>
              <el-tag type="info">面试助手</el-tag>
            </div>
          </template>

          <div class="chat-container" ref="chatContainer">
            <!-- 消息列表 -->
            <div class="messages" v-loading="chatLoading">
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
                      {{ msg.role === 'user' ? '面试官' : 'AI 助手' }}
                    </span>
                    <span class="message-time">{{ msg.time }}</span>
                  </div>
                  <div class="message-body">
                    <div v-if="msg.isLoading" class="loading-state">
                      <el-icon class="is-loading"><Loading /></el-icon>
                      <span>{{ msg.loadingText || '思考中...' }}</span>
                    </div>
                    <p v-else>{{ msg.content }}</p>
                  </div>
                </div>
              </div>
            </div>

            <!-- 快捷指令 -->
            <div class="quick-actions">
              <el-button
                type="primary"
                size="small"
                @click="handleGenerateQuestions"
                :loading="questionsLoading"
              >
                <el-icon><Document /></el-icon>
                生成面试题
              </el-button>
              <el-button
                type="warning"
                size="small"
                @click="showTargetedDialog"
              >
                <el-icon><Aim /></el-icon>
                针对性加深
              </el-button>
              <el-button
                v-for="action in quickActions"
                :key="action.action"
                :type="action.type"
                size="small"
                @click="executeQuickAction(action)"
                :loading="action.loading"
              >
                <el-icon><component :is="action.icon" /></el-icon>
                {{ action.label }}
              </el-button>
            </div>

            <!-- 输入区域 -->
            <div class="input-area">
              <el-input
                v-model="inputMessage"
                type="textarea"
                :rows="3"
                placeholder="输入问题或指令..."
                @keydown.enter.ctrl="sendMessage"
              />
              <div class="input-actions">
                <el-button @click="clearHistory">清空历史</el-button>
                <el-button
                  type="primary"
                  :disabled="!inputMessage.trim() || chatLoading"
                  @click="sendMessage"
                >
                  <el-icon><Promotion /></el-icon>
                  发送
                </el-button>
              </div>
            </div>
          </div>
        </el-card>
      </section>
    </main>

    <!-- 针对性提问对话框 -->
    <el-dialog
      v-model="targetedDialogVisible"
      title="针对性加深面试题"
      width="600px"
    >
      <div class="targeted-dialog-content">
        <p class="targeted-tip">输入针对性要求，AI 将根据这些要求加深/调整面试题</p>
        <el-input
          v-model="targetedPrompt"
          type="textarea"
          :rows="6"
          placeholder="例如：
- 针对Java多线程深入问一下
- 重点考察微服务架构能力
- 深入追问项目中的高并发处理
- 加强对分布式系统的考察"
        />
      </div>
      <template #footer>
        <el-button @click="targetedDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="handleTargetedQuestions" :loading="questionsLoading">
          生成针对性面试题
        </el-button>
      </template>
    </el-dialog>

    <!-- 修改状态对话框 -->
    <el-dialog
      v-model="statusDialogVisible"
      title="修改候选人状态"
      width="400px"
    >
      <el-form label-width="100px">
        <el-form-item label="当前状态">
          <el-tag :type="getStatusType(candidate.status)" size="large">
            {{ getStatusText(candidate.status) }}
          </el-tag>
        </el-form-item>
        <el-form-item label="新状态">
          <el-select v-model="newStatus" placeholder="请选择新状态" style="width: 100%">
            <el-option label="待筛选" value="NEW" />
            <el-option label="面试中" value="INTERVIEWING" />
            <el-option label="已录用" value="HIRED" />
            <el-option label="已拒绝" value="REJECTED" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="statusDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="handleUpdateStatus" :loading="statusLoading">
          确认修改
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, nextTick, computed } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  User,
  ChatDotRound,
  ArrowLeft,
  Loading,
  Promotion,
  List,
  Calendar,
  Document,
  Aim,
  Delete
} from '@element-plus/icons-vue'
import { getResumeDetail, deleteResume, updateCandidateStatus } from '@/api/resume'
import { execute, executeStream } from '@/api/action'
import { chat, chatStream, generateQuestions, analyzeProsCons } from '@/api/interview'

const router = useRouter()
const route = useRoute()

const candidateId = computed(() => route.params.id)

const loading = ref(false)
const chatLoading = ref(false)
const questionsLoading = ref(false)
const activeMenu = ref('')

const candidate = ref({
  name: '',
  phone: '',
  email: '',
  experienceYears: null,
  education: '',
  skills: '',
  rawResumeText: '',
  status: ''
})

const skillList = computed(() => {
  if (!candidate.value.skills) return []
  return candidate.value.skills.split(',').filter(s => s.trim())
})

const messages = ref([
  {
    role: 'assistant',
    content: '您好！我是您的 AI 面试助手。我可以帮您：\n• 分析候选人简历\n• 生成针对性面试题\n• 评估候选人优缺点\n• 安排面试日程\n\n请选择快捷操作或直接输入问题。',
    time: new Date().toLocaleTimeString('zh-CN', { hour: '2-digit', minute: '2-digit' }),
    isLoading: false
  }
])

const inputMessage = ref('')
const chatContainer = ref()

const quickActions = reactive([
  { label: '分析优缺点', icon: List, type: 'warning', action: 'analyze_pros_cons', loading: false },
  { label: '安排面试', icon: Calendar, type: 'success', action: 'schedule_interview', loading: false }
])

// 针对性提问
const targetedDialogVisible = ref(false)
const targetedPrompt = ref('')

const showTargetedDialog = () => {
  targetedDialogVisible.value = true
  targetedPrompt.value = ''
}

// 修改状态
const statusDialogVisible = ref(false)
const newStatus = ref('')
const statusLoading = ref(false)

const showStatusDialog = () => {
  newStatus.value = candidate.value.status || 'NEW'
  statusDialogVisible.value = true
}

const handleUpdateStatus = async () => {
  if (!newStatus.value) {
    ElMessage.warning('请选择新状态')
    return
  }

  if (newStatus.value === candidate.value.status) {
    ElMessage.warning('新状态与当前状态相同，无需修改')
    return
  }

  const id = Number(candidateId.value)
  if (!id || Number.isNaN(id)) {
    ElMessage.error('候选人ID无效')
    return
  }

  statusLoading.value = true
  try {
    await updateCandidateStatus(id, newStatus.value)
    candidate.value.status = newStatus.value
    statusDialogVisible.value = false
    ElMessage.success('状态修改成功')
  } catch (error) {
    console.error('修改状态失败:', error)
    ElMessage.error('修改状态失败：' + (error.message || '未知错误'))
  } finally {
    statusLoading.value = false
  }
}

const handleTargetedQuestions = async () => {
  if (!targetedPrompt.value.trim()) {
    ElMessage.warning('请输入针对性要求')
    return
  }

  const id = Number(candidateId.value)
  if (!id || Number.isNaN(id)) {
    ElMessage.error('候选人ID无效')
    return
  }

  questionsLoading.value = true
  targetedDialogVisible.value = false

  addMessage('user', '针对性加深：' + targetedPrompt.value)
  const loadingIndex = addLoadingMessage('正在生成针对性面试题...')

  try {
    // 通过聊天方式传递针对性要求
    const response = await chatStream(id,
      `请根据以下针对性要求，加深/调整面试题：\n${targetedPrompt.value}\n\n候选人简历：\n${candidate.value.rawResumeText || '无'}`)
    handleStreamResponse(response, loadingIndex, '生成失败：')
  } catch (error) {
    console.error('生成针对性面试题失败:', error)
    messages.value[loadingIndex].isLoading = false
    messages.value[loadingIndex].content = '生成失败：' + (error.message || '未知错误')
  } finally {
    questionsLoading.value = false
    scrollToBottom()
  }
}

const handleDelete = async () => {
  const id = Number(candidateId.value)
  if (!id || Number.isNaN(id)) {
    ElMessage.error('候选人ID无效')
    return
  }

  try {
    await ElMessageBox.confirm(
      '确定要删除该候选人吗？删除后不可恢复。',
      '删除确认',
      {
        confirmButtonText: '确定删除',
        cancelButtonText: '取消',
        type: 'warning'
      }
    )

    await deleteResume(id)
    ElMessage.success('删除成功')
    router.push('/candidates')
  } catch (error) {
    if (error !== 'cancel') {
      console.error('删除失败:', error)
      ElMessage.error('删除失败：' + (error.message || '未知错误'))
    }
  }
}

const goBack = () => {
  router.back()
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

const loadCandidate = async () => {
  loading.value = true
  try {
    const id = Number(candidateId.value)
    const response = await getResumeDetail(id)
    const data = response.data?.data

    if (data) {
      candidate.value = {
        name: data.name || '未知姓名',
        phone: data.phone || '',
        email: data.email || '',
        experienceYears: data.experienceYears,
        education: data.education || '',
        skills: data.skills || '',
        rawResumeText: data.rawResumeText || '',
        status: data.status || 'NEW'
      }
    }
  } catch (error) {
    console.error('加载候选人信息失败:', error)
    ElMessage.error('加载候选人信息失败')
  } finally {
    loading.value = false
  }
}

// 生成面试题 - 直接调用，AI 自动读简历
const handleGenerateQuestions = async () => {
  questionsLoading.value = true

  const id = Number(candidateId.value)
  if (!id || Number.isNaN(id)) {
    questionsLoading.value = false
    ElMessage.error('候选人ID无效')
    return
  }

  addMessage('user', '生成面试题')
  const loadingIndex = addLoadingMessage('正在根据简历生成面试题...')

  try {
    const response = await generateQuestions(id)
    const questions = response.data?.data?.suggestion || '生成失败'
    messages.value[loadingIndex].isLoading = false
    messages.value[loadingIndex].content = questions
  } catch (error) {
    console.error('生成面试题失败:', error)
    messages.value[loadingIndex].isLoading = false
    messages.value[loadingIndex].content = '生成面试题失败：' + (error.message || '未知错误')
  } finally {
    questionsLoading.value = false
    scrollToBottom()
  }
}

const sendMessage = async () => {
  if (!inputMessage.value.trim()) return

  const id = Number(candidateId.value)
  if (!id || Number.isNaN(id)) {
    ElMessage.error('候选人ID无效')
    return
  }

  const userMessage = inputMessage.value.trim()
  inputMessage.value = ''

  addMessage('user', userMessage)
  const loadingIndex = addLoadingMessage('正在思考...')

  chatLoading.value = true

  try {
    // 使用 chatStream API 获取流式响应
    const response = await chatStream(id, userMessage)
    handleStreamResponse(response, loadingIndex, '抱歉，发生了错误：')
  } catch (error) {
    messages.value[loadingIndex].isLoading = false
    messages.value[loadingIndex].content = '抱歉，发生了错误：' + (error.message || '未知错误')
  } finally {
    chatLoading.value = false
    scrollToBottom()
  }
}

const executeQuickAction = async (action) => {
  action.loading = true

  const contextMsg = `候选人姓名：${candidate.value.name || '未知'}\n工作年限：${candidate.value.experienceYears || '未知'}年\n学历：${candidate.value.education || '未知'}\n技能：${candidate.value.skills || '未知'}`

  let userPrompt = ''
  switch (action.action) {
    case 'analyze_pros_cons':
      userPrompt = `请分析以下候选人的优缺点：\n${contextMsg}`
      break
    case 'schedule_interview':
      userPrompt = `请帮助安排一场面试。\n候选人：${candidate.value.name}\n请询问面试时间和面试官信息。`
      break
  }

  addMessage('user', action.label)
  const loadingIndex = addLoadingMessage(`正在调用${action.label}服务...`)

  try {
    // 使用 executeStream API 获取流式响应
    const response = await executeStream(userPrompt)
    handleStreamResponse(response, loadingIndex, '服务调用失败：')
  } catch (error) {
    messages.value[loadingIndex].isLoading = false
    messages.value[loadingIndex].content = '服务调用失败：' + (error.message || '未知错误')
  } finally {
    action.loading = false
    scrollToBottom()
  }
}

const clearHistory = () => {
  messages.value = [{
    role: 'assistant',
    content: '历史已清空。请选择快捷操作或直接输入问题。',
    time: new Date().toLocaleTimeString('zh-CN', { hour: '2-digit', minute: '2-digit' }),
    isLoading: false
  }]
}

const addMessage = (role, content) => {
  messages.value.push({
    role,
    content,
    time: new Date().toLocaleTimeString('zh-CN', { hour: '2-digit', minute: '2-digit' }),
    isLoading: false
  })
  scrollToBottom()
}

const addLoadingMessage = (loadingText) => {
  const index = messages.value.length
  messages.value.push({
    role: 'assistant',
    content: '',
    time: new Date().toLocaleTimeString('zh-CN', { hour: '2-digit', minute: '2-digit' }),
    isLoading: true,
    loadingText
  })
  return index
}

const scrollToBottom = () => {
  nextTick(() => {
    if (chatContainer.value) {
      chatContainer.value.scrollTop = chatContainer.value.scrollHeight
    }
  })
}

// 打字机效果显示文本
const typewriterEffect = (messageIndex, fullText, callback) => {
  let i = 0
  const interval = setInterval(() => {
    if (i < fullText.length) {
      messages.value[messageIndex].content += fullText[i]
      i++
      scrollToBottom()
    } else {
      clearInterval(interval)
      if (callback) callback()
    }
  }, 15) // 每15ms显示一个字符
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

const getStatusType = (status) => {
  const types = {
    'NEW': 'info',
    'INTERVIEWING': 'warning',
    'HIRED': 'success',
    'REJECTED': 'danger'
  }
  return types[status] || 'info'
}

const getStatusText = (status) => {
  const texts = {
    'NEW': '待筛选',
    'INTERVIEWING': '面试中',
    'HIRED': '已录用',
    'REJECTED': '已拒绝'
  }
  return texts[status] || status || '待筛选'
}

onMounted(() => {
  loadCandidate()
})
</script>

<style scoped>
.detail-container {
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
  display: flex;
  gap: 20px;
  padding: 20px;
  overflow: hidden;
}

.resume-panel {
  width: 45%;
  overflow-y: auto;
}

.chat-panel {
  width: 55%;
  display: flex;
  flex-direction: column;
  overflow: hidden;
}

.resume-card,
.chat-card {
  height: 100%;
  display: flex;
  flex-direction: column;
  border-radius: 12px;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.resume-content {
  flex: 1;
  overflow-y: auto;
}

.candidate-header {
  display: flex;
  align-items: center;
  gap: 20px;
  margin-bottom: 10px;
}

.candidate-basic h2 {
  margin: 0 0 5px 0;
  font-size: 24px;
  color: #303133;
}

.candidate-title {
  margin: 0;
  color: #606266;
  font-size: 14px;
}

.info-section {
  margin-bottom: 15px;
}

.info-section h3 {
  margin: 0 0 10px 0;
  font-size: 14px;
  color: #909399;
  font-weight: normal;
}

.info-grid {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 10px;
}

.info-item {
  font-size: 14px;
}

.info-item .label {
  color: #909399;
}

.info-item .value {
  color: #303133;
}

.skill-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.skill-tag {
  margin-right: 0;
}

.resume-original {
  background-color: #f5f7fa;
  padding: 15px;
  border-radius: 6px;
  max-height: 300px;
  overflow-y: auto;
}

.resume-original pre {
  margin: 0;
  font-size: 13px;
  line-height: 1.6;
  white-space: pre-wrap;
  word-break: break-all;
}

.chat-container {
  flex: 1;
  display: flex;
  flex-direction: column;
  overflow: hidden;
}

.messages {
  flex: 1;
  overflow-y: auto;
  padding: 15px;
  background-color: #f5f7fa;
}

.message {
  display: flex;
  gap: 12px;
  margin-bottom: 20px;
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

.message-time {
  font-size: 11px;
  color: #c0c4cc;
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

.quick-actions {
  display: flex;
  gap: 10px;
  padding: 15px;
  border-top: 1px solid #ebeef5;
  background-color: #fff;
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

/* 针对性对话框样式 */
.targeted-dialog-content {
  padding: 10px 0;
}

.targeted-tip {
  margin: 0 0 15px 0;
  padding: 10px;
  background-color: #f5f7fa;
  border-radius: 6px;
  font-size: 13px;
  color: #606266;
}
</style>
