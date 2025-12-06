<template>
  <el-dialog
    :title="`分配部门负责人 - ${dept?.deptName}`"
    :model-value="modelValue"
    @update:model-value="handleClose"
    width="600px"
    :close-on-click-modal="false"
  >
    <div class="leader-assign-content">
      <div class="dept-info">
        <el-descriptions :column="2" border>
          <el-descriptions-item label="部门名称">
            {{ dept?.deptName }}
          </el-descriptions-item>
          <el-descriptions-item label="部门编码">
            {{ dept?.deptCode || '未设置' }}
          </el-descriptions-item>
        </el-descriptions>
      </div>

      <el-form
        ref="formRef"
        :model="formData"
        :rules="formRules"
        label-width="120px"
        class="leader-form"
      >
        <el-form-item label="选择用户" prop="userId">
          <el-select
            v-model="formData.userId"
            placeholder="请选择负责人"
            filterable
            clearable
            style="width: 100%"
          >
            <el-option
              v-for="user in userOptions"
              :key="user.id"
              :label="user.realname || user.username"
              :value="user.id"
            >
              <div class="user-option">
                <div class="user-info">
                  <div class="user-name">{{ user.realname || user.username }}</div>
                  <div class="user-detail">
                    {{ user.username }} | {{ user.deptName || '未分配部门' }}
                  </div>
                </div>
              </div>
            </el-option>
          </el-select>
          <div class="form-tip">
            <el-icon><InfoFilled /></el-icon>
            选择该部门的负责人，负责人将具有部门管理权限
          </div>
        </el-form-item>

        <el-form-item label="职位说明" prop="position">
          <el-input
            v-model="formData.position"
            placeholder="请输入负责人职位（可选）"
            maxlength="100"
            show-word-limit
          />
        </el-form-item>

        <el-form-item label="联系电话" prop="phone">
          <el-input
            v-model="formData.phone"
            placeholder="请输入联系电话"
            maxlength="20"
          />
        </el-form-item>

        <el-form-item label="生效时间" prop="effectiveDate">
          <el-date-picker
            v-model="formData.effectiveDate"
            type="date"
            placeholder="选择生效时间"
            value-format="YYYY-MM-DD"
            style="width: 100%"
          />
          <div class="form-tip">
            <el-icon><InfoFilled /></el-icon>
            设置负责人权限的生效时间，不选则立即生效
          </div>
        </el-form-item>
      </el-form>

      <div class="history-section">
        <h4>历史负责人记录</h4>
        <el-timeline v-if="leaderHistory.length > 0" class="leader-timeline">
          <el-timeline-item
            v-for="(record, index) in leaderHistory"
            :key="record.id"
            :timestamp="record.assignTime"
            :type="index === 0 ? 'primary' : 'info'"
          >
            <div class="leader-record">
              <div class="leader-name">{{ record.userName }}</div>
              <div class="leader-detail">
                <span class="position" v-if="record.position">{{ record.position }}</span>
                <span class="phone" v-if="record.phone">{{ record.phone }}</span>
              </div>
            </div>
          </el-timeline-item>
        </el-timeline>
        <div v-else class="empty-history">
          <el-empty description="暂无负责人记录" />
        </div>
      </div>
    </div>

    <template #footer>
      <div class="dialog-footer">
        <el-button @click="handleClose">取消</el-button>
        <el-button type="primary" @click="handleSubmit" :loading="submitLoading">
          确定分配
        </el-button>
      </div>
    </template>
  </el-dialog>
</template>

<script setup>
import { ref, reactive, watch, computed } from 'vue'
import { ElMessage } from 'element-plus'
import { InfoFilled } from '@element-plus/icons-vue'
import { userApi } from '@/api/system/user'
import { deptApi } from '@/api/system/dept'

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

const emit = defineEmits(['update:modelValue', 'success'])

const formRef = ref()
const submitLoading = ref(false)
const userOptions = ref([])
const leaderHistory = ref([])

// 表单数据
const formData = reactive({
  deptId: null,
  userId: null,
  position: '',
  phone: '',
  effectiveDate: ''
})

// 表单验证规则
const formRules = {
  userId: [
    { required: true, message: '请选择负责人', trigger: 'change' }
  ]
}

