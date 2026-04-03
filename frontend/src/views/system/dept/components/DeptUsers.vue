<template>
  <el-dialog
    :title="t('systemMgmt.dept.deptUsersTitle', { name: dept?.deptName })"
    :model-value="modelValue"
    @update:model-value="handleClose"
    width="800px"
    append-to-body
    destroy-on-close
    :close-on-click-modal="false"
  >
    <div class="dept-users-content">
      <div class="dept-info">
        <el-descriptions :column="3" border>
          <el-descriptions-item :label="t('systemMgmt.dept.deptName')">
            {{ dept?.deptName }}
          </el-descriptions-item>
          <el-descriptions-item :label="t('systemMgmt.dept.deptCode')">
            {{ dept?.deptCode || t('systemMgmt.dept.notSet') }}
          </el-descriptions-item>
          <el-descriptions-item :label="t('systemMgmt.dept.leader')">
            {{ dept?.leader || t('systemMgmt.dept.notSet') }}
          </el-descriptions-item>
        </el-descriptions>
      </div>

      <div class="toolbar">
        <div class="search-box">
          <el-input
            v-model="searchKeyword"
            :placeholder="t('systemMgmt.dept.searchUserPlaceholder')"
            clearable
            @keyup.enter="handleSearch"
            style="width: 200px;"
          >
            <template #prefix>
              <Icon name="Search" :size="16" />
            </template>
          </el-input>
          <el-button type="primary" @click="handleSearch">
            <Icon name="Search" :size="16" />
            {{ t('common.search') }}
          </el-button>
        </div>
      </div>

      <el-table
        :data="filteredUserList"
        v-loading="loading"
        stripe
        height="400px"
      >
        <el-table-column prop="username" :label="t('systemMgmt.user.username')" width="120" />
        <el-table-column prop="realname" :label="t('systemMgmt.user.realname')" width="120" show-overflow-tooltip />
        <el-table-column prop="email" :label="t('common.email')" width="180" show-overflow-tooltip />
        <el-table-column prop="phone" :label="t('common.phone')" width="130" />
        <el-table-column prop="status" :label="t('common.status')" width="100" align="center">
          <template #default="{ row }">
            <el-tag :type="row.status === 1 ? 'success' : 'danger'">
              {{ row.status === 1 ? t('systemMgmt.common.statusNormal') : t('systemMgmt.common.statusDisabled') }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createTime" :label="t('systemMgmt.dept.joinTime')" width="180" />
        <el-table-column :label="t('common.operation')" width="80" fixed="right" align="center">
          <template #default="{ row }">
            <div class="op-cell">
              <el-button link type="primary" size="small" @click="handleViewUser(row)">{{ t('common.detail') }}</el-button>
            </div>
          </template>
        </el-table-column>
      </el-table>

      <div class="pagination">
        <el-pagination
          v-model:current-page="currentPage"
          v-model:page-size="pageSize"
          :page-sizes="[10, 20, 50, 100]"
          :total="total"
          layout="total, sizes, prev, pager, next, jumper"
          @size-change="handleSizeChange"
          @current-change="handleCurrentChange"
        />
      </div>
    </div>
  </el-dialog>

  <!-- User detail dialog -->
    <el-dialog
      v-model="userDetailVisible"
      :title="t('systemMgmt.dept.userDetail')"
      width="500px"
      append-to-body
    >
      <div v-if="currentUser" class="user-detail-content">
        <el-descriptions :column="2" border>
          <el-descriptions-item :label="t('systemMgmt.user.username')">
            {{ currentUser.username }}
          </el-descriptions-item>
          <el-descriptions-item :label="t('systemMgmt.user.realname')">
            {{ currentUser.realname }}
          </el-descriptions-item>
          <el-descriptions-item :label="t('common.email')">
            {{ currentUser.email }}
          </el-descriptions-item>
          <el-descriptions-item :label="t('common.phone')">
            {{ currentUser.phone }}
          </el-descriptions-item>
          <el-descriptions-item :label="t('common.status')">
            <el-tag :type="currentUser.status === 1 ? 'success' : 'danger'">
              {{ currentUser.status === 1 ? t('systemMgmt.common.statusNormal') : t('systemMgmt.common.statusDisabled') }}
            </el-tag>
          </el-descriptions-item>
          <el-descriptions-item :label="t('systemMgmt.dept.joinTime')">
            {{ currentUser.createTime }}
          </el-descriptions-item>
          <el-descriptions-item :label="t('systemMgmt.dept.lastLogin')">
            {{ currentUser.lastLoginTime || t('systemMgmt.dept.neverLogin') }}
          </el-descriptions-item>
        </el-descriptions>
      </div>

      <template #footer>
        <div class="dialog-footer">
          <el-button @click="userDetailVisible = false">{{ t('common.close') }}</el-button>
        </div>
      </template>
    </el-dialog>
</template>

<script setup>
import { ref, reactive, watch, computed } from 'vue'
import { useI18n } from 'vue-i18n'
import { ElMessage } from 'element-plus'
import Icon from '@/components/Icon/index.vue'
import { userApi } from '@/api/system/user'

const { t } = useI18n()

const props = defineProps({
  modelValue: {
    type: Boolean,
    default: false
  },
  dept: {
    type: Object,
    default: null
  }
})

const emit = defineEmits(['update:modelValue'])

const loading = ref(false)
const userList = ref([])
const searchKeyword = ref('')
const currentPage = ref(1)
const pageSize = ref(20)
const total = ref(0)
const userDetailVisible = ref(false)
const currentUser = ref(null)

const filteredUserList = computed(() => {
  if (!searchKeyword.value) {
    return userList.value
  }

  const keyword = searchKeyword.value.toLowerCase()
  return userList.value.filter(user =>
    user.username.toLowerCase().includes(keyword) ||
    (user.realname && user.realname.toLowerCase().includes(keyword)) ||
    (user.phone && user.phone.includes(keyword))
  )
})

const handleSearch = () => {
  currentPage.value = 1
}

const handleSizeChange = (val) => {
  pageSize.value = val
  fetchDeptUsers()
}

const handleCurrentChange = (val) => {
  currentPage.value = val
  fetchDeptUsers()
}

const handleViewUser = (row) => {
  currentUser.value = { ...row }
  userDetailVisible.value = true
}

const fetchDeptUsers = async () => {
  if (!props.dept?.id) return

  loading.value = true
  try {
    const response = await userApi.getDeptUsers(props.dept.id)
    if (response.code === 200) {
      userList.value = response.data || []
      total.value = userList.value.length
    } else {
      ElMessage.error(response.message || t('systemMgmt.dept.fetchUsersFailed'))
    }
  } catch (error) {
    console.error('Failed to fetch dept users:', error)
    ElMessage.error(t('systemMgmt.dept.fetchUsersFailed'))
  } finally {
    loading.value = false
  }
}

watch(
  () => props.modelValue,
  async (visible) => {
    if (visible && props.dept) {
      await fetchDeptUsers()
    }
  }
)

const handleClose = () => {
  emit('update:modelValue', false)
}
</script>

<style lang="scss" scoped>
.dept-users-content {
  .dept-info {
    margin-bottom: 24px;
  }

  .toolbar {
    margin-bottom: 16px;

    .search-box {
      display: flex;
      gap: 8px;
      align-items: center;
    }
  }

  .pagination {
    display: flex;
    justify-content: flex-end;
    margin-top: 16px;
    padding-top: 16px;
    border-top: 1px solid var(--border-light);
  }

  .user-detail-content {
    .el-descriptions {
      margin-bottom: 0;
    }
  }
}

.dialog-footer {
  display: flex;
  justify-content: flex-end;
  gap: 12px;
}

.op-cell {
  display: inline-flex;
  align-items: center;
  gap: 2px;
}
</style>
