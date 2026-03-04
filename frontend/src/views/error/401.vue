<template>
  <div class="error-container">
    <div class="error-content">
      <h1 class="error-code">401</h1>
      <p class="error-message">抱歉，您没有权限访问此页面</p>
      <el-button type="primary" @click="goHome">返回首页</el-button>
    </div>
  </div>
</template>

<script setup>
import { useRouter } from 'vue-router'

const router = useRouter()

const goHome = () => {
  router.push('/')
}
</script>

<style scoped>
.error-container {
  display: flex;
  justify-content: center;
  align-items: center;
  min-height: 100vh;
  background-color: var(--bg-section);
}

.error-content {
  text-align: center;
}

.error-code {
  font-size: 120px;
  font-weight: bold;
  color: var(--primary);
  margin: 0;
  line-height: 1;
}

.error-message {
  font-size: 18px;
  color: var(--text-regular);
  margin: 20px 0 30px;
}
</style>
