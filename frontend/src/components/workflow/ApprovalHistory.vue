<template>
  <div class="approval-history">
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
    <el-empty v-else description="暂无审批记录" />
  </div>
</template>

<script setup>
import { User, ChatDotRound, Right } from '@element-plus/icons-vue'
import { parseTime } from '@/utils'

const props = defineProps({
  records: {
    type: Array,
    default: () => []
  }
})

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
    'START': '',
    'APPROVE': 'success',
    'REJECT': 'danger',
    'TRANSFER': 'warning',
    'DELEGATE': 'warning',
    'RECALL': 'info',
    'CANCEL': 'info',
    'TERMINATE': 'danger'
  }
  return typeMap[action] || ''
}

const formatTime = (time) => {
  if (!time) return ''
  return parseTime(time, '{y}-{m}-{d} {h}:{i}')
}
</script>

<style scoped>
.approval-history {
  padding: 10px;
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
  color: #303133;
}

.history-content {
  font-size: 13px;
  color: #606266;
}

.history-content > div {
  display: flex;
  align-items: center;
  margin-top: 5px;
}

.history-content .el-icon {
  margin-right: 5px;
  color: #909399;
}

.operator .dept {
  margin-left: 5px;
  color: #909399;
}

.comment {
  background: #f4f4f5;
  padding: 5px 10px;
  border-radius: 4px;
  margin-top: 8px !important;
}
</style>
