<template>
  <div class="lifecycle-timeline">
    <el-timeline>
      <el-timeline-item
        v-for="stage in stages"
        :key="stage.stageKey"
        :icon="getStageIcon(stage.status)"
        :color="getStageColor(stage.status)"
        :size="stage.status === 'IN_PROGRESS' ? 'large' : 'normal'"
      >
        <div class="stage-content">
          <div class="stage-header">
            <span class="stage-name">{{ stage.stageName }}</span>
            <el-tag :type="getStatusTagType(stage.status)" size="small">
              {{ getStatusText(stage.status) }}
            </el-tag>
          </div>
          <p class="stage-desc">{{ stage.stageDescription }}</p>

          <!-- 进行中阶段显示快捷操作 -->
          <div v-if="stage.status === 'IN_PROGRESS' && hasActions(stage)" class="stage-actions">
            <el-button
              v-for="action in getStageActions(stage.stageKey)"
              :key="action.label"
              :type="action.type"
              :icon="action.icon"
              size="small"
              @click="handleAction(action)"
            >
              {{ action.label }}
            </el-button>
          </div>

          <!-- 已完成阶段显示完成时间 -->
          <div v-if="stage.status === 'COMPLETED' && stage.completedTime" class="stage-time">
            完成时间：{{ formatTime(stage.completedTime) }}
          </div>
        </div>
      </el-timeline-item>
    </el-timeline>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import {
  getLifecycleStatusIcon,
  getLifecycleStatusColor,
  LIFECYCLE_STAGES
} from '@/config/merchantWorkbench'

const props = defineProps({
  lifecycleData: {
    type: Object,
    default: null
  }
})

const emit = defineEmits(['action'])

const stages = computed(() => props.lifecycleData?.stages || [])

const getStageIcon = (status) => {
  return getLifecycleStatusIcon(status)
}

const getStageColor = (status) => {
  return getLifecycleStatusColor(status)
}

const getStatusTagType = (status) => {
  const map = {
    COMPLETED: 'success',
    IN_PROGRESS: 'primary',
    PENDING: 'info'
  }
  return map[status] || 'info'
}

const getStatusText = (status) => {
  const map = {
    COMPLETED: '已完成',
    IN_PROGRESS: '进行中',
    PENDING: '待开始'
  }
  return map[status] || '未知'
}

const hasActions = (stage) => {
  const stageConfig = LIFECYCLE_STAGES.find(s => s.key === stage.stageKey)
  return stageConfig && stageConfig.actions && stageConfig.actions.length > 0
}

const getStageActions = (stageKey) => {
  const stageConfig = LIFECYCLE_STAGES.find(s => s.key === stageKey)
  return stageConfig?.actions || []
}

const handleAction = (action) => {
  emit('action', action)
}

const formatTime = (time) => {
  if (!time) return '-'
  return new Date(time).toLocaleString('zh-CN')
}
</script>

<style scoped lang="scss">
.lifecycle-timeline {
  padding: 16px;

  .stage-content {
    .stage-header {
      display: flex;
      align-items: center;
      gap: 8px;
      margin-bottom: 4px;

      .stage-name {
        font-size: 15px;
        font-weight: 600;
        color: #303133;
      }
    }

    .stage-desc {
      margin: 0 0 12px 0;
      font-size: 13px;
      color: #909399;
      line-height: 1.5;
    }

    .stage-actions {
      display: flex;
      gap: 8px;
      margin-top: 12px;
    }

    .stage-time {
      margin-top: 8px;
      font-size: 12px;
      color: #909399;
    }
  }
}
</style>
