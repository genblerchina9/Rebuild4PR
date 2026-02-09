<template>
  <div class="login-container">
    <div class="login-card">
      <div class="login-header">
        <div class="logo">
          <el-icon :size="48" color="#409EFF">
            <House />
          </el-icon>
        </div>
        <h2 class="title">小函</h2>
        <p class="subtitle">XiaoHan System</p>
      </div>

      <el-form
        ref="loginFormRef"
        :model="loginForm"
        :rules="loginRules"
        class="login-form"
        size="large"
      >
        <el-form-item prop="username">
          <el-input
            v-model="loginForm.username"
            placeholder="请输入用户名"
            type="text"
            :prefix-icon="User"
            clearable
            @keyup.enter="handleLogin"
          />
        </el-form-item>

        <el-form-item prop="password">
          <el-input
            v-model="loginForm.password"
            placeholder="请输入密码"
            type="password"
            :prefix-icon="Lock"
            show-password
            clearable
            @keyup.enter="handleLogin"
          />
        </el-form-item>

        <el-form-item prop="orgId">
          <el-select
            v-model="loginForm.orgId"
            placeholder="请选择登录组织"
            :prefix-icon="OfficeBuilding"
            clearable
            style="width: 100%"
            @keyup.enter="handleLogin"
          >
            <el-option
              v-for="org in organizations"
              :key="org.id"
              :label="org.orgName"
              :value="org.id"
            >
              <span style="float: left">{{ org.orgName }}</span>
              <span style="float: right; color: #8492a6; font-size: 13px">{{ org.orgLevelName }}</span>
            </el-option>
          </el-select>
        </el-form-item>

        <el-form-item prop="code" v-if="captchaEnabled">
          <div class="captcha-container">
            <el-input
              v-model="loginForm.code"
              placeholder="请输入验证码"
              :prefix-icon="Key"
              clearable
              @keyup.enter="handleLogin"
              style="flex: 1"
            />
            <div class="captcha-image" @click="getCaptcha">
              <img :src="captchaUrl" alt="验证码" v-if="captchaUrl" />
            </div>
          </div>
        </el-form-item>

        <el-form-item>
          <el-checkbox v-model="rememberMe">
            记住密码
          </el-checkbox>
        </el-form-item>

        <el-form-item>
          <el-button
            type="primary"
            class="login-button"
            :loading="loading"
            @click="handleLogin"
          >
            {{ loading ? '登录中...' : '登 录' }}
          </el-button>
        </el-form-item>
      </el-form>

      <div class="login-footer">
        <p>© 2025 小函 v1.0.0</p>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElLoading } from 'element-plus'
import { User, Lock, Key, House, OfficeBuilding } from '@element-plus/icons-vue'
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
      password: '***' // 隐藏密码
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

    // 如果是验证错误，提取具体字段错误
    if (typeof error === 'object' && error !== null) {
      console.error('字段验证错误:', error)
      const firstErrorKey = Object.keys(error)[0]
      if (firstErrorKey) {
        errorMessage = `${firstErrorKey}字段验证失败`
      }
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
  // loginForm.uuid = generateUUID()
  // captchaUrl.value = `${import.meta.env.VITE_APP_BASE_API}/captcha?uuid=${loginForm.uuid}`
  console.log('获取验证码')
}

// 初始化组织列表
const initOrganizations = () => {
  // 使用数据库中的真实组织数据
  // 注意：这些是当前数据库中实际存在的组织ID
  // 只显示总部（Level 1）和门店/项目（Level 2）的组织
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

  // 根据配置决定是否启用验证码
  // captchaEnabled.value = import.meta.env.VITE_APP_CAPTCHA_ENABLED === 'true'
  // if (captchaEnabled.value) {
  //   getCaptcha()
  // }
})
</script>

<style lang="scss" scoped>
.login-container {
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  padding: 20px;
}

.login-card {
  width: 100%;
  max-width: 400px;
  background: rgba(255, 255, 255, 0.95);
  backdrop-filter: blur(10px);
  border-radius: 16px;
  box-shadow: 0 8px 32px rgba(0, 0, 0, 0.1);
  padding: 40px 30px;
  text-align: center;
}

.login-header {
  margin-bottom: 30px;

  .logo {
    width: 64px;
    height: 64px;
    margin-bottom: 16px;
    display: flex;
    align-items: center;
    justify-content: center;
  }

  .title {
    font-size: 24px;
    font-weight: 600;
    color: #333;
    margin: 0 0 8px 0;
  }

  .subtitle {
    font-size: 14px;
    color: #666;
    margin: 0;
  }
}

.login-form {
  .el-form-item {
    margin-bottom: 24px;
  }

  .captcha-container {
    display: flex;
    align-items: center;
    gap: 12px;

    .captcha-image {
      width: 100px;
      height: 40px;
      border: 1px solid #dcdfe6;
      border-radius: 4px;
      cursor: pointer;
      display: flex;
      align-items: center;
      justify-content: center;
      background: #f5f7fa;

      img {
        width: 100%;
        height: 100%;
        border-radius: 4px;
      }

      &:hover {
        border-color: #409eff;
      }
    }
  }

  .login-button {
    width: 100%;
    height: 44px;
    font-size: 16px;
    font-weight: 600;
    letter-spacing: 2px;
  }
}

.login-footer {
  margin-top: 24px;
  padding-top: 20px;
  border-top: 1px solid #f0f0f0;

  p {
    font-size: 12px;
    color: #999;
    margin: 0;
  }
}

/* 响应式设计 */
@media (max-width: 480px) {
  .login-card {
    padding: 30px 20px;
  }

  .login-header {
    .title {
      font-size: 20px;
    }
  }
}

/* 动画效果 */
.login-card {
  animation: slideInUp 0.6s ease-out;
}

@keyframes slideInUp {
  from {
    opacity: 0;
    transform: translateY(30px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}
</style>