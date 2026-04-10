<template>
  <div class="candidates-container">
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
      <!-- 搜索区域 -->
      <section class="search-section">
        <div class="search-box">
          <el-input
            v-model="searchQuery"
            size="large"
            placeholder="请输入自然语言描述，例如：找一个懂 Java 和 AI 的研究生"
            class="search-input"
            @keyup.enter="handleSearch"
          >
            <template #prepend>
              <el-button :icon="Search" />
            </template>
            <template #append>
              <el-button type="primary" @click="handleSearch" :loading="searching">
                搜索
              </el-button>
            </template>
          </el-input>
        </div>
      </section>

      <!-- 搜索结果 -->
      <section class="results-section">
        <div v-if="searching" class="loading-container">
          <el-icon class="is-loading"><Loading /></el-icon>
          <span>正在搜索...</span>
        </div>

        <div v-else-if="candidates.length === 0 && hasSearched" class="empty-container">
          <el-empty description="未找到符合条件的候选人" />
        </div>

        <div v-else-if="candidates.length > 0" class="cards-grid">
          <el-card
            v-for="candidate in candidates"
            :key="candidate.id"
            class="candidate-card"
            shadow="hover"
            @click="viewDetail(candidate.id)"
          >
            <div class="card-header">
              <h3 class="candidate-name">{{ candidate.name }}</h3>
              <el-tag type="success" size="small">
                匹配度 {{ (candidate.score * 100).toFixed(0) }}%
              </el-tag>
            </div>
            <div class="card-body">
              <div class="info-item">
                <el-icon><Briefcase /></el-icon>
                <span>{{ candidate.experience || '经验未知' }}</span>
              </div>
              <div class="info-item">
                <el-icon><School /></el-icon>
                <span>{{ candidate.education || '学历未知' }}</span>
              </div>
              <div class="info-item">
                <el-icon><Phone /></el-icon>
                <span>{{ candidate.phone || '电话未知' }}</span>
              </div>
            </div>
            <div class="card-footer">
              <h4>推荐理由</h4>
              <p class="reason">{{ candidate.reason || '暂无推荐理由' }}</p>
            </div>
          </el-card>
        </div>

        <div v-else class="initial-container">
          <el-empty description="输入搜索条件开始寻找候选人">
            <template #image>
              <el-icon :size="80"><Search /></el-icon>
            </template>
          </el-empty>
        </div>
      </section>
    </main>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { Search, Loading, Briefcase, School, Phone } from '@element-plus/icons-vue'
import axios from 'axios'

const router = useRouter()
const searchQuery = ref('')
const searching = ref(false)
const hasSearched = ref(false)
const candidates = ref([])

const activeMenu = ref('candidates')

const handleSearch = async () => {
  if (!searchQuery.value.trim()) {
    return
  }

  searching.value = true
  hasSearched.value = true

  try {
    // 调用 /api/action/resume/search，智能搜索（含智能推荐）
    const response = await axios.post('/api/action/resume/search', searchQuery.value, {
      headers: { 'Content-Type': 'text/plain' }
    })

    const data = response.data

    if (data?.success && data?.data) {
      // 解析返回的 JSON 字符串
      const jsonResult = JSON.parse(data.data)

      if (jsonResult?.candidates && Array.isArray(jsonResult.candidates)) {
        candidates.value = jsonResult.candidates.map((item) => {
          return {
            id: item.candidateId || 0,
            name: item.name || '未知姓名',
            score: item.score || 0,
            experience: item.experienceYears ? `${item.experienceYears}年工作经验` : '经验未知',
            education: item.education || '学历未知',
            phone: item.phone || '电话未知',
            skills: item.skills || '',
            reason: generateReason(item),
          }
        })
      } else {
        candidates.value = []
      }
    } else {
      candidates.value = []
    }
  } catch (error) {
    console.error('搜索失败:', error)
    candidates.value = []
  } finally {
    searching.value = false
  }
}

const viewDetail = (id) => {
  router.push(`/candidate/${id}`)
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

// 生成推荐理由
const generateReason = (item) => {
  const score = ((item.score || 0) * 100).toFixed(1)
  let reason = `语义匹配度 ${score}%，简历内容与搜索条件高度相关`
  if (item.skills) {
    reason += `。擅长技能：${item.skills}`
  }
  return reason
}
</script>

<style scoped>
.candidates-container {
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
  padding: 30px;
  overflow-y: auto;
}

.search-section {
  margin-bottom: 30px;
}

.search-box {
  max-width: 800px;
  margin: 0 auto;
}

.search-input {
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.1);
}

.search-input :deep(.el-input__wrapper) {
  padding: 12px 16px;
}

.loading-container,
.empty-container,
.initial-container {
  display: flex;
  flex-direction: column;
  justify-content: center;
  align-items: center;
  min-height: 400px;
  color: #909399;
  font-size: 16px;
  gap: 15px;
}

.results-section {
  min-height: 400px;
}

.cards-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(320px, 1fr));
  gap: 20px;
}

.candidate-card {
  cursor: pointer;
  transition: all 0.3s ease;
  border-radius: 12px;
  margin-bottom: 10px;
}

.candidate-card:hover {
  transform: translateY(-4px);
  box-shadow: 0 8px 24px rgba(0, 0, 0, 0.12);
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 15px;
}

.candidate-name {
  margin: 0;
  font-size: 18px;
  color: #303133;
}

.card-body {
  margin-bottom: 15px;
}

.info-item {
  display: flex;
  align-items: center;
  gap: 8px;
  color: #606266;
  font-size: 14px;
  margin-bottom: 8px;
}

.info-item .el-icon {
  color: #409eff;
}

.card-footer {
  border-top: 1px solid #ebeef5;
  padding-top: 12px;
}

.card-footer h4 {
  margin: 0 0 8px 0;
  font-size: 12px;
  color: #909399;
  font-weight: normal;
}

.reason {
  margin: 0;
  font-size: 14px;
  color: #606266;
  line-height: 1.6;
  display: -webkit-box;
  -webkit-line-clamp: 3;
  -webkit-box-orient: vertical;
  overflow: hidden;
}
</style>
