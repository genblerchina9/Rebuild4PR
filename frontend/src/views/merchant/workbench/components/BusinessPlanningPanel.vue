<template>
  <div class="business-planning-panel">
    <!-- 级别切换 -->
    <div class="level-tabs">
      <el-radio-group v-model="currentLevel" size="small" @change="handleLevelChange">
        <el-radio-button value="project">{{ t('merchant.businessPlan.projectRatio') }}</el-radio-button>
        <el-radio-button value="floor">{{ t('merchant.businessPlan.floorRatio') }}</el-radio-button>
      </el-radio-group>
    </div>

    <!-- 配比表格 -->
    <div class="ratio-table-container" v-loading="loading">
      <el-table
        :data="ratioList"
        border
        size="small"
        style="width: 100%"
        :header-cell-style="{ background: 'var(--bg-section)', fontWeight: 'bold' }"
      >
        <el-table-column :label="t('merchant.businessPlan.colBusinessType')" min-width="100">
          <template #default="{ row }">
            <div class="type-cell">
              <span
                class="type-color"
                :style="{ background: row.businessTypeColor || '#909399' }"
              ></span>
              <span>{{ row.businessTypeName || '-' }}</span>
            </div>
          </template>
        </el-table-column>

        <el-table-column :label="t('merchant.businessPlan.colTarget')" width="90" align="center">
          <template #default="{ row }">
            <el-input-number
              v-model="row.targetRatio"
              :min="0"
              :max="100"
              :precision="1"
              :controls="false"
              size="small"
              class="ratio-input"
            />
          </template>
        </el-table-column>

        <el-table-column :label="t('merchant.businessPlan.colMin')" width="80" align="center">
          <template #default="{ row }">
            <el-input-number
              v-model="row.minRatio"
              :min="0"
              :max="100"
              :precision="1"
              :controls="false"
              size="small"
              class="ratio-input"
            />
          </template>
        </el-table-column>

        <el-table-column :label="t('merchant.businessPlan.colMax')" width="80" align="center">
          <template #default="{ row }">
            <el-input-number
              v-model="row.maxRatio"
              :min="0"
              :max="100"
              :precision="1"
              :controls="false"
              size="small"
              class="ratio-input"
            />
          </template>
        </el-table-column>

        <el-table-column :label="t('merchant.businessPlan.colActual')" width="75" align="center">
          <template #default="{ row }">
            <span class="actual-ratio">{{ row.currentRatio?.toFixed(1) || '0.0' }}</span>
          </template>
        </el-table-column>

        <el-table-column :label="t('merchant.businessPlan.colDeviation')" width="70" align="center">
          <template #default="{ row }">
            <span
              class="deviation"
              :class="getDeviationClass(row.deviation, row.minRatio, row.maxRatio, row.targetRatio)"
            >
              {{ formatDeviation(row.deviation) }}
            </span>
          </template>
        </el-table-column>
      </el-table>

      <!-- 空状态 -->
      <el-empty v-if="!loading && ratioList.length === 0" :description="t('merchant.businessPlan.noDataPlain')">
        <el-button type="primary" @click="handleInit">{{ t('merchant.businessPlan.initRatio') }}</el-button>
      </el-empty>
    </div>

    <!-- 操作按钮 -->
    <div class="action-bar" v-if="ratioList.length > 0">
      <el-button type="primary" @click="handleSave" :loading="saving">
        {{ t('common.save') }}
      </el-button>
      <el-button @click="handleRefresh" :loading="refreshing">
        {{ t('merchant.businessPlan.refreshStats') }}
      </el-button>
      <el-button @click="handleReset" :loading="resetting">
        {{ t('merchant.businessPlan.resetToAverage') }}
      </el-button>
    </div>

    <!-- 汇总信息 -->
    <div class="summary-bar" v-if="ratioList.length > 0">
      <span class="summary-item">
        {{ t('merchant.businessPlan.targetTotal') }} <strong :class="{ 'text-danger': totalTarget !== 100 }">{{ totalTarget.toFixed(1) }}%</strong>
      </span>
      <span class="summary-item">
        {{ t('merchant.businessPlan.actualTotal') }} <strong>{{ totalCurrent.toFixed(1) }}%</strong>
      </span>
      <span class="summary-item warning-count" v-if="warningCount > 0">
        <AlertTriangle class="icon-warning" :size="14" />
        {{ t('merchant.businessPlan.overLimitShort', { count: warningCount }) }}
      </span>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, watch, onMounted } from 'vue'
import { useI18n } from 'vue-i18n'
import { ElMessage, ElMessageBox } from 'element-plus'
import { AlertTriangle } from 'lucide-vue-next'
import {
  getFloorRatioList,
  batchSaveFloorRatio,
  initFloorRatio,
  refreshFloorRatio,
  resetFloorRatioToAverage
} from '@/api/merchant/floorRatio'

const { t } = useI18n()

const props = defineProps({
  floorId: {
    type: [String, Number],
    default: null
  },
  orgId: {
    type: [String, Number],
    default: null
  }
})

// 状态
const currentLevel = ref('floor')
const ratioList = ref([])
const loading = ref(false)
const saving = ref(false)
const refreshing = ref(false)
const resetting = ref(false)

// 计算属性
const totalTarget = computed(() => {
  return ratioList.value.reduce((sum, item) => sum + (item.targetRatio || 0), 0)
})

const totalCurrent = computed(() => {
  return ratioList.value.reduce((sum, item) => sum + (item.currentRatio || 0), 0)
})

