<template>
  <div class="approval-history">
    <!-- 横向审批进度链条 -->
    <div v-if="nodeList.length > 0" class="progress-chain">
      <el-steps :active="activeStep" finish-status="success" align-center>
        <el-step
          v-for="(node, index) in nodeList"
          :key="node.nodeId"
          :title="node.nodeName"
          :status="getStepStatus(node, index)"
        >
          <template #description>
            <div class="step-desc">
              <template v-if="node.status === 'COMPLETED'">
                <span class="step-operator">{{ node.assigneeName }}</span>
                <span class="step-time">{{ formatShortTime(node.completeTime) }}</span>
              </template>
              <template v-else-if="node.status === 'REJECTED'">
                <span class="step-operator rejected">{{ node.assigneeName }} (已驳回)</span>
                <span class="step-time">{{ formatShortTime(node.completeTime) }}</span>
              </template>
              <template v-else-if="node.status === 'CURRENT'">
                <span class="step-operator current">{{ node.assigneeName || '待处理' }}</span>
              </template>
              <template v-else>
                <span class="step-operator pending">待处理</span>
              </template>
            </div>
          </template>
        </el-step>
      </el-steps>
    </div>

    <el-divider v-if="nodeList.length > 0 && records && records.length > 0" />

    <!-- 审批记录时间线 -->
    <el-timeline v-if="records && records.length > 0">
      <el-timeline-item
        v-for="(record, index) in records"
        :key="record.id || index"
        :type="getTimelineType(record.action)"
        :timestamp="formatTime(record.operateTime)"
        placement="top"
      >
        <el-card shadow="hover" class="history-card">
          <div class="history-header">
            <span class="node-name">{{ record.nodeName || record.actionName }}</span>
            <el-tag :type="getTagType(record.action)" size="small">
              {{ record.actionName }}
            </el-tag>
          </div>
          <div class="history-content">
            <div class="operator">
              <el-icon><User /></el-icon>
              <span>{{ record.operatorName }}</span>
              <span class="dept" v-if="record.operatorDeptName">
                ({{ record.operatorDeptName }})
              </span>
            </div>
            <div class="comment" v-if="record.comment">
              <el-icon><ChatDotRound /></el-icon>
              <span>{{ record.comment }}</span>
            </div>
            <div class="target" v-if="record.targetUserName">
              <el-icon><Right /></el-icon>
              <span>转给：{{ record.targetUserName }}</span>
            </div>
          </div>
        </el-card>
      </el-timeline-item>
    </el-timeline>
    <el-empty v-if="(!records || records.length === 0) && nodeList.length === 0" description="暂无审批记录" />
  </div>
</template>

<script setup>
import { ref, watch, computed } from 'vue'
import { User, ChatDotRound, Right } from '@element-plus/icons-vue'
import { parseTime } from '@/utils'
import { getProcessProgress } from '@/api/workflow/instance'

const props = defineProps({
  records: {
    type: Array,
    default: () => []
  },
  processInstanceId: {
    type: [String, Number],
    default: null
  }
})

const nodeList = ref([])

// 加载流程进度节点列表
const loadProgress = async (instanceId) => {
  if (!instanceId) {
    nodeList.value = []
    return
  }
  try {
    const res = await getProcessProgress(instanceId)
    nodeList.value = (res.data && res.data.nodeList) || []
  } catch (e) {
    nodeList.value = []
  }
}

watch(() => props.processInstanceId, (val) => {
  loadProgress(val)
}, { immediate: true })

// 计算当前激活步骤索引
const activeStep = computed(() => {
  for (let i = 0; i < nodeList.value.length; i++) {
    if (nodeList.value[i].status === 'CURRENT') return i
    if (nodeList.value[i].status === 'REJECTED') return i
    if (nodeList.value[i].status === 'PENDING') return i
  }
  // 全部完成
  return nodeList.value.length
})

const getStepStatus = (node, index) => {
  if (node.status === 'COMPLETED') return 'success'
  if (node.status === 'REJECTED') return 'error'
  if (node.status === 'CURRENT') return 'process'
  return 'wait'
}

const getTimelineType = (action) => {
  const typeMap = {
    'START': 'primary',
    'APPROVE': 'success',
    'REJECT': 'danger',
    'TRANSFER': 'warning',
    'DELEGATE': 'warning',
    'RECALL': 'info',
    'CANCEL': 'info',
    'TERMINATE': 'danger'
  }
  return typeMap[action] || 'primary'
}

const getTagType = (action) => {
  const typeMap = {
    'START': 'primary',
    'APPROVE': 'success',
    'REJECT': 'danger',
    'TRANSFER': 'warning',
    'DELEGATE': 'warning',
    'RECALL': 'info',
    'CANCEL': 'info',
    'TERMINATE': 'danger'
  }
  return typeMap[action] || 'info'
}

const formatTime = (time) => {
  if (!time) return ''
  return parseTime(time, '{y}-{m}-{d} {h}:{i}')
}

const formatShortTime = (time) => {
  if (!time) return ''
  return parseTime(time, '{m}-{d} {h}:{i}')
}
</script>

<style scoped>
.approval-history {
  padding: 10px;
}

.progress-chain {
  padding: 16px 10px 8px;
}

.step-desc {
  display: flex;
  flex-direction: column;
  align-items: center;
  font-size: 12px;
  line-height: 1.6;
}

.step-operator {
  color: var(--success);
  font-weight: 500;
}

.step-operator.rejected {
  color: var(--danger);
  font-weight: 500;
}

.step-operator.current {
  color: var(--primary);
  font-weight: 500;
}

.step-operator.pending {
  color: var(--text-placeholder);
}

.step-time {
  color: var(--text-secondary);
  font-size: 11px;
}

.history-card {
  margin-bottom: 0;
}

.history-card :deep(.el-card__body) {
  padding: 12px 15px;
}

.history-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 8px;
}

.node-name {
  font-weight: bold;
  color: var(--text-primary);
}

.history-content {
  font-size: 13px;
  color: var(--text-regular);
}

.history-content > div {
  display: flex;
  align-items: center;
  margin-top: 5px;
}

.history-content .el-icon {
  margin-right: 5px;
  color: var(--text-secondary);
}

.operator .dept {
  margin-left: 5px;
  color: var(--text-secondary);
}

.comment {
  background: var(--bg-section);
  padding: 5px 10px;
  border-radius: 4px;
  margin-top: 8px !important;
}
</style>
