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
        <div
          class="stage-content"
          :class="{ 'stage-content--active': isActiveStage(stage.stageKey) }"
          @click="handleStageClick(stage)"
        >
          <div class="stage-header">
            <span class="stage-name">{{ stage.stageName }}</span>
            <el-tag :type="getStatusTagType(stage.status)" size="small">
              {{ getStatusText(stage.status) }}
            </el-tag>
          </div>
          <p class="stage-desc">{{ stage.stageDescription }}</p>

          <!-- 进行中阶段显示快捷操作（带权限和审批锁定检查） -->
          <div v-if="stage.status === 'IN_PROGRESS' && hasActions(stage)" class="stage-actions">
            <template v-for="action in getStageActions(stage.stageKey)" :key="action.label">
              <el-button
                v-if="!action.permission || userStore.hasPermission(action.permission)"
                :type="action.type"
                :icon="action.icon"
                size="small"
                :disabled="action.workflow && hasRunningApproval"
                :title="action.workflow && hasRunningApproval ? t('merchant.workbench.lifecycleApprovalPending') : ''"
                @click.stop="handleAction(action)"
              >
                {{ t(action.label) }}
                <el-tag v-if="action.workflow && hasRunningApproval" size="small" type="warning" style="margin-left: 4px; transform: scale(0.8);">{{ t('common.pending') }}</el-tag>
              </el-button>
            </template>
          </div>

          <!-- 已完成阶段显示完成时间 -->
          <div v-if="stage.status === 'COMPLETED' && stage.completedTime" class="stage-time">
            {{ t('merchant.workbench.lifecycleCompletionTime') }}{{ formatTime(stage.completedTime) }}
          </div>
        </div>
      </el-timeline-item>
    </el-timeline>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { useI18n } from 'vue-i18n'
import { useUserStore } from '@/stores/user'

const { t } = useI18n()
import {
  getLifecycleStatusIcon,
  getLifecycleStatusColor,
  LIFECYCLE_STAGES
} from '@/config/merchantWorkbench'

const userStore = useUserStore()

const props = defineProps({
  lifecycleData: {
    type: Object,
    default: null
  },
  pendingApprovals: {
    type: Array,
    default: () => []
  },
  activeNodeKey: {
    type: String,
    default: null
  },
  assetType: {
    type: String,
    default: 'SHOP'
  }
})

const emit = defineEmits(['action', 'stage-click'])

// 完整流程资产类型（铺位 + 写字间）
const FULL_FLOW_TYPES = ['SHOP', 'OFFICE_SPACE']
const RESTRICTED_STAGES = ['NEGOTIATION', 'INTENTION', 'CONTRACT_SIGNED']

const stages = computed(() => {
  const allStages = props.lifecycleData?.stages || []
  if (FULL_FLOW_TYPES.includes(props.assetType)) return allStages
  // 受限资产只显示洽谈、意向、签约三个阶段
  return allStages.filter(s => RESTRICTED_STAGES.includes(s.stageKey))
})
const hasRunningApproval = computed(() => props.pendingApprovals.length > 0)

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
    COMPLETED: t('merchant.workbench.lifecycleCompleted'),
    IN_PROGRESS: t('merchant.workbench.lifecycleInProgress'),
    PENDING: t('merchant.workbench.lifecyclePending')
  }
  return map[status] || t('common.unknown')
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
  if (action.workflow && hasRunningApproval.value) return
  emit('action', action)
}

const handleStageClick = (stage) => {
  // 点击节点，展开对应卡片
  emit('stage-click', stage.stageKey)
}

const isActiveStage = (stageKey) => {
  return props.activeNodeKey === stageKey
}

const formatTime = (time) => {
  if (!time) return '-'
  const d = new Date(time)
  const year = d.getFullYear()
  const month = String(d.getMonth() + 1).padStart(2, '0')
  const day = String(d.getDate()).padStart(2, '0')
  const hours = String(d.getHours()).padStart(2, '0')
  const minutes = String(d.getMinutes()).padStart(2, '0')
  return `${year}-${month}-${day} ${hours}:${minutes}`
}
</script>

<style scoped lang="scss">
.lifecycle-timeline {
  padding: 16px;

  .stage-content {
    cursor: pointer;
    border-radius: 4px;
    padding: 4px 8px;
    transition: background-color 0.2s;
  }

  .stage-content:hover {
    background-color: var(--fill-color-light);
  }

  .stage-content--active {
    background-color: var(--color-primary-light-9);
    border: 1px solid var(--color-primary-light-5);
  }

  .stage-header {
    display: flex;
    align-items: center;
    gap: 8px;
    margin-bottom: 4px;

    .stage-name {
      font-size: 15px;
      font-weight: 600;
      color: var(--text-primary);
    }
  }

  .stage-desc {
    margin: 0 0 12px 0;
    font-size: 13px;
    color: var(--text-secondary);
    line-height: 1.5;
  }

  .stage-actions {
    display: flex;
    gap: 8px;
    flex-wrap: wrap;
    margin-top: 12px;
  }

  .stage-time {
    margin-top: 8px;
    font-size: 12px;
    color: var(--text-secondary);
  }
}
</style>
