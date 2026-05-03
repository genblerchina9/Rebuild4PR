<template>
  <div class="login-container">
    <!-- 水印 -->
    <Watermark mode="login" />

    <!-- 语言切换 -->
    <div class="lang-switch-wrapper">
      <LangSwitch />
    </div>

    <!-- 左侧品牌区 -->
    <div class="brand-section">
      <div class="brand-content">
        <!-- 品牌图标 -->
        <div class="brand-icon">
          <Icon name="Building2" :size="48" color="#C49A6C" />
        </div>

        <!-- 品牌标题 -->
        <h1 class="brand-title">{{ t('layout.brandName') }}</h1>
        <p class="brand-subtitle">{{ t('login.brandSubtitle') }}</p>

        <!-- 功能特性列表 -->
        <div class="features-list">
          <div class="feature-item">
            <Icon name="Shield" :size="20" color="#E8D5BC" />
            <span>{{ t('login.featureSecurity') }}</span>
          </div>
          <div class="feature-item">
            <Icon name="Zap" :size="20" color="#E8D5BC" />
            <span>{{ t('login.featureEfficiency') }}</span>
          </div>
          <div class="feature-item">
            <Icon name="BarChart3" :size="20" color="#E8D5BC" />
            <span>{{ t('login.featureInsight') }}</span>
          </div>
        </div>

        <!-- 底部版权 -->
        <div class="brand-footer">
          <p>{{ t('login.copyright') }}</p>
          <p>{{ t('system.title') }}</p>
        </div>
      </div>
    </div>

    <!-- 右侧表单区 -->
    <div class="form-section">
      <div class="form-container">
        <div class="form-header">
          <h2 class="form-title">{{ t('login.title') }}</h2>
          <p class="form-subtitle">{{ t('login.welcome') }}</p>
        </div>

        <el-form
          ref="loginFormRef"
          :model="loginForm"
          :rules="loginRules"
          class="login-form"
          @submit.prevent="handleLogin"
        >
          <el-form-item prop="username">
            <el-input
              v-model="loginForm.username"
              :placeholder="t('login.usernamePlaceholder')"
              size="large"
              clearable
              @keyup.enter="handleLogin"
            >
              <template #prefix>
                <Icon name="User" :size="18" />
              </template>
            </el-input>
          </el-form-item>

          <el-form-item prop="password">
            <el-input
              v-model="loginForm.password"
              type="password"
              :placeholder="t('login.passwordPlaceholder')"
              size="large"
              show-password
              clearable
              @keyup.enter="handleLogin"
            >
              <template #prefix>
                <Icon name="Lock" :size="18" />
              </template>
            </el-input>
          </el-form-item>

          <el-form-item prop="orgId">
            <el-select
              v-model="loginForm.orgId"
              :placeholder="t('login.selectOrg')"
              size="large"
              clearable
              style="width: 100%"
              @keyup.enter="handleLogin"
            >
              <template #prefix>
                <Icon name="Building" :size="18" />
              </template>
              <el-option
                v-for="org in organizations"
                :key="org.id"
                :label="org.orgName"
                :value="org.id"
              >
                <span style="float: left">{{ org.orgName }}</span>
                <span style="float: right; color: var(--text-secondary); font-size: 13px">
                  {{ org.orgLevelName }}
                </span>
              </el-option>
            </el-select>
          </el-form-item>

          <el-form-item prop="code" v-if="captchaEnabled">
            <div class="captcha-container">
              <el-input
                v-model="loginForm.code"
                :placeholder="t('login.captchaPlaceholder')"
                size="large"
                clearable
                @keyup.enter="handleLogin"
                style="flex: 1"
              >
                <template #prefix>
                  <Icon name="Key" :size="18" />
                </template>
              </el-input>
              <div class="captcha-image" @click="getCaptcha">
                <img :src="captchaUrl" :alt="t('login.captcha')" v-if="captchaUrl" />
                <span v-else>{{ t('login.clickToGet') }}</span>
              </div>
            </div>
          </el-form-item>

          <el-form-item>
            <el-checkbox v-model="rememberMe" class="remember-checkbox">
              {{ t('login.remember') }}
            </el-checkbox>
          </el-form-item>

          <el-form-item>
            <el-button
              type="primary"
              class="login-button"
              size="large"
              :loading="loading"
              @click="handleLogin"
            >
              {{ loading ? t('login.loggingIn') : t('login.login') }}
            </el-button>
          </el-form-item>
        </el-form>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { useI18n } from 'vue-i18n'
