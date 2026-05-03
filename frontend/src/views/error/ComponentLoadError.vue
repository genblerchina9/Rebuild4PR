<template>
  <div class="component-load-error">
    <el-result
      icon="error"
      title="页面加载失败"
      sub-title="组件文件不存在或加载失败，请联系管理员"
    >
      <template #extra>
        <el-button type="primary" @click="handleRetry">
          <el-icon><Refresh /></el-icon>
          重新加载
        </el-button>
        <el-button @click="handleGoHome">
          <el-icon><House /></el-icon>
          返回首页
        </el-button>
      </template>
    </el-result>

    <el-divider />

    <el-descriptions
      title="错误详情"
      :column="1"
      border
      class="error-details"
    >
      <el-descriptions-item label="页面路径">
        <el-tag type="info">{{ currentPath }}</el-tag>
      </el-descriptions-item>
      <el-descriptions-item label="错误信息">
        <span class="error-message">{{ errorMessage }}</span>
      </el-descriptions-item>
      <el-descriptions-item label="发生时间">
        {{ errorTime }}
      </el-descriptions-item>
    </el-descriptions>

    <div class="help-section">
      <el-alert
        title="可能的原因"
        type="warning"
        :closable="false"
        show-icon
      >
        <template #default>
          <ul class="reason-list">
            <li>开发服务器依赖缓存失效（修改 node_modules 后未重启 Vite）</li>
            <li>该页面组件文件尚未创建</li>
            <li>数据库中的组件路径配置错误</li>
            <li>网络连接问题导致组件加载失败</li>
          </ul>
        </template>
      </el-alert>
    </div>

    <div class="action-tips">
      <p>如果问题持续存在，请联系系统管理员并提供以上错误详情。</p>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { Refresh, House } from '@element-plus/icons-vue'
import { getLastErrorByPath } from '@/utils/errorLogger'

const router = useRouter()
const route = useRoute()

// 当前路径
const currentPath = computed(() => route.fullPath)

// 错误信息
const errorMessage = ref('组件加载失败')

// 错误时间
const errorTime = ref('')

// 初始化时获取错误信息
onMounted(() => {
  // 记录错误时间
  errorTime.value = new Date().toLocaleString('zh-CN')

  // 尝试从错误日志中获取详细信息
  let errorLog = getLastErrorByPath(route.fullPath)
  // 兜底：用 pathname 匹配（某些场景 fullPath 可能带 query 导致不匹配）
  if (!errorLog) {
    errorLog = getLastErrorByPath(route.path)
  }
  if (errorLog) {
    errorMessage.value = errorLog.message || '组件加载失败'
    if (errorLog.modulePath) {
      errorMessage.value += `\n组件文件: ${errorLog.modulePath}`
    }
  }
})

// 重新加载
const handleRetry = () => {
  // 强制刷新当前页面
  window.location.reload()
}

// 返回首页
const handleGoHome = () => {
  router.push('/dashboard')
}
</script>

<style scoped>
.component-load-error {
  padding: 40px;
  max-width: 800px;
  margin: 0 auto;
}

.error-details {
  margin-top: 20px;
}

.error-message {
  color: #f56c6c;
  font-family: monospace;
}

.help-section {
  margin-top: 24px;
}

.reason-list {
  margin: 8px 0 0 0;
  padding-left: 20px;
  color: var(--text-secondary);
  font-size: 13px;
  line-height: 1.8;
}

.reason-list li {
  margin-bottom: 4px;
}

.action-tips {
  margin-top: 24px;
  text-align: center;
  color: var(--text-secondary);
  font-size: 13px;
}

:deep(.el-result__title) {
  margin-top: 16px;
}

:deep(.el-result__subtitle) {
  margin-top: 8px;
}

:deep(.el-result__extra) {
  margin-top: 24px;
}

:deep(.el-button + .el-button) {
  margin-left: 12px;
}
</style>
