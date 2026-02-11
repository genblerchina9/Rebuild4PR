<template>
  <div class="login-container">
    <!-- 左侧品牌区 -->
    <div class="brand-section">
      <div class="brand-content">
        <!-- 品牌图标 -->
        <div class="brand-icon">
          <Icon name="Building2" :size="48" color="#C49A6C" />
        </div>

        <!-- 品牌标题 -->
        <h1 class="brand-title">融商智管</h1>
        <p class="brand-subtitle">Integrated Mall Management</p>

        <!-- 功能特性列表 -->
        <div class="features-list">
          <div class="feature-item">
            <Icon name="Shield" :size="20" color="#E8D5BC" />
            <span>安全可靠</span>
          </div>
          <div class="feature-item">
            <Icon name="Zap" :size="20" color="#E8D5BC" />
            <span>高效运营</span>
          </div>
          <div class="feature-item">
            <Icon name="BarChart3" :size="20" color="#E8D5BC" />
            <span>数据洞察</span>
          </div>
        </div>

        <!-- 底部版权 -->
        <div class="brand-footer">
          <p>© 2025 融商智管 v1.0.0</p>
          <p>购物中心运营管理系统</p>
        </div>
      </div>
    </div>

    <!-- 右侧表单区 -->
    <div class="form-section">
      <div class="form-container">
        <div class="form-header">
          <h2 class="form-title">账号登录</h2>
          <p class="form-subtitle">欢迎回到融商智管系统</p>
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
              placeholder="请输入用户名"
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
              placeholder="请输入密码"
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
              placeholder="请选择登录组织"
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
                placeholder="请输入验证码"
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
                <img :src="captchaUrl" alt="验证码" v-if="captchaUrl" />
                <span v-else>点击获取</span>
              </div>
            </div>
          </el-form-item>

          <el-form-item>
            <el-checkbox v-model="rememberMe" class="remember-checkbox">
              记住密码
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
              {{ loading ? '登录中...' : '登 录' }}
            </el-button>
          </el-form-item>
        </el-form>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import Icon from '@/components/Icon/index.vue'
import { login } from '@/api/auth'
import { useUserStore } from '@/stores/user'

// 路由实例
const router = useRouter()

// 用户状态管理
const userStore = useUserStore()

// 表单引用
const loginFormRef = ref()

// 加载状态
const loading = ref(false)

// 验证码启用状态
const captchaEnabled = ref(false)

// 验证码图片URL
const captchaUrl = ref('')

// 记住密码
const rememberMe = ref(false)

// 组织列表
const organizations = ref([])

// 登录表单数据
const loginForm = reactive({
  username: '',
  password: '',
  orgId: null,
  code: '',
  uuid: ''
})

// 表单验证规则
const loginRules = reactive({
  username: [
    { required: true, message: '请输入用户名', trigger: 'blur' },
    { min: 2, max: 50, message: '用户名长度应为2-50个字符', trigger: 'blur' }
  ],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    { min: 6, max: 50, message: '密码长度应为6-50个字符', trigger: 'blur' }
  ],
  orgId: [
    { required: true, message: '请选择登录组织', trigger: 'change' }
  ],
  code: captchaEnabled.value ? [
    { required: true, message: '请输入验证码', trigger: 'blur' },
    { len: 4, message: '验证码长度应为4位', trigger: 'blur' }
  ] : []
})

// 处理登录
const handleLogin = async () => {
  try {
    console.log('开始登录流程，表单数据:', {
      username: loginForm.username,
      passwordLength: loginForm.password?.length,
      orgId: loginForm.orgId,
      captchaEnabled: captchaEnabled.value
    })

    // 表单验证
    await loginFormRef.value.validate()
    console.log('表单验证通过')

    loading.value = true

    // 构建登录参数
    const params = {
      username: loginForm.username.trim(),
      password: loginForm.password,
      orgId: loginForm.orgId,
      ...(captchaEnabled.value && {
        code: loginForm.code,
        uuid: loginForm.uuid
      })
    }

    console.log('发送登录请求，参数:', {
      ...params,
      password: '***'
    })

    // 调用登录接口
    const response = await login(params)

    console.log('登录响应:', response)

    if (response.code === 200) {
      // 登录成功
      ElMessage.success('登录成功')

      // 保存用户信息和Token
      userStore.setUserInfo(response.data)
      userStore.setUserToken(response.data.token)

      // 记住密码功能
      if (rememberMe.value) {
        localStorage.setItem('username', loginForm.username)
      } else {
        localStorage.removeItem('username')
      }

      // 跳转到主页面
      router.push('/')
    } else {
      // 登录失败
      console.error('登录失败，响应:', response)
      ElMessage.error(response.message || '登录失败')

      // 如果验证码启用，刷新验证码
      if (captchaEnabled.value) {
        getCaptcha()
      }
    }
  } catch (error) {
    console.error('登录异常:', error)

    // 更详细的错误处理
    let errorMessage = '登录异常，请稍后重试'
    if (error.response) {
      console.error('响应错误:', error.response.data)
      errorMessage = error.response.data?.message || errorMessage
    } else if (error.message) {
      console.error('错误信息:', error.message)
      errorMessage = error.message
    }

    ElMessage.error(errorMessage)

    // 如果验证码启用，刷新验证码
    if (captchaEnabled.value) {
      getCaptcha()
    }
  } finally {
    loading.value = false
  }
}

// 获取验证码
const getCaptcha = () => {
  // TODO: 实现验证码获取逻辑
  console.log('获取验证码')
}

// 初始化组织列表
const initOrganizations = () => {
  organizations.value = [
    { id: 1, orgName: '购物中心总部', orgLevelName: '总部' },
    { id: 1001, orgName: '北京朝阳店', orgLevelName: '门店/项目' },
    { id: 1002, orgName: '上海浦东店', orgLevelName: '门店/项目' },
    { id: 1003, orgName: '深圳南山店', orgLevelName: '门店/项目' },
    { id: 1004, orgName: '广州天河店', orgLevelName: '门店/项目' },
    { id: 1005, orgName: '成都春熙路店', orgLevelName: '门店/项目' }
  ]
  console.log('[Login] 初始化组织列表:', organizations.value.length, '个')
}

// 初始化记住的用户名
const initRememberedUsername = () => {
  const savedUsername = localStorage.getItem('username')
  if (savedUsername) {
    loginForm.username = savedUsername
    rememberMe.value = true
  }
}

// 页面加载时初始化
onMounted(() => {
  initOrganizations()
  initRememberedUsername()
})
</script>

<style lang="scss" scoped>
.login-container {
  min-height: 100vh;
  display: flex;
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
  text-transform: uppercase;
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
  background: white;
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
        background: white;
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
        background: white;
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
      background: white;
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