import { ElMessage } from 'element-plus'
import Icon from '@/components/Icon/index.vue'
import LangSwitch from '@/components/LangSwitch/index.vue'
import Watermark from '@/components/Watermark/index.vue'
import { login } from '@/api/auth'
import { useUserStore } from '@/stores/user'
import { useDashboardStore } from '@/stores/dashboard'

const { t } = useI18n()
const router = useRouter()
const userStore = useUserStore()
const dashboardStore = useDashboardStore()

const loginFormRef = ref()
const loading = ref(false)
const captchaEnabled = ref(false)
const captchaUrl = ref('')
const rememberMe = ref(false)
const organizations = ref([])

const loginForm = reactive({
  username: '',
  password: '',
  orgId: null,
  code: '',
  uuid: ''
})

const loginRules = computed(() => ({
  username: [
    { required: true, message: t('login.usernameRequired'), trigger: 'blur' },
    { min: 3, max: 50, message: t('login.usernameLength'), trigger: 'blur' },
    { pattern: /^[a-zA-Z0-9_]+$/, message: t('login.usernamePattern'), trigger: 'blur' }
  ],
  password: [
    { required: true, message: t('login.passwordRequired'), trigger: 'blur' },
    { min: 6, max: 50, message: t('login.passwordLength'), trigger: 'blur' },
    { pattern: /^[a-zA-Z0-9!@#$%^&*()_+={}:;<>?~`\[\]\\-]+$/, message: t('login.passwordPattern'), trigger: 'blur' }
  ],
  orgId: [
    { required: true, message: t('login.orgRequired'), trigger: 'change' }
  ],
  code: captchaEnabled.value ? [
    { required: true, message: t('login.captchaRequired'), trigger: 'blur' },
    { len: 4, message: t('login.captchaLength'), trigger: 'blur' }
  ] : []
}))

const handleLogin = async () => {
  // 1) 表单本地校验：失败时 el-form-item 内部已显示错误，不再额外 toast
  try {
    await loginFormRef.value.validate()
  } catch (validationError) {
    // 表单校验失败的 reject 形如 { fieldName: [{ message, field, ... }] }
    // 表单内已有红色提示，不再弹 toast 造成噪音
    return
  }

  // 2) 调用登录接口
  loading.value = true
  try {
    const params = {
      username: loginForm.username.trim(),
      password: loginForm.password,
      orgId: loginForm.orgId,
      ...(captchaEnabled.value && {
        code: loginForm.code,
        uuid: loginForm.uuid
      })
    }

    const response = await login(params)

    if (response.code === 200) {
      ElMessage.success(t('login.loginSuccess'))
      userStore.setUserInfo(response.data)
      userStore.setUserToken(response.data.token)

      if (rememberMe.value) {
        localStorage.setItem('username', loginForm.username)
      } else {
        localStorage.removeItem('username')
      }

      // 登录成功后使用 SPA 导航，避免整页刷新
      router.push('/')
    } else {
      ElMessage.error(response.message || t('login.loginFailed'))
      if (captchaEnabled.value) {
        getCaptcha()
      }
    }
  } catch (error) {
    // 仅 HTTP 400 在 axios 拦截器中被静默（防止前端 form 已提示后再弹通用 toast 重复）
    // 走到这里说明前端 form rule 没拦住、到了后端 @Valid 兜底，使用后端 message 提示
    if (error?.response?.status === 400) {
      const backendMsg = error.response.data?.message
      if (backendMsg) ElMessage.error(backendMsg)
    }
    // 其他状态（401/429/500 等）axios 拦截器已弹友好 toast，此处不重复
    if (captchaEnabled.value) {
      getCaptcha()
    }
  } finally {
    loading.value = false
  }
}

const getCaptcha = () => {
  // TODO: 实现验证码获取逻辑
}

const initOrganizations = async () => {
  try {
    const res = await fetch('/api/auth/organizations')
    const data = await res.json()
    if (data.code === 200 && data.data) {
      const levelNames = { 1: '总部', 2: '门店/项目', 3: '门店/项目' }
      organizations.value = data.data.map(org => ({
        id: org.id,
        orgName: org.orgName,
        orgLevelName: levelNames[org.orgLevel] || '门店/项目'
      }))
    }
  } catch (e) {
    console.error('获取组织列表失败:', e)
  }
}

const initRememberedUsername = () => {
  const savedUsername = localStorage.getItem('username')
  if (savedUsername) {
    loginForm.username = savedUsername
    rememberMe.value = true
  }
}

onMounted(() => {
  initOrganizations()
  initRememberedUsername()
})
</script>

<style lang="scss" scoped>
.login-container {
  min-height: 100vh;
  display: flex;
  position: relative;
}

/* 语言切换定位 */
.lang-switch-wrapper {
  position: absolute;
  top: 20px;
  right: 24px;
  z-index: 10;
}

/* ============================================
   左侧品牌区
   ============================================ */
.brand-section {
  flex: 1;
  background: linear-gradient(160deg, #0F2440, #1A365D, #2A4A7F);
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 60px 40px;
  position: relative;

  @media (max-width: 900px) {
    display: none;
  }
}

.brand-content {
  max-width: 480px;
  width: 100%;
  color: white;
  text-align: center;
}

.brand-icon {
  width: 96px;
  height: 96px;
  margin: 0 auto 32px;
  background: rgba(196, 154, 108, 0.15);
  border: 2px solid rgba(196, 154, 108, 0.4);
  border-radius: var(--radius-xl);
  display: flex;
  align-items: center;
  justify-content: center;
  backdrop-filter: blur(10px);
}

.brand-title {
  font-size: 42px;
  font-weight: 700;
  margin: 0 0 12px 0;
  color: white;
  letter-spacing: 4px;
}

.brand-subtitle {
  font-size: 16px;
  color: rgba(255, 255, 255, 0.7);
  margin: 0 0 60px 0;
  letter-spacing: 2px;
}

.features-list {
  display: flex;
  flex-direction: column;
  gap: 24px;
  margin-bottom: 80px;
  text-align: left;
}

.feature-item {
  display: flex;
  align-items: center;
  gap: 16px;
  font-size: 15px;
  color: rgba(255, 255, 255, 0.85);

  @media (max-width: 1200px) {
    font-size: 14px;
  }
}

.brand-footer {
  position: absolute;
  bottom: 40px;
  left: 50%;
  transform: translateX(-50%);
  text-align: center;

  p {
    font-size: 13px;
    color: rgba(255, 255, 255, 0.5);
    margin: 0 0 4px 0;
  }
}

/* ============================================
   右侧表单区
   ============================================ */
.form-section {
  width: var(--login-form-width);
  background: var(--bg-card);
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 40px;
  box-shadow: -4px 0 20px rgba(0, 0, 0, 0.05);

  @media (max-width: 900px) {
    width: 100%;
    flex: 1;
  }

  @media (max-width: 480px) {
    padding: 24px;
  }
}

.form-container {
  width: 100%;
  max-width: 400px;
}

.form-header {
  margin-bottom: 40px;
  text-align: center;

  @media (max-width: 480px) {
    margin-bottom: 32px;
  }
}

.form-title {
  font-size: 28px;
  font-weight: 600;
  color: var(--text-primary);
  margin: 0 0 12px 0;

  @media (max-width: 480px) {
    font-size: 24px;
  }
}

.form-subtitle {
  font-size: 14px;
  color: var(--text-secondary);
  margin: 0;
}

/* ============================================
   表单样式
   ============================================ */
.login-form {
  .el-form-item {
    margin-bottom: 24px;

    &:last-child {
      margin-bottom: 0;
    }
  }
}

/* 输入框样式 - 使用 Element Plus 覆盖 */
.login-form {
  :deep(.el-input) {
    .el-input__wrapper {
      height: var(--input-height-large);
      background: var(--bg-input);
      border: 1px solid var(--border-base);
      border-radius: var(--radius-sm);
      padding: 0 16px;
      box-shadow: none;
      transition: all var(--transition-base);

      &:hover {
        border-color: var(--border-light);
      }

      &.is-focus {
        background: var(--bg-card);
        border-color: var(--primary);
        box-shadow: var(--shadow-focus);
      }
    }

    .el-input__inner {
      font-size: var(--font-size-base);
      color: var(--text-regular);
      height: calc(var(--input-height-large) - 2px);

      &::placeholder {
        color: var(--text-placeholder);
      }
    }

    .el-input__prefix {
      color: var(--text-secondary);
    }
  }
}

/* 选择框样式 */
.login-form {
  :deep(.el-select) {
    .el-select__wrapper {
      height: var(--input-height-large);
      background: var(--bg-input);
      border: 1px solid var(--border-base);
      border-radius: var(--radius-sm);
      box-shadow: none;
      transition: all var(--transition-base);

      &:hover {
        border-color: var(--border-light);
      }

      &.is-focus {
        background: var(--bg-card);
        border-color: var(--primary);
        box-shadow: var(--shadow-focus);
      }
    }
  }
}

/* 验证码容器 */
.captcha-container {
  display: flex;
  align-items: center;
  gap: 12px;

  .captcha-image {
    width: 120px;
    height: var(--input-height-large);
    border: 1px solid var(--border-base);
    border-radius: var(--radius-sm);
    cursor: pointer;
    display: flex;
    align-items: center;
    justify-content: center;
    background: var(--bg-input);
    transition: all var(--transition-base);
    flex-shrink: 0;

    img {
      width: 100%;
      height: 100%;
      border-radius: var(--radius-sm);
      object-fit: cover;
    }

    span {
      font-size: 12px;
      color: var(--text-secondary);
    }

    &:hover {
      border-color: var(--primary);
      background: var(--bg-card);
    }
  }
}

/* 记住密码复选框 */
.remember-checkbox {
  :deep(.el-checkbox__label) {
    font-size: var(--font-size-secondary);
    color: var(--text-regular);
  }

  :deep(.el-checkbox__input.is-checked + .el-checkbox__label) {
    color: var(--primary);
  }
}

/* 登录按钮 */
.login-button {
  width: 100%;
  height: var(--button-height-large);
  font-size: 16px;
  font-weight: 600;
  letter-spacing: 2px;
  background: var(--primary);
  border-color: var(--primary);
  border-radius: var(--radius-sm);
  transition: all var(--transition-base);

  &:hover {
    background: var(--primary-light);
    border-color: var(--primary-light);
    transform: translateY(-1px);
    box-shadow: var(--shadow-base);
  }

  &:active {
    transform: translateY(0);
  }
}

/* ============================================
   动画效果
   ============================================ */
.form-container {
  animation: fadeInRight 0.6s ease-out;
}

@keyframes fadeInRight {
  from {
    opacity: 0;
    transform: translateX(30px);
  }
  to {
    opacity: 1;
    transform: translateX(0);
  }
}

.brand-content {
  animation: fadeInLeft 0.6s ease-out;
}

@keyframes fadeInLeft {
  from {
    opacity: 0;
    transform: translateX(-30px);
  }
  to {
    opacity: 1;
    transform: translateX(0);
  }
}
</style>
