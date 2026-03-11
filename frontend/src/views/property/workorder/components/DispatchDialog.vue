<template>
  <el-dialog :title="mode === 'transfer' ? t('property.workorder.transferTitle') : t('property.workorder.dispatchTitle')" v-model="visible" width="480px" append-to-body destroy-on-close>
    <el-form ref="formRef" :model="form" :rules="rules" label-width="100px">
      <el-form-item :label="t('property.workorder.dispatchDept')" prop="deptId">
        <el-select v-model="form.deptId" :placeholder="t('common.selectPlaceholder')" style="width: 100%" :teleported="false" clearable @change="handleDeptChange">
          <el-option v-for="dept in deptOptions" :key="dept.id" :label="dept.deptName" :value="dept.id" />
        </el-select>
      </el-form-item>
      <el-form-item :label="mode === 'transfer' ? t('property.workorder.transferHandler') : t('property.workorder.dispatchHandler')" prop="assignedTo">
        <el-select v-model="form.assignedTo" :placeholder="t('common.selectPlaceholder')" style="width: 100%" :teleported="false" :loading="handlerLoading">
          <el-option v-for="h in handlerOptions" :key="h.userId" :label="h.username + (h.processingCount != null ? ` (${h.processingCount})` : '')" :value="h.userId" />
        </el-select>
      </el-form-item>
      <el-form-item :label="mode === 'transfer' ? t('property.workorder.transferRemark') : t('property.workorder.dispatchRemark')">
        <el-input v-model="form.remark" type="textarea" :rows="2" maxlength="200" />
      </el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="visible = false">{{ t('common.cancel') }}</el-button>
      <el-button type="primary" :loading="submitting" @click="handleSubmit">{{ t('common.confirm') }}</el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { ref, computed } from 'vue'
import { useI18n } from 'vue-i18n'
import { ElMessage } from 'element-plus'
import { assignOrder, transferOrder, getHandlers } from '@/api/property/workorder'
import request from '@/utils/request'
import { useUserStore } from '@/stores/user'

const { t } = useI18n()
const userStore = useUserStore()
const emit = defineEmits(['success'])

const visible = ref(false)
const submitting = ref(false)
const handlerLoading = ref(false)
const orderId = ref(null)
const mode = ref('assign')
const formRef = ref()
const deptOptions = ref([])
const handlerOptions = ref([])

const form = ref({
  deptId: null,
  assignedTo: null,
  remark: '',
})

const rules = computed(() => ({
  assignedTo: [{ required: true, message: mode.value === 'transfer' ? t('property.workorder.transferHandlerRequired') : t('property.workorder.dispatchHandlerRequired'), trigger: 'change' }],
}))

async function open(id, dispatchMode) {
  orderId.value = id
  mode.value = dispatchMode || 'assign'
  form.value = { deptId: null, assignedTo: null, remark: '' }
  handlerOptions.value = []
  visible.value = true

  // 加载部门列表（按当前用户组织过滤）
  try {
    const params = userStore.orgId ? { orgId: userStore.orgId } : {}
    const res = await request({ url: '/dept/tree', method: 'get', params })
    deptOptions.value = flattenDepts(res.data || [])
  } catch (e) {
    console.error('加载部门失败', e)
  }

  // 加载所有可用处理人
  loadHandlers(null)
}

function flattenDepts(tree, result) {
  result = result || []
  tree.forEach(function(node) {
    result.push({ id: node.id, deptName: node.deptName || node.name })
    if (node.children && node.children.length > 0) {
      flattenDepts(node.children, result)
    }
  })
  return result
}

async function handleDeptChange(deptId) {
  form.value.assignedTo = null
  loadHandlers(deptId)
}

async function loadHandlers(deptId) {
  handlerLoading.value = true
  try {
    const res = await getHandlers(deptId)
    // 过滤掉 userId 为空的情况
    handlerOptions.value = (res.data || []).filter(item => item.userId).map(function(item) {
      return { userId: item.userId, username: item.username, processingCount: item.processingCount }
    })
  } catch (e) {
    console.error('加载处理人失败', e)
  } finally {
    handlerLoading.value = false
  }
}

async function handleSubmit() {
  try {
    await formRef.value?.validate()
  } catch { return }

  submitting.value = true
  try {
    const data = { assignedTo: form.value.assignedTo, remark: form.value.remark }
    if (mode.value === 'transfer') {
      await transferOrder(orderId.value, data)
    } else {
      await assignOrder(orderId.value, data)
    }
    ElMessage.success(t('common.operationSuccess'))
    visible.value = false
    emit('success')
  } catch (e) {
    ElMessage.error(e.message || t('common.operationFailed'))
  } finally {
    submitting.value = false
  }
}

defineExpose({ open })
</script>
