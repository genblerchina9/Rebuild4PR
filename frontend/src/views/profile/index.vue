<template>
  <div class="profile-container">
    <div class="profile-layout">
      <!-- 左侧用户卡片 -->
      <div class="user-card">
        <div class="avatar-section">
          <div class="avatar-wrapper" @click="triggerUpload">
            <img v-if="userStore.avatar" :src="avatarUrl" class="avatar-img" />
            <div v-else class="avatar-placeholder">
              <Icon name="User" :size="40" />
            </div>
            <div class="avatar-overlay">
              <Icon name="Camera" :size="18" />
              <span>{{ t('profile.changeAvatar') }}</span>
            </div>
          </div>
          <input
            ref="fileInputRef"
            type="file"
            accept="image/*"
            style="display: none"
            @change="handleAvatarChange"
          />
        </div>
        <div class="user-info">
          <h3 class="user-name">{{ userStore.displayName }}</h3>
          <p class="user-role">{{ userStore.roles.join(', ') }}</p>
        </div>
        <div class="user-meta">
          <div class="meta-item">
            <Icon name="Building" :size="14" />
            <span>{{ userStore.orgName || '-' }}</span>
          </div>
          <div class="meta-item">
            <Icon name="AtSign" :size="14" />
            <span>{{ userStore.username }}</span>
          </div>
        </div>
      </div>

      <!-- 右侧内容区 -->
      <div class="content-card">
        <el-tabs v-model="activeTab">
          <!-- 基本信息 -->
          <el-tab-pane :label="t('profile.basicInfo')" name="basic">
            <el-form
              ref="basicFormRef"
              :model="basicForm"
              :rules="basicRules"
              label-width="100px"
              class="profile-form"
            >
              <el-form-item :label="t('profile.username')">
                <el-input :model-value="userStore.username" disabled />
              </el-form-item>
              <el-form-item :label="t('profile.realname')" prop="realname">
                <el-input v-model="basicForm.realname" :placeholder="t('common.inputPlaceholder')" />
              </el-form-item>
              <el-form-item :label="t('profile.gender')" prop="sex">
                <el-radio-group v-model="basicForm.sex">
                  <el-radio value="0">{{ t('profile.genderMale') }}</el-radio>
                  <el-radio value="1">{{ t('profile.genderFemale') }}</el-radio>
                  <el-radio value="2">{{ t('profile.genderUnknown') }}</el-radio>
                </el-radio-group>
              </el-form-item>
              <el-form-item :label="t('profile.email')" prop="email">
                <el-input v-model="basicForm.email" :placeholder="t('common.inputPlaceholder')" />
              </el-form-item>
              <el-form-item :label="t('profile.phone')" prop="phone">
                <el-input v-model="basicForm.phone" :placeholder="t('common.inputPlaceholder')" />
              </el-form-item>
              <el-form-item :label="t('profile.org')">
                <el-input :model-value="userStore.orgName || '-'" disabled />
              </el-form-item>
              <el-form-item>
                <el-button type="primary" :loading="basicLoading" @click="handleSaveBasic">
                  {{ t('common.save') }}
                </el-button>
              </el-form-item>
            </el-form>
          </el-tab-pane>

          <!-- 修改密码 -->
          <el-tab-pane :label="t('profile.changePassword')" name="password" :disabled="isAdmin">
            <div v-if="isAdmin" class="admin-password-tip">
              <Icon name="Info" :size="16" />
              <span>{{ t('profile.adminCannotChangePassword') }}</span>
            </div>
            <template v-else>
            <el-form
              ref="pwdFormRef"
              :model="pwdForm"
              :rules="pwdRules"
              label-width="120px"
              class="profile-form"
            >
              <el-form-item :label="t('profile.currentPassword')" prop="oldPassword">
                <el-input
                  v-model="pwdForm.oldPassword"
                  type="password"
                  show-password
                  :placeholder="t('profile.currentPasswordRequired')"
                />
              </el-form-item>
              <el-form-item :label="t('profile.newPassword')" prop="newPassword">
                <el-input
                  v-model="pwdForm.newPassword"
                  type="password"
                  show-password
                  :placeholder="t('profile.newPasswordRequired')"
                />
                <!-- 密码强度指示器 -->
                <div v-if="pwdForm.newPassword" class="password-strength">
                  <span class="strength-label">{{ t('profile.passwordStrength') }}:</span>
                  <div class="strength-bar">
                    <div
                      class="strength-fill"
                      :style="{ width: strengthPercent + '%' }"
                      :class="strengthClass"
                    />
                  </div>
                  <span class="strength-text" :class="strengthClass">{{ strengthText }}</span>
                </div>
                <div class="password-rule">{{ t('profile.passwordRule') }}</div>
              </el-form-item>
              <el-form-item :label="t('profile.confirmPassword')" prop="confirmPassword">
                <el-input
                  v-model="pwdForm.confirmPassword"
                  type="password"
                  show-password
                  :placeholder="t('profile.confirmPasswordRequired')"
                />
              </el-form-item>
              <el-form-item>
                <el-button type="primary" :loading="pwdLoading" @click="handleChangePassword">
                  {{ t('common.submit') }}
                </el-button>
              </el-form-item>
            </el-form>
            </template>
          </el-tab-pane>
        </el-tabs>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useI18n } from 'vue-i18n'