// 获取用户列表
const fetchUsers = async () => {
  try {
    const response = await userApi.getUserList({ pageSize: 1000 })
    if (response.code === 200) {
      userOptions.value = response.data.rows || []
    } else {
      ElMessage.error(response.message || '获取用户列表失败')
    }
  } catch (error) {
    console.error('获取用户列表失败:', error)
    ElMessage.error('获取用户列表失败')
  }
}

// 获取负责人历史记录
const fetchLeaderHistory = async () => {
  if (!props.dept?.id) return

  try {
    const response = await deptApi.getLeaderHistory(props.dept.id)
    if (response.code === 200) {
      leaderHistory.value = response.data || []
    }
  } catch (error) {
    console.error('获取负责人历史失败:', error)
    // 如果获取历史失败，不影响主要功能
  }
}

// 监听对话框显示状态
watch(
  () => props.modelValue,
  async (visible) => {
    if (visible && props.dept) {
      formData.deptId = props.dept.id
      await fetchUsers()
      await fetchLeaderHistory()

      // 如果当前已有负责人，默认选中
      if (props.dept.leader) {
        const existingUser = userOptions.value.find(
          user => user.realname === props.dept.leader || user.username === props.dept.leader
        )
        if (existingUser) {
          formData.userId = existingUser.id
          formData.phone = existingUser.phone || props.dept.phone
        }
      }
    }
  }
)

// 关闭对话框
const handleClose = () => {
  emit('update:modelValue', false)
  resetForm()
}

// 重置表单
const resetForm = () => {
  Object.assign(formData, {
    deptId: null,
    userId: null,
    position: '',
    phone: '',
    effectiveDate: ''
  })
  formRef.value?.clearValidate()
}

// 提交表单
const handleSubmit = async () => {
  try {
    await formRef.value.validate()

    submitLoading.value = true

    const response = await deptApi.assignLeader({
      deptId: props.dept.id,
      userId: formData.userId,
      position: formData.position,
      phone: formData.phone,
      effectiveDate: formData.effectiveDate
    })

    if (response.code === 200) {
      ElMessage.success('负责人分配成功')
      emit('success')
    } else {
      ElMessage.error(response.message || '负责人分配失败')
    }
  } catch (error) {
    console.error('分配负责人失败:', error)
    ElMessage.error('负责人分配失败')
  } finally {
    submitLoading.value = false
  }
}
</script>

<style lang="scss" scoped>
.leader-assign-content {
  .dept-info {
    margin-bottom: 24px;
  }

  .leader-form {
    .el-form-item {
      margin-bottom: 24px;

      .form-tip {
        display: flex;
        align-items: flex-start;
        gap: 6px;
        margin-top: 8px;
        font-size: 13px;
        color: #6b7280;
        line-height: 1.5;

        .el-icon {
          margin-top: 2px;
          flex-shrink: 0;
        }
      }
    }

    .user-option {
      width: 100%;

      .user-info {
        .user-name {
          font-size: 14px;
          font-weight: 500;
          color: #1f2937;
          margin-bottom: 2px;
        }

        .user-detail {
          font-size: 12px;
          color: #6b7280;
        }
      }
    }
  }

  .history-section {
    margin-top: 24px;
    padding-top: 24px;
    border-top: 1px solid #e5e7eb;

    h4 {
      margin: 0 0 16px 0;
      font-size: 16px;
      font-weight: 500;
      color: #374151;
    }

    .leader-timeline {
      max-height: 300px;
      overflow-y: auto;
    }

    .leader-record {
      .leader-name {
        font-size: 14px;
        font-weight: 500;
        color: #1f2937;
        margin-bottom: 4px;
      }

      .leader-detail {
        .position,
        .phone {
          display: inline-block;
          font-size: 13px;
          color: #6b7280;
          margin-right: 12px;

          &::before {
            content: '|';
            margin-right: 8px;
            color: #d1d5db;
          }

          &:first-child::before {
            display: none;
          }
        }
      }
    }

    .empty-history {
      text-align: center;
      padding: 40px 0;
    }
  }
}

.dialog-footer {
  display: flex;
  justify-content: flex-end;
  gap: 12px;
}
</style>