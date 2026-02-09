<template>
  <el-dialog
    title="洽谈记录详情"
    v-model="visible"
    width="700px"
    top="6vh"
    append-to-body
    destroy-on-close
    class="negotiation-detail-dialog"
  >
    <el-scrollbar max-height="70vh">
      <div v-loading="loading">
        <!-- 基本信息 -->
        <el-card shadow="never" class="detail-card">
          <template #header>
            <span class="group-title">基本信息</span>
          </template>
          <el-descriptions :column="2" border>
            <el-descriptions-item label="商户">{{ detail.merchantName || '-' }}</el-descriptions-item>
            <el-descriptions-item label="洽谈方式">{{ getNegotiationTypeLabel(detail.negotiationType) }}</el-descriptions-item>
            <el-descriptions-item label="洽谈日期">{{ formatDateTime(detail.negotiationDate) }}</el-descriptions-item>
            <el-descriptions-item label="洽谈地点">{{ detail.location || '-' }}</el-descriptions-item>
            <el-descriptions-item label="洽谈负责人">{{ detail.negotiator || '-' }}</el-descriptions-item>
            <el-descriptions-item label="参与人员">{{ detail.participants || '-' }}</el-descriptions-item>
          </el-descriptions>
        </el-card>

        <!-- 洽谈内容 -->
        <el-card shadow="never" class="detail-card">
          <template #header>
            <span class="group-title">洽谈内容</span>
          </template>
          <el-descriptions :column="1" border>
            <el-descriptions-item label="洽谈内容">
              <div class="text-content">{{ detail.negotiationContent || '-' }}</div>
            </el-descriptions-item>
            <el-descriptions-item label="商户需求">
              <div class="text-content">{{ detail.merchantRequirements || '-' }}</div>
            </el-descriptions-item>
            <el-descriptions-item label="我方提议">
              <div class="text-content">{{ detail.proposedSolution || '-' }}</div>
            </el-descriptions-item>
            <el-descriptions-item label="下一步计划">
              <div class="text-content">{{ detail.nextSteps || '-' }}</div>
            </el-descriptions-item>
          </el-descriptions>
        </el-card>

        <!-- 洽谈结果 -->
        <el-card shadow="never" class="detail-card">
          <template #header>
            <span class="group-title">洽谈结果</span>
          </template>
          <el-descriptions :column="2" border>
            <el-descriptions-item label="洽谈结果">
              <el-tag :type="getResultTagType(detail.result)" size="small">
                {{ getResultLabel(detail.result) }}
              </el-tag>
            </el-descriptions-item>
            <el-descriptions-item label="成功概率">
              <span v-if="detail.probability != null">{{ detail.probability }}%</span>
              <span v-else>-</span>
            </el-descriptions-item>
            <el-descriptions-item label="跟进日期">{{ detail.followUpDate || '-' }}</el-descriptions-item>
            <el-descriptions-item label="备注">{{ detail.remark || '-' }}</el-descriptions-item>
          </el-descriptions>
        </el-card>
      </div>
    </el-scrollbar>

    <template #footer>
      <el-button @click="visible = false">关闭</el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { ref, computed, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { getNegotiationById } from '@/api/merchant/negotiation'

const props = defineProps({
  modelValue: { type: Boolean, default: false },
  negotiationId: { type: [Number, String], default: null }
})

const emit = defineEmits(['update:modelValue'])

const visible = computed({
  get: () => props.modelValue,
  set: (val) => emit('update:modelValue', val)
})

const loading = ref(false)
const detail = ref({})

watch(() => props.modelValue, async (val) => {
  if (val && props.negotiationId) {
    await loadDetail(props.negotiationId)
  }
}, { immediate: true })

async function loadDetail(id) {
  loading.value = true
  try {
    const res = await getNegotiationById(id)
    detail.value = res.data || {}
  } catch (e) {
    ElMessage.error('加载洽谈记录详情失败')
    console.error(e)
  } finally {
    loading.value = false
  }
}

function getNegotiationTypeLabel(val) {
  const map = { VISIT: '现场拜访', PHONE: '电话沟通', ONLINE: '线上沟通' }
  return map[val] || val || '-'
}

function getResultLabel(val) {
  const map = { CONTINUE: '继续跟进', NEGOTIATE: '洽谈中', SIGN: '达成签约', TERMINATE: '终止' }
  return map[val] || val || '-'
}

function getResultTagType(val) {
  const map = { CONTINUE: 'warning', NEGOTIATE: '', SIGN: 'success', TERMINATE: 'danger' }
  return map[val] || 'info'
}

function formatDateTime(dateStr) {
  if (!dateStr) return '-'
  const date = new Date(dateStr)
  const year = date.getFullYear()
  const month = String(date.getMonth() + 1).padStart(2, '0')
  const day = String(date.getDate()).padStart(2, '0')
  const hours = String(date.getHours()).padStart(2, '0')
  const minutes = String(date.getMinutes()).padStart(2, '0')
  return `${year}-${month}-${day} ${hours}:${minutes}`
}
</script>

<style scoped>
.negotiation-detail-dialog :deep(.el-dialog__body) {
  padding: 12px 20px;
}
.detail-card {
  margin-bottom: 12px;
}
.detail-card:last-child {
  margin-bottom: 0;
}
.detail-card :deep(.el-card__header) {
  padding: 8px 16px;
  background: #f5f7fa;
  border-bottom: 1px solid #ebeef5;
}
.detail-card :deep(.el-card__body) {
  padding: 12px 16px;
}
.group-title {
  font-size: 14px;
  font-weight: 600;
  color: #303133;
}
.text-content {
  white-space: pre-wrap;
  line-height: 1.6;
  color: #606266;
}
</style>