import { ElMessage } from 'element-plus'
import { useUserStore } from '@/stores/user'
import { useRouter } from 'vue-router'
import { updateProfile, changePassword, uploadAvatar } from '@/api/profile'
import Icon from '@/components/Icon/index.vue'

const { t } = useI18n()
const userStore = useUserStore()
const router = useRouter()

const activeTab = ref('basic')
const basicFormRef = ref()
const pwdFormRef = ref()
const fileInputRef = ref()
const basicLoading = ref(false)
const pwdLoading = ref(false)

const isAdmin = computed(() => userStore.username === 'admin')

// 基本信息表单
const basicForm = ref({
  realname: '',
  email: '',
  phone: '',
  sex: '2'
})

// 密码表单
const pwdForm = ref({
  oldPassword: '',
  newPassword: '',
  confirmPassword: ''
})

// 头像URL计算（处理相对/绝对路径）
const avatarUrl = computed(() => {
  const av = userStore.avatar
  if (!av) return ''
  if (av.startsWith('http')) return av
  const base = import.meta.env.VITE_API_BASE_URL || ''
  return base.replace(/\/api$/, '') + av
})

// 初始化表单数据
onMounted(() => {
  basicForm.value.realname = userStore.realname || ''
  basicForm.value.email = userStore.email || ''
  basicForm.value.phone = userStore.phone || ''
  basicForm.value.sex = userStore.sex || '2'
})

// 表单校验规则
const basicRules = computed(() => ({
  email: [
    { type: 'email', message: t('profile.email') + ' format invalid', trigger: 'blur' }
  ]
}))

const pwdRules = computed(() => ({
  oldPassword: [
    { required: true, message: t('profile.currentPasswordRequired'), trigger: 'blur' }
  ],
  newPassword: [
    { required: true, message: t('profile.newPasswordRequired'), trigger: 'blur' },
    { min: 8, max: 32, message: t('profile.passwordRule'), trigger: 'blur' }
  ],
  confirmPassword: [
    { required: true, message: t('profile.confirmPasswordRequired'), trigger: 'blur' },
    {
      validator: (rule, value, callback) => {
        if (value !== pwdForm.value.newPassword) {
          callback(new Error(t('profile.passwordMismatch')))
        } else {
          callback()
        }
      },
      trigger: 'blur'
    }
  ]
}))

