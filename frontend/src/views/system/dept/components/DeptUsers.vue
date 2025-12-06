<template>
  <el-dialog
    :title="`部门用户 - ${dept?.deptName}`"
    :model-value="modelValue"
    @update:model-value="handleClose"
    width="800px"
    :close-on-click-modal="false"
  >
    <div class="dept-users-content">
      <div class="dept-info">
        <el-descriptions :column="3" border>
          <el-descriptions-item label="部门名称">
            {{ dept?.deptName }}
          </el-descriptions-item>
          <el-descriptions-item label="部门编码">
            {{ dept?.deptCode || '未设置' }}
          </el-descriptions-item>
          <el-descriptions-item label="负责人">
            {{ dept?.leader || '未设置' }}
          </el-descriptions-item>
        </el-descriptions>
      </div>

      <div class="toolbar">
        <div class="search-box">
          <el-input
            v-model="searchKeyword"
            placeholder="搜索用户名、姓名或手机号"
            clearable
            @keyup.enter="handleSearch"
            style="width: 200px;"
          >
            <template #prefix>
              <el-icon><Search /></el-icon>
            </template>
          </el-input>
          <el-button type="primary" @click="handleSearch">
            <el-icon><Search /></el-icon>
            搜索
          </el-button>
        </div>
      </div>

      <el-table
        :data="filteredUserList"
        v-loading="loading"
        stripe
        height="400px"
      >
        <el-table-column prop="username" label="用户名" width="120" />
        <el-table-column prop="realname" label="姓名" width="120" show-overflow-tooltip />
        <el-table-column prop="email" label="邮箱" width="180" show-overflow-tooltip />
        <el-table-column prop="phone" label="手机号" width="130" />
        <el-table-column prop="status" label="状态" width="100" align="center">
          <template #default="{ row }">
            <el-tag :type="row.status === 1 ? 'success' : 'danger'">
              {{ row.status === 1 ? '正常' : '禁用' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createTime" label="入职时间" width="180" />
        <el-table-column label="操作" width="120" fixed="right">
          <template #default="{ row }">
            <el-button
              type="info"
              size="small"
              @click="handleViewUser(row)"
            >
              详情
            </el-button>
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

  <!-- 用户详情对话框 -->
    <el-dialog
      v-model="userDetailVisible"
      title="用户详情"
      width="500px"
      append-to-body
    >
      <div v-if="currentUser" class="user-detail-content">
        <el-descriptions :column="2" border>
          <el-descriptions-item label="用户名">
            {{ currentUser.username }}
          </el-descriptions-item>
          <el-descriptions-item label="姓名">
            {{ currentUser.realname }}
          </el-descriptions-item>
          <el-descriptions-item label="邮箱">
            {{ currentUser.email }}
          </el-descriptions-item>
          <el-descriptions-item label="手机号">
            {{ currentUser.phone }}
          </el-descriptions-item>
          <el-descriptions-item label="状态">
            <el-tag :type="currentUser.status === 1 ? 'success' : 'danger'">
              {{ currentUser.status === 1 ? '正常' : '禁用' }}
            </el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="入职时间">
            {{ currentUser.createTime }}
          </el-descriptions-item>
          <el-descriptions-item label="最后登录">
            {{ currentUser.lastLoginTime || '从未登录' }}
          </el-descriptions-item>
        </el-descriptions>
      </div>

      <template #footer>
        <div class="dialog-footer">
          <el-button @click="userDetailVisible = false">关闭</el-button>
        </div>
      </template>
    </el-dialog>
</template>

<script setup>
import { ref, reactive, watch, computed } from 'vue'
import { ElMessage } from 'element-plus'
import { Search } from '@element-plus/icons-vue'
import { userApi } from '@/api/system/user'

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

const emit = defineEmits(['update:model-value'])

const loading = ref(false)
const userList = ref([])
const searchKeyword = ref('')
const currentPage = ref(1)
const pageSize = ref(20)
const total = ref(0)
const userDetailVisible = ref(false)
const currentUser = ref(null)

// 过滤后的用户列表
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

// 搜索
const handleSearch = () => {
  currentPage.value = 1
}

// 分页大小改变
const handleSizeChange = (val) => {
  pageSize.value = val
  fetchDeptUsers()
}

// 当前页改变
const handleCurrentChange = (val) => {
  currentPage.value = val
  fetchDeptUsers()
}

// 查看用户详情
const handleViewUser = (row) => {
  currentUser.value = { ...row }
  userDetailVisible.value = true
}

// 获取部门用户
const fetchDeptUsers = async () => {
  if (!props.dept?.id) return

  loading.value = true
  try {
    const response = await userApi.getDeptUsers(props.dept.id)
    if (response.code === 200) {
      userList.value = response.data || []
      total.value = userList.value.length
    } else {
      ElMessage.error(response.message || '获取部门用户失败')
    }
  } catch (error) {
    console.error('获取部门用户失败:', error)
    ElMessage.error('获取部门用户失败')
  } finally {
    loading.value = false
  }
}

// 监听对话框显示状态
watch(
  () => props.modelValue,
  async (visible) => {
    if (visible && props.dept) {
      await fetchDeptUsers()
    }
  }
)

// 关闭对话框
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
    border-top: 1px solid #ebeef5;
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
</style>