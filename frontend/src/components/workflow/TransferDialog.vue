<template>
  <el-dialog
    :title="dialogTitle"
    v-model="visible"
    width="500px"
    append-to-body
    @close="handleClose"
  >
    <el-form ref="formRef" :model="form" :rules="rules" label-width="100px">
      <el-form-item label="目标用户" prop="targetUserId">
        <el-select
          v-model="form.targetUserId"
          filterable
          remote
          placeholder="请输入用户名搜索"
          :remote-method="searchUsers"
          :loading="searchLoading"
          style="width: 100%"
          @change="handleUserChange"
        >
          <el-option
            v-for="user in userList"
            :key="user.id"
            :label="user.nickname || user.username"
            :value="user.id"
          >
            <span>{{ user.nickname || user.username }}</span>
            <span style="color: #909399; margin-left: 10px;">{{ user.deptName }}</span>
          </el-option>
        </el-select>
      </el-form-item>
      <el-form-item :label="type === 'transfer' ? '转办原因' : '委托原因'" prop="reason">
        <el-input
          v-model="form.reason"
          type="textarea"
          :rows="3"
          :placeholder="type === 'transfer' ? '请输入转办原因' : '请输入委托原因'"
        />
      </el-form-item>
    </el-form>
    <template #footer>
      <div class="dialog-footer">
        <el-button @click="handleClose">取 消</el-button>
        <el-button type="primary" @click="handleSubmit" :loading="loading">
          确 定
        </el-button>
      </div>
    </template>
  </el-dialog>
</template>

<script setup>
import { ref, computed, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { transferTask, delegateTask } from '@/api/workflow/task'

const props = defineProps({
  modelValue: {
    type: Boolean,
    default: false
  },
  taskId: {
    type: [Number, String],
    default: null
  },
  type: {
    type: String,
    default: 'transfer' // transfer | delegate
  }
})

const emit = defineEmits(['update:modelValue', 'success'])

const visible = computed({
  get: () => props.modelValue,
  set: (val) => emit('update:modelValue', val)
})

const dialogTitle = computed(() => props.type === 'transfer' ? '转办任务' : '委托任务')

const formRef = ref(null)
const loading = ref(false)
const searchLoading = ref(false)
const userList = ref([])

const form = ref({
  targetUserId: null,
  targetUserName: '',
  reason: ''
})

const rules = {
  targetUserId: [
    { required: true, message: '请选择目标用户', trigger: 'change' }
  ]
}

watch(() => props.modelValue, (val) => {
  if (val) {
    form.value = {
      targetUserId: null,
      targetUserName: '',
      reason: ''
    }
    userList.value = []
  }
})

const searchUsers = async (query) => {
  if (query) {
    searchLoading.value = true
    try {
      // TODO: 调用用户搜索接口
      // const res = await searchUser({ keyword: query })
      // userList.value = res.data || []
      // 临时模拟数据
      userList.value = [
        { id: 1, username: 'admin', nickname: '管理员', deptName: '系统管理部' },
        { id: 2, username: 'user1', nickname: '用户1', deptName: '业务部' }
      ]
    } catch (error) {
      console.error('搜索用户失败', error)
    } finally {
      searchLoading.value = false
    }
  } else {
    userList.value = []
  }
}

const handleUserChange = (userId) => {
  const user = userList.value.find(u => u.id === userId)
  if (user) {
    form.value.targetUserName = user.nickname || user.username
  }
}

const handleSubmit = async () => {
  if (!formRef.value) return

  await formRef.value.validate(async (valid) => {
    if (valid) {
      try {
        loading.value = true
        const data = {
          targetUserId: form.value.targetUserId,
          targetUserName: form.value.targetUserName,
          reason: form.value.reason
        }

        if (props.type === 'transfer') {
          await transferTask(props.taskId, data)
          ElMessage.success('转办成功')
        } else {
          await delegateTask(props.taskId, data)
          ElMessage.success('委托成功')
        }

        emit('success')
        handleClose()
      } catch (error) {
        ElMessage.error(error.message || '操作失败')
      } finally {
        loading.value = false
      }
    }
  })
}

const handleClose = () => {
  visible.value = false
}
</script>

<style scoped>
.dialog-footer {
  text-align: right;
}
</style>