// 密码强度计算
const strengthPercent = computed(() => {
  const pwd = pwdForm.value.newPassword
  if (!pwd) return 0
  let score = 0
  if (pwd.length >= 8) score += 25
  if (/[A-Z]/.test(pwd)) score += 20
  if (/[a-z]/.test(pwd)) score += 15
  if (/[0-9]/.test(pwd)) score += 20
  if (/[!@#$%^&*()_+\-=\[\]{};':"\\|,.<>\/?]/.test(pwd)) score += 20
  return Math.min(100, score)
})

const strengthClass = computed(() => {
  const p = strengthPercent.value
  if (p >= 80) return 'strong'
  if (p >= 60) return 'medium'
  if (p >= 40) return 'low'
  return 'weak'
})

const strengthText = computed(() => {
  const p = strengthPercent.value
  if (p >= 80) return t('profile.strengthStrong')
  if (p >= 60) return t('profile.strengthMedium')
  if (p >= 40) return t('profile.strengthLow')
  return t('profile.strengthWeak')
})

// 保存基本信息
async function handleSaveBasic() {
  const valid = await basicFormRef.value?.validate().catch(() => false)
  if (!valid) return
  basicLoading.value = true
  try {
    await updateProfile(basicForm.value)
    // 刷新 store 中的用户信息
    await userStore.getInfo()
    ElMessage.success(t('profile.profileUpdated'))
  } catch (e) {
    // request.js 已处理错误提示
  } finally {
    basicLoading.value = false
  }
}

// 修改密码
async function handleChangePassword() {
  const valid = await pwdFormRef.value?.validate().catch(() => false)
  if (!valid) return
  pwdLoading.value = true
  try {
    await changePassword({
      oldPassword: pwdForm.value.oldPassword,
      newPassword: pwdForm.value.newPassword
    })
    ElMessage.success(t('profile.passwordChanged'))
    // 密码修改成功后登出
    setTimeout(async () => {
      await userStore.logout()
      router.push('/login')
    }, 1500)
  } catch (e) {
    // request.js 已处理错误提示
  } finally {
    pwdLoading.value = false
  }
}

// 头像上传
function triggerUpload() {
  fileInputRef.value?.click()
}

async function handleAvatarChange(e) {
  const file = e.target.files?.[0]
  if (!file) return
  try {
    const { data } = await uploadAvatar(file)
    // 更新头像
    await updateProfile({ avatar: data.url })
    await userStore.getInfo()
    ElMessage.success(t('profile.avatarUpdated'))
  } catch (err) {
    ElMessage.error(t('profile.avatarUploadFailed'))
  } finally {
    // 清空 input 以允许再次选择同一文件
    if (fileInputRef.value) fileInputRef.value.value = ''
  }
}
</script>

<style lang="scss" scoped>
.profile-container {
  max-width: 960px;
  margin: 0 auto;
}

.profile-layout {
  display: grid;
  grid-template-columns: 280px 1fr;
  gap: 20px;

  @media (max-width: 768px) {
    grid-template-columns: 1fr;
  }
}

/* 左侧用户卡片 */
.user-card {
  background: var(--bg-card, #fff);
  border-radius: var(--radius-base, 8px);
  border: 1px solid var(--border-light, var(--border-light));
  padding: 32px 24px;
  text-align: center;
}

.avatar-section {
  margin-bottom: 20px;
}

.avatar-wrapper {
  width: 100px;
  height: 100px;
  border-radius: 50%;
  margin: 0 auto;
  position: relative;
  cursor: pointer;
  overflow: hidden;
  border: 3px solid var(--border-light, var(--border-light));
  transition: border-color 0.3s;

  &:hover {
    border-color: var(--primary, #1a365d);

    .avatar-overlay {
      opacity: 1;
    }
  }
}

.avatar-img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.avatar-placeholder {
  width: 100%;
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
  background: var(--bg-page, #f5f7fa);
  color: var(--text-placeholder, #c0c4cc);
}

.avatar-overlay {
  position: absolute;
  inset: 0;
  background: rgba(0, 0, 0, 0.5);
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 4px;
  opacity: 0;
  transition: opacity 0.3s;
  color: #fff;

  span {
    font-size: 12px;
  }
}

.user-info {
  margin-bottom: 16px;

  .user-name {
    font-size: 18px;
    font-weight: 600;
    color: var(--text-primary, #303133);
    margin: 0 0 4px;
  }

  .user-role {
    font-size: 13px;
    color: var(--text-secondary, #909399);
    margin: 0;
  }
}

.user-meta {
  border-top: 1px solid var(--border-lighter, #f0f0f0);
  padding-top: 16px;
  display: flex;
  flex-direction: column;
  gap: 10px;

  .meta-item {
    display: flex;
    align-items: center;
    gap: 8px;
    font-size: 13px;
    color: var(--text-secondary, #909399);
    justify-content: center;
  }
}

/* 右侧内容区 */
.content-card {
  background: var(--bg-card, #fff);
  border-radius: var(--radius-base, 8px);
  border: 1px solid var(--border-light, var(--border-light));
  padding: 24px;
}

.profile-form {
  max-width: 480px;
  padding-top: 16px;
}

/* 密码强度指示器 */
.password-strength {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-top: 8px;
  width: 100%;

  .strength-label {
    font-size: 12px;
    color: var(--text-secondary, #909399);
    white-space: nowrap;
  }

  .strength-bar {
    flex: 1;
    height: 6px;
    background: var(--border-lighter, #f0f0f0);
    border-radius: 3px;
    overflow: hidden;
  }

  .strength-fill {
    height: 100%;
    border-radius: 3px;
    transition: width 0.3s, background 0.3s;

    &.weak { background: #f56c6c; }
    &.low { background: #e6a23c; }
    &.medium { background: #409eff; }
    &.strong { background: #67c23a; }
  }

  .strength-text {
    font-size: 12px;
    font-weight: 500;
    white-space: nowrap;

    &.weak { color: #f56c6c; }
    &.low { color: #e6a23c; }
    &.medium { color: var(--primary); }
    &.strong { color: #67c23a; }
  }
}

.password-rule {
  font-size: 12px;
  color: var(--text-placeholder, #c0c4cc);
  margin-top: 6px;
  line-height: 1.4;
}

.admin-password-tip {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 24px 0;
  color: var(--text-secondary);
  font-size: 14px;
}
</style>
