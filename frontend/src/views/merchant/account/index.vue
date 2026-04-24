<template>
  <div class="page-container">
    <!-- 搜索条件 -->
    <el-form :model="queryParams" ref="queryFormRef" :inline="true" v-show="showSearch" label-width="80px">
      <el-form-item :label="t('merchant.info.keyword')" prop="keyword">
        <el-input
          v-model="queryParams.keyword"
          :placeholder="t('merchant.account.keywordPlaceholder')"
          clearable
          @keyup.enter="handleQuery"
        />
      </el-form-item>
      <el-form-item :label="t('merchant.info.merchantStatus')" prop="merchantStatus">
        <el-select v-model="queryParams.merchantStatus" :placeholder="t('common.all')" clearable style="width: 140px">
          <el-option
            v-for="item in merchantStatusOptions"
            :key="item.value"
            :label="item.label"
            :value="item.value"
          />
        </el-select>
      </el-form-item>
      <el-form-item>
        <el-button type="primary" @click="handleQuery">
          <Search class="el-icon--left" />{{ t('common.search') }}
        </el-button>
        <el-button @click="resetQuery">
          <RefreshCw class="el-icon--left" />{{ t('common.reset') }}
        </el-button>
      </el-form-item>
    </el-form>

    <!-- 操作按钮 -->
    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5">
        <el-button @click="showSearch = !showSearch">
          {{ showSearch ? t('merchant.common.hideSearch') : t('merchant.common.showSearch') }}
        </el-button>
      </el-col>
    </el-row>

    <!-- 数据表格（带展开行） -->
    <el-table v-loading="loading" :data="merchantList" border stripe row-key="merchantId">
      <el-table-column type="expand">
        <template #default="{ row }">
          <div class="expand-content">
            <template v-if="row.accounts && row.accounts.length > 0">
              <el-table :data="row.accounts" border size="small" class="inner-table">
                <el-table-column :label="t('merchant.account.username')" prop="username" min-width="120" />
                <el-table-column :label="t('merchant.account.realname')" prop="realname" min-width="100" />
                <el-table-column :label="t('merchant.account.phone')" prop="phone" min-width="120" />
                <el-table-column :label="t('merchant.account.userType')" width="100" align="center">
                  <template #default="scope">
                    <el-tag v-if="scope.row.userType === 'STAFF'" type="warning" size="small">{{ t('merchant.account.staffAndMerchant') }}</el-tag>
                    <el-tag v-else size="small">{{ t('merchant.account.merchantOnly') }}</el-tag>
                  </template>
                </el-table-column>
                <el-table-column :label="t('merchant.account.wxAccount')" width="180" align="center">
                  <template #default="scope">
                    <div v-if="scope.row.wxBound" class="wx-account">
                      <el-avatar v-if="scope.row.wxAvatar" :src="scope.row.wxAvatar" :size="32" />
                      <el-avatar v-else :size="32" class="wx-avatar-default">
                        <User />
                      </el-avatar>
                      <span class="wx-nickname">{{ scope.row.wxNickname || '-' }}</span>
                    </div>
                    <el-tag v-else type="info" size="small">{{ t('merchant.account.wxBoundNo') }}</el-tag>
                  </template>
                </el-table-column>
                <el-table-column :label="t('common.status')" width="100" align="center">
                  <template #default="scope">
                    <el-switch
                      v-model="scope.row.status"
                      :active-value="1"
                      :inactive-value="0"
                      @change="handleToggleStatus(scope.row)"
                      v-hasPermi="['merchant:account:edit']"
                    />
                  </template>
                </el-table-column>
                <el-table-column :label="t('common.createTime')" prop="createTime" min-width="160">
                  <template #default="scope">
                    {{ formatDateTime(scope.row.createTime) }}
                  </template>
                </el-table-column>
                <el-table-column :label="t('merchant.account.lastLogin')" prop="loginDate" min-width="160">
                  <template #default="scope">
                    {{ scope.row.loginDate ? formatDateTime(scope.row.loginDate) : '-' }}
                  </template>
                </el-table-column>
                <el-table-column :label="t('common.operation')" width="180" align="center">
                  <template #default="scope">
                    <el-button
                      link
                      type="warning"
                      @click="handleUnbind(scope.row)"
                      v-hasPermi="['merchant:account:unbind']"
                    >{{ t('merchant.account.unbind') }}</el-button>
                    <el-button
                      link
                      type="primary"
                      @click="handleResetPassword(scope.row)"
                      v-hasPermi="['merchant:account:resetPwd']"
                    >{{ t('merchant.account.resetPassword') }}</el-button>
                  </template>
                </el-table-column>
              </el-table>
            </template>
            <el-empty v-else :description="t('merchant.account.noAccounts')" :image-size="60" />
          </div>
        </template>
      </el-table-column>
      <el-table-column :label="t('merchant.account.merchantName')" prop="merchantName" min-width="160" show-overflow-tooltip />
      <el-table-column :label="t('merchant.info.merchantCode')" prop="merchantCode" min-width="120" show-overflow-tooltip />
      <el-table-column :label="t('merchant.info.contactPerson')" prop="contactPerson" min-width="100" />
      <el-table-column :label="t('merchant.info.contactPhone')" prop="contactPhone" min-width="120" />
      <el-table-column :label="t('merchant.info.merchantStatus')" prop="merchantStatus" width="100" align="center">
        <template #default="scope">
          <el-tag v-if="scope.row.merchantStatus" :type="getMerchantStatusTag(scope.row.merchantStatus)" size="small">
            {{ getMerchantStatusLabel(scope.row.merchantStatus) }}
          </el-tag>
          <span v-else>-</span>
        </template>
      </el-table-column>
      <el-table-column :label="t('merchant.account.accountCount')" width="100" align="center">
        <template #default="scope">
          <el-tag :type="scope.row.accounts && scope.row.accounts.length > 0 ? 'success' : 'info'" size="small">
            {{ scope.row.accounts ? scope.row.accounts.length : 0 }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column :label="t('common.operation')" width="200" align="center">
        <template #default="scope">
          <el-button
            link
            type="primary"
            @click="handleAddAccount(scope.row)"
            v-hasPermi="['merchant:account:add']"
          >{{ t('merchant.account.addAccount') }}</el-button>
          <el-button
            link
            type="success"
            @click="handleBindAccount(scope.row)"
            v-hasPermi="['merchant:account:add']"
          >{{ t('merchant.account.bindExisting') }}</el-button>
        </template>
      </el-table-column>
    </el-table>

    <!-- 分页 -->
    <el-pagination
      class="mt10"
      v-model:current-page="queryParams.page"
      v-model:page-size="queryParams.size"
      :page-sizes="[10, 20, 50]"
      layout="total, sizes, prev, pager, next, jumper"
      :total="total"
      @size-change="getList"
      @current-change="getList"
    />

    <!-- 新增账号对话框 -->
    <el-dialog
      v-model="addDialogVisible"
      :title="t('merchant.account.addAccount')"
      width="450px"
      :close-on-click-modal="false"
    >
      <el-form ref="addFormRef" :model="addForm" :rules="addRules" label-width="80px">
        <el-form-item :label="t('merchant.account.merchantName')">
          <el-input :model-value="currentMerchant.merchantName" disabled />
        </el-form-item>
        <el-form-item :label="t('merchant.account.phone')" prop="phone">
          <el-input v-model="addForm.phone" :placeholder="t('merchant.account.phonePlaceholder')" maxlength="11" />
        </el-form-item>
        <el-form-item :label="t('merchant.account.realname')" prop="realname">
          <el-input v-model="addForm.realname" :placeholder="t('merchant.account.realnamePlaceholder')" maxlength="10" />
        </el-form-item>
        <el-form-item :label="t('common.remark')">
          <el-input v-model="addForm.remark" type="textarea" :rows="2" :placeholder="t('merchant.account.remarkPlaceholder')" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="addDialogVisible = false">{{ t('common.cancel') }}</el-button>
        <el-button type="primary" :loading="addLoading" @click="submitAdd">{{ t('common.confirm') }}</el-button>
      </template>
    </el-dialog>

    <!-- 密码展示对话框 -->
    <el-dialog
      v-model="passwordDialogVisible"
      :title="t('merchant.account.passwordDialogTitle')"
      width="420px"
      :close-on-click-modal="false"
    >
      <el-alert :title="t('merchant.account.passwordTip')" type="warning" :closable="false" show-icon class="mb10" />
      <el-descriptions :column="1" border>
        <el-descriptions-item :label="t('merchant.account.username')">
          {{ passwordInfo.username }}
        </el-descriptions-item>
        <el-descriptions-item :label="t('merchant.account.generatedPassword')">
          <span style="font-weight: bold; font-size: 16px; letter-spacing: 2px; color: #e6a23c;">{{ passwordInfo.password }}</span>
        </el-descriptions-item>
      </el-descriptions>
      <template #footer>
        <el-button type="primary" @click="copyPassword">
          <Copy :size="14" class="el-icon--left" />{{ t('merchant.account.copyPassword') }}
        </el-button>
        <el-button @click="passwordDialogVisible = false">{{ t('common.close') }}</el-button>
      </template>
    </el-dialog>
    <!-- 绑定已有账号对话框 -->
    <el-dialog
      v-model="bindDialogVisible"
      :title="t('merchant.account.bindExisting')"
      width="600px"
      :close-on-click-modal="false"
    >
      <div class="mb10">
        <span style="font-weight: 500;">{{ t('merchant.account.merchantName') }}：</span>
        <span>{{ bindMerchant.merchantName }}</span>
      </div>
      <div style="display: flex; gap: 8px; margin-bottom: 12px;">
        <el-input
          v-model="searchKeyword"
          :placeholder="t('merchant.account.searchUserPlaceholder')"
          clearable
          @keyup.enter="doSearchUsers"
        />
        <el-button type="primary" :loading="searchLoading" @click="doSearchUsers">{{ t('common.search') }}</el-button>
      </div>
      <el-table
        :data="searchUserList"
        border
        size="small"
        max-height="300"
        highlight-current-row
        @current-change="handleSelectUser"
        v-loading="searchLoading"
      >
        <el-table-column prop="username" :label="t('merchant.account.username')" width="140" />
        <el-table-column prop="realname" :label="t('merchant.account.realname')" width="120" />
        <el-table-column prop="phone" :label="t('merchant.account.phone')" width="130" />
        <el-table-column :label="t('merchant.account.userType')" width="100" align="center">
          <template #default="scope">
            <el-tag v-if="scope.row.userType === 'STAFF'" size="small">{{ t('merchant.account.staffAndMerchant') }}</el-tag>
            <el-tag v-else type="info" size="small">-</el-tag>
          </template>
        </el-table-column>
      </el-table>
      <div v-if="searchUserList.length === 0 && searchDone" style="text-align: center; color: #999; padding: 20px 0;">
        {{ t('merchant.account.noSearchResult') }}
      </div>
      <template #footer>
        <el-button @click="bindDialogVisible = false">{{ t('common.cancel') }}</el-button>
        <el-button type="primary" :loading="bindLoading" :disabled="!selectedUser" @click="submitBind">
          {{ selectedUser ? t('merchant.account.confirmBind') + '：' + (selectedUser.realname || selectedUser.username) : t('merchant.account.confirmBind') }}
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { useI18n } from 'vue-i18n'
import { ElMessage, ElMessageBox } from 'element-plus'
import { User } from 'lucide-vue-next'
import {
  getMerchantAccountPage,
  addMerchantAccount,
  unbindMerchantAccount,
  resetMerchantPassword,
  toggleMerchantAccountStatus,
  searchBindableUsers,
  bindExistingAccount
} from '@/api/merchant/merchantAccount'

const { t } = useI18n()

// === 搜索与列表 ===
const showSearch = ref(true)
const loading = ref(false)
const merchantList = ref([])
const total = ref(0)
const queryFormRef = ref(null)
const queryParams = reactive({
  page: 1,
  size: 10,
  keyword: '',
  merchantStatus: ''
})

const merchantStatusOptions = computed(() => [
  { label: t('merchant.info.statusPotential'), value: 'POTENTIAL' },
  { label: t('merchant.info.statusIntention'), value: 'INTENTION' },
  { label: t('merchant.info.statusSigned'), value: 'SIGNED' }
])

function getMerchantStatusLabel(value) {
  const opt = merchantStatusOptions.value.find(item => item.value === value)
  return opt ? opt.label : value
}

function getMerchantStatusTag(value) {
  const map = { POTENTIAL: 'info', INTENTION: 'warning', SIGNED: 'success' }
  return map[value] || 'info'
}

function formatDateTime(dateStr) {
  if (!dateStr) return '-'
  const d = new Date(dateStr)
  const pad = n => String(n).padStart(2, '0')
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())} ${pad(d.getHours())}:${pad(d.getMinutes())}:${pad(d.getSeconds())}`
}

function getList() {
  loading.value = true
  getMerchantAccountPage(queryParams).then(response => {
    merchantList.value = response.data?.records || []
    total.value = Number(response.data?.total) || 0
  }).catch(() => {
    merchantList.value = []
    total.value = 0
  }).finally(() => {
    loading.value = false
  })
}

function handleQuery() {
  queryParams.page = 1
  getList()
}

function resetQuery() {
  queryParams.keyword = ''
  queryParams.merchantStatus = ''
  handleQuery()
}

// === 新增账号 ===
const addDialogVisible = ref(false)
const addLoading = ref(false)
const addFormRef = ref(null)
const currentMerchant = reactive({ merchantId: null, merchantName: '' })
const addForm = reactive({
  merchantId: null,
  phone: '',
  realname: '',
  remark: ''
})
const addRules = {
  phone: [
    { required: true, message: t('merchant.account.phonePlaceholder'), trigger: 'blur' },
    { pattern: /^1[3-9]\d{9}$/, message: t('merchant.info.phoneInvalid'), trigger: 'blur' }
  ],
  realname: [
    { required: true, message: t('merchant.account.realnamePlaceholder'), trigger: 'blur' },
    { min: 2, max: 10, message: '长度2-10个字符', trigger: 'blur' }
  ]
}

function handleAddAccount(row) {
  currentMerchant.merchantId = row.merchantId
  currentMerchant.merchantName = row.merchantName
  addForm.merchantId = row.merchantId
  addForm.phone = ''
  addForm.realname = ''
  addForm.remark = ''
  addDialogVisible.value = true
}

function submitAdd() {
  addFormRef.value.validate(valid => {
    if (!valid) return
    addLoading.value = true
    addMerchantAccount(addForm).then(response => {
      addDialogVisible.value = false
      const reused = response.data?.reused === 'true'
      if (reused) {
        // 复用已有账号，不展示密码
        ElMessage.success(t('merchant.account.reusedSuccess'))
      } else {
        // 新建账号，展示密码
        ElMessage.success(t('merchant.account.addSuccess'))
        passwordInfo.username = response.data?.username || addForm.phone
        passwordInfo.password = response.data?.password || ''
        passwordDialogVisible.value = true
      }
      getList()
    }).catch(() => {}).finally(() => {
      addLoading.value = false
    })
  })
}

// === 密码展示 ===
const passwordDialogVisible = ref(false)
const passwordInfo = reactive({ username: '', password: '' })

function copyPassword() {
  if (navigator.clipboard) {
    navigator.clipboard.writeText(passwordInfo.password).then(() => {
      ElMessage.success(t('merchant.account.copiedSuccess'))
    })
  } else {
    // fallback
    const textarea = document.createElement('textarea')
    textarea.value = passwordInfo.password
    document.body.appendChild(textarea)
    textarea.select()
    document.execCommand('copy')
    document.body.removeChild(textarea)
    ElMessage.success(t('merchant.account.copiedSuccess'))
  }
}

// === 解绑 ===
function handleUnbind(row) {
  ElMessageBox.confirm(
    t('merchant.account.unbindConfirm'),
    t('merchant.common.warning'),
    { confirmButtonText: t('common.confirm'), cancelButtonText: t('common.cancel'), type: 'warning' }
  ).then(() => {
    return unbindMerchantAccount(row.userId)
  }).then(() => {
    ElMessage.success(t('merchant.account.unbindSuccess'))
    getList()
  }).catch(() => {})
}

// === 重置密码 ===
function handleResetPassword(row) {
  ElMessageBox.confirm(
    t('merchant.account.resetPasswordConfirm'),
    t('merchant.common.warning'),
    { confirmButtonText: t('common.confirm'), cancelButtonText: t('common.cancel'), type: 'warning' }
  ).then(() => {
    return resetMerchantPassword(row.userId)
  }).then(response => {
    ElMessage.success(t('merchant.account.resetSuccess'))
    passwordInfo.username = row.username
    passwordInfo.password = response.data?.password || ''
    passwordDialogVisible.value = true
  }).catch(() => {})
}

// === 启用/禁用 ===
function handleToggleStatus(row) {
  toggleMerchantAccountStatus(row.userId, row.status).then(() => {
    ElMessage.success(row.status === 1 ? t('merchant.account.enableSuccess') : t('merchant.account.disableSuccess'))
  }).catch(() => {
    // 回滚 switch 状态
    row.status = row.status === 1 ? 0 : 1
  })
}

// === 绑定已有账号 ===
const bindDialogVisible = ref(false)
const bindLoading = ref(false)
const searchLoading = ref(false)
const searchKeyword = ref('')
const searchUserList = ref([])
const selectedUser = ref(null)
const searchDone = ref(false)
const bindMerchant = reactive({ merchantId: null, merchantName: '' })

function handleBindAccount(row) {
  bindMerchant.merchantId = row.merchantId
  bindMerchant.merchantName = row.merchantName
  searchKeyword.value = ''
  searchUserList.value = []
  selectedUser.value = null
  searchDone.value = false
  bindDialogVisible.value = true
}

function doSearchUsers() {
  if (!searchKeyword.value || searchKeyword.value.trim().length < 2) {
    ElMessage.warning(t('merchant.account.searchMinLength'))
    return
  }
  searchLoading.value = true
  selectedUser.value = null
  searchBindableUsers(searchKeyword.value.trim()).then(response => {
    searchUserList.value = response.data || []
    searchDone.value = true
  }).catch(() => {
    searchUserList.value = []
    searchDone.value = true
  }).finally(() => {
    searchLoading.value = false
  })
}

function handleSelectUser(row) {
  selectedUser.value = row
}

function submitBind() {
  if (!selectedUser.value) return
  bindLoading.value = true
  bindExistingAccount({
    merchantId: bindMerchant.merchantId,
    userId: selectedUser.value.userId
  }).then(() => {
    bindDialogVisible.value = false
    ElMessage.success(t('merchant.account.bindSuccess'))
    getList()
  }).catch(() => {}).finally(() => {
    bindLoading.value = false
  })
}

onMounted(() => {
  getList()
})
</script>

<style scoped>
.expand-content {
  padding: 12px 24px;
}
.inner-table {
  width: 100%;
}
.mt10 {
  margin-top: 10px;
}
.wx-account {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
}
.wx-nickname {
  font-size: 13px;
  color: var(--el-text-color-regular);
  max-width: 120px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.wx-avatar-default {
  background-color: var(--el-fill-color-light);
  color: var(--el-text-color-secondary);
}
.mb10 {
  margin-bottom: 10px;
}
.mb8 {
  margin-bottom: 8px;
}
</style>