const warningCount = computed(() => {
  return ratioList.value.filter(item => {
    const deviation = item.deviation || 0
    const minRatio = item.minRatio || 0
    const maxRatio = item.maxRatio || 100
    const targetRatio = item.targetRatio || 0

    // 计算允许的偏差范围
    const minAllowed = minRatio - targetRatio
    const maxAllowed = maxRatio - targetRatio

    return deviation < minAllowed || deviation > maxAllowed
  }).length
})

// 监听楼层变化
watch(() => props.floorId, (newFloorId) => {
  if (newFloorId && currentLevel.value === 'floor') {
    loadFloorRatios()
  }
}, { immediate: true })

// 方法
async function loadFloorRatios() {
  if (!props.floorId) return

  loading.value = true
  try {
    const response = await getFloorRatioList(props.floorId)
    ratioList.value = response.data || []
  } catch (error) {
    console.error('加载楼层业态配比失败:', error)
    ElMessage.error(t('merchant.businessPlan.loadRatioFailed'))
    ratioList.value = []
  } finally {
    loading.value = false
  }
}

function handleLevelChange(level) {
  if (level === 'floor') {
    loadFloorRatios()
  } else {
    // TODO: 加载项目级配比
    ElMessage.info(t('merchant.businessPlan.developingMsg'))
    ratioList.value = []
  }
}

async function handleSave() {
  if (totalTarget.value !== 100) {
    ElMessage.warning(t('merchant.businessPlan.targetMustBeHundred'))
    return
  }

  saving.value = true
  try {
    await batchSaveFloorRatio(ratioList.value)
    ElMessage.success(t('merchant.businessPlan.saveSuccess'))
  } catch (error) {
    console.error('保存配比失败:', error)
    ElMessage.error(t('merchant.businessPlan.saveFailed'))
  } finally {
    saving.value = false
  }
}

async function handleRefresh() {
  if (!props.floorId) return

  refreshing.value = true
  try {
    await refreshFloorRatio(props.floorId)
    await loadFloorRatios()
    ElMessage.success(t('merchant.businessPlan.refreshSuccess'))
  } catch (error) {
    console.error('刷新统计失败:', error)
    ElMessage.error(t('merchant.businessPlan.refreshFailed'))
  } finally {
    refreshing.value = false
  }
}

async function handleReset() {
  try {
    await ElMessageBox.confirm(
      t('merchant.businessPlan.resetConfirm'),
      t('merchant.businessPlan.resetTitle'),
      { type: 'warning' }
    )

    if (!props.floorId) return

    resetting.value = true
    try {
      const response = await resetFloorRatioToAverage(props.floorId)
      ratioList.value = response.data || []
      ElMessage.success(t('merchant.businessPlan.resetSuccess'))
    } catch (error) {
      console.error('重置配比失败:', error)
      ElMessage.error(t('merchant.businessPlan.resetFailed'))
    } finally {
      resetting.value = false
    }
  } catch {
    // 用户取消
  }
}

async function handleInit() {
  if (!props.floorId) {
    ElMessage.warning(t('merchant.businessPlan.selectFloorMsg'))
    return
  }

  loading.value = true
  try {
    const response = await initFloorRatio(props.floorId, props.orgId, true)
    ratioList.value = response.data || []
    ElMessage.success(t('merchant.businessPlan.initSuccess'))
  } catch (error) {
    console.error('初始化配比失败:', error)
    ElMessage.error(t('merchant.businessPlan.initFailed'))
  } finally {
    loading.value = false
  }
}

function formatDeviation(deviation) {
  if (deviation === null || deviation === undefined) return '-'
  const value = parseFloat(deviation)
  if (value > 0) return `+${value.toFixed(1)}`
  return value.toFixed(1)
}

function getDeviationClass(deviation, minRatio, maxRatio, targetRatio) {
  if (deviation === null || deviation === undefined) return ''

  const minAllowed = (minRatio || 0) - (targetRatio || 0)
  const maxAllowed = (maxRatio || 100) - (targetRatio || 0)

  if (deviation < minAllowed || deviation > maxAllowed) {
    return 'is-danger'
  }
  if (Math.abs(deviation) > 5) {
    return 'is-warning'
  }
  return 'is-normal'
}

onMounted(() => {
  if (props.floorId) {
    loadFloorRatios()
  }
})
</script>

<style scoped>
.business-planning-panel {
  padding: 12px;
  height: 100%;
  display: flex;
  flex-direction: column;
}

.level-tabs {
  margin-bottom: 12px;
}

.ratio-table-container {
  flex: 1;
  overflow: auto;
  margin-bottom: 12px;
}

.type-cell {
  display: flex;
  align-items: center;
  gap: 8px;
}

.type-color {
  width: 12px;
  height: 12px;
  border-radius: 2px;
  flex-shrink: 0;
}

.ratio-input {
  width: 100%;
}

.ratio-input :deep(.el-input__inner) {
  text-align: center;
  padding: 0 4px;
}

.actual-ratio {
  font-weight: 500;
  color: var(--text-regular);
}

.deviation {
  font-weight: 600;
}

.deviation.is-normal {
  color: #67c23a;
}

.deviation.is-warning {
  color: #e6a23c;
}

.deviation.is-danger {
  color: #f56c6c;
}

.action-bar {
  display: flex;
  gap: 8px;
  padding: 8px 0;
  border-top: 1px solid var(--border-light);
}

.summary-bar {
  display: flex;
  align-items: center;
  gap: 16px;
  padding: 8px 12px;
  background: var(--bg-section);
  border-radius: 4px;
  font-size: 13px;
}

.summary-item {
  color: var(--text-regular);
}

.summary-item strong {
  color: var(--text-primary);
}

.summary-item strong.text-danger {
  color: #f56c6c;
}

.warning-count {
  display: flex;
  align-items: center;
  gap: 4px;
  color: #e6a23c;
}

.icon-warning {
  color: #e6a23c;
}
</style>
