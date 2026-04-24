<template>
  <div v-if="stages.length > 0" class="journey-timeline">
    <div class="timeline-track">
      <div
        v-for="(stage, index) in stageOrder"
        :key="stage"
        class="timeline-node-wrapper"
        :class="{ 'is-active': activeStage === stage }"
        @click="handleClick(stage)"
      >
        <!-- 连接线 -->
        <div v-if="index > 0" class="timeline-connector" :class="getConnectorClass(index)" />

        <!-- 节点圆点 -->
        <div class="timeline-dot" :class="getDotClass(stage)">
          <div v-if="getStageData(stage)?.status === 'COMPLETED'" class="dot-check">✓</div>
          <div v-else-if="getStageData(stage)?.status === 'IN_PROGRESS'" class="dot-pulse" />
        </div>

        <!-- 标签 -->
        <div class="timeline-label">
          <span class="stage-name">{{ getStageName(stage) }}</span>
          <span v-if="getStageData(stage)?.startDate" class="stage-date">
            {{ getStageData(stage).startDate.substring(0, 7) }}
          </span>
        </div>
      </div>
    </div>
  </div>
  <el-empty v-else :description="t('merchant.journey.noStages')" :image-size="80" />
</template>

<script setup>
import { useI18n } from 'vue-i18n'

const { t } = useI18n()
const props = defineProps({
  stages: {
    type: Array,
    default: () => []
  },
  activeStage: {
    type: String,
    default: null
  }
})

const emit = defineEmits(['stage-click'])

const stageOrder = ['FIRST_CONTACT', 'INTENTION', 'CONTRACT_SIGNED', 'RENOVATION', 'OPERATION', 'EXIT']

const getStageData = (stageType) => {
  return props.stages.find(s => s.stageType === stageType)
}

const getStageName = (stageType) => {
  const map = {
    FIRST_CONTACT: t('merchant.journey.stageFirstContact'),
    INTENTION: t('merchant.journey.stageIntention'),
    CONTRACT_SIGNED: t('merchant.journey.stageContractSigned'),
    RENOVATION: t('merchant.journey.stageRenovation'),
    OPERATION: t('merchant.journey.stageOperation'),
    EXIT: t('merchant.journey.stageExit')
  }
  return map[stageType] || stageType
}

const getDotClass = (stageType) => {
  const data = getStageData(stageType)
  if (!data) return 'dot-upcoming'
  if (data.status === 'COMPLETED') return 'dot-completed'
  if (data.status === 'IN_PROGRESS') return 'dot-active'
  return 'dot-upcoming'
}

const getConnectorClass = (index) => {
  const prevStage = stageOrder[index - 1]
  const prevData = getStageData(prevStage)
  if (prevData?.status === 'COMPLETED') return 'connector-completed'
  if (prevData?.status === 'IN_PROGRESS') return 'connector-active'
  return 'connector-upcoming'
}

const handleClick = (stageType) => {
  const data = getStageData(stageType)
  if (data) {
    emit('stage-click', data)
  }
}
</script>

<style lang="scss" scoped>
.journey-timeline {
  overflow-x: auto;
  padding: 20px 0;
}

.timeline-track {
  display: flex;
  align-items: flex-start;
  min-width: max-content;
  padding: 0 16px;
}

.timeline-node-wrapper {
  display: flex;
  flex-direction: column;
  align-items: center;
  position: relative;
  cursor: pointer;
  min-width: 120px;
  padding: 0 8px;

  &.is-active .timeline-label .stage-name {
    color: var(--el-color-primary);
    font-weight: 600;
  }
}

.timeline-connector {
  position: absolute;
  top: 16px;
  right: 50%;
  width: 100%;
  height: 3px;
  transform: translateX(50%);
  z-index: 0;

  &.connector-completed {
    background: var(--el-color-success);
  }

  &.connector-active {
    background: linear-gradient(90deg, var(--el-color-success), var(--el-color-primary));
  }

  &.connector-upcoming {
    background: var(--border-base);
  }
}

.timeline-dot {
  width: 32px;
  height: 32px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  position: relative;
  z-index: 1;
  margin-bottom: 8px;

  &.dot-completed {
    background: var(--el-color-success);
    color: #fff;

    .dot-check {
      font-size: 14px;
      font-weight: bold;
    }
  }

  &.dot-active {
    background: var(--el-color-primary);
    color: #fff;

    .dot-pulse {
      width: 8px;
      height: 8px;
      border-radius: 50%;
      background: #fff;
      animation: pulse 1.5s infinite;
    }
  }

  &.dot-upcoming {
    background: var(--bg-muted);
    border: 2px solid var(--border-base);
  }
}

.timeline-label {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 2px;

  .stage-name {
    font-size: 13px;
    color: var(--text-primary);
    white-space: nowrap;
  }

  .stage-date {
    font-size: 11px;
    color: var(--text-secondary);
    white-space: nowrap;
  }
}

@keyframes pulse {
  0%, 100% { opacity: 1; }
  50% { opacity: 0.4; }
}
</style>
