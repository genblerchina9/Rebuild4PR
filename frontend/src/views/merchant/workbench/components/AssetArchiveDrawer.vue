<template>
  <el-drawer
    v-model="visible"
    :title="drawerTitle"
    size="60%"
    direction="rtl"
    destroy-on-close
    @close="handleClose"
  >
    <div v-loading="loading" class="archive-content">
      <!-- 概览卡片 -->
      <div v-if="archiveData" class="overview-cards">
        <div class="overview-item">
          <span class="overview-label">{{ t('merchant.workbench.archive.area') }}</span>
          <span class="overview-value">{{ archiveData.area ? `${archiveData.area} ㎡` : '-' }}</span>
        </div>
        <div class="overview-item">
          <span class="overview-label">{{ t('merchant.workbench.archive.currentStatus') }}</span>
          <span class="overview-value">
            <el-tag :type="getStatusType(archiveData.currentStatus)" size="small">
              {{ getStatusLabel(archiveData.currentStatus) }}
            </el-tag>
            <span v-if="archiveData.currentMerchantName" class="current-merchant">
              {{ archiveData.currentMerchantName }}
              <span v-if="archiveData.currentBrandName">({{ archiveData.currentBrandName }})</span>
            </span>
          </span>
        </div>
        <div class="overview-item">
          <span class="overview-label">{{ t('merchant.workbench.archive.totalMerchants') }}</span>
          <span class="overview-value">{{ archiveData.totalMerchants || 0 }} {{ t('merchant.workbench.archive.merchantsUnit') }}</span>
        </div>
        <div class="overview-item">
          <span class="overview-label">{{ t('merchant.workbench.archive.totalVacantDays') }}</span>
          <span class="overview-value">{{ archiveData.totalVacantDays || 0 }} {{ t('merchant.workbench.archive.daysUnit') }}</span>
        </div>
        <div class="overview-item">
          <span class="overview-label">{{ t('merchant.workbench.archive.avgLeaseYears') }}</span>
          <span class="overview-value">{{ archiveData.avgLeaseYears ? `${archiveData.avgLeaseYears} ${t('merchant.workbench.archive.yearsUnit')}` : '-' }}</span>
        </div>
        <div class="overview-item">
          <span class="overview-label">{{ t('merchant.workbench.archive.remainingDays') }}</span>
          <span class="overview-value">
            <span v-if="archiveData.remainingDays !== null && archiveData.remainingDays !== undefined">
              <el-tag v-if="archiveData.remainingDays <= 180" type="danger" size="small">
                {{ archiveData.remainingDays }} {{ t('merchant.workbench.archive.daysUnit') }}
              </el-tag>
              <span v-else>{{ archiveData.remainingDays }} {{ t('merchant.workbench.archive.daysUnit') }}</span>
            </span>
            <span v-else>-</span>
          </span>
        </div>
      </div>

      <!-- 前瞻预警 -->
      <div v-if="archiveData && archiveData.remainingDays !== null && archiveData.remainingDays <= 180" class="warning-banner">
        <el-alert
          :title="t('merchant.workbench.archive.expiryWarning', { days: archiveData.remainingDays })"
          type="warning"
          :closable="false"
          show-icon
        />
      </div>

      <!-- 时间轴 -->
      <div v-if="archiveData && archiveData.timelineEvents && archiveData.timelineEvents.length > 0" class="timeline-section">
        <h4 class="section-title">{{ t('merchant.workbench.archive.timeline') }}</h4>
        <el-timeline>
          <el-timeline-item
            v-for="(event, index) in archiveData.timelineEvents"
            :key="index"
            :type="getEventTypeColor(event.eventType)"
            :timestamp="formatDateRange(event.startDate, event.endDate)"
            placement="top"
            :hollow="event.status === 'UPCOMING'"
          >
            <div class="timeline-event">
              <div class="event-header">
                <el-tag :type="getEventTypeColor(event.eventType)" size="small" effect="dark">
                  {{ getEventTypeName(event.eventType) }}
                </el-tag>
                <el-tag v-if="event.status === 'ACTIVE'" type="success" size="small">
                  {{ t('merchant.workbench.archive.statusActive') }}
                </el-tag>
                <el-tag v-else-if="event.status === 'UPCOMING'" type="info" size="small">
                  {{ t('merchant.workbench.archive.statusUpcoming') }}
                </el-tag>
              </div>
              <div v-if="event.merchantName || event.brandName" class="event-merchant">
                <span class="merchant-name">{{ event.merchantName || '-' }}</span>
                <span v-if="event.brandName" class="brand-name">({{ event.brandName }})</span>
              </div>
              <div v-if="event.contractNo" class="event-detail">
                {{ t('merchant.workbench.archive.contractNo') }}: {{ event.contractNo }}
              </div>
              <div v-if="event.rentAmount" class="event-detail">
                {{ t('merchant.workbench.archive.rentAmount') }}: ¥{{ formatMoney(event.rentAmount) }}/{{ t('merchant.workbench.archive.month') }}
              </div>
              <div v-if="event.monthlySalesAvg" class="event-detail">
                {{ t('merchant.workbench.archive.monthlySales') }}: ¥{{ formatMoney(event.monthlySalesAvg) }}/{{ t('merchant.workbench.archive.month') }}
              </div>
              <div v-if="event.exitReason" class="event-detail">
                {{ t('merchant.workbench.archive.exitReason') }}: {{ event.exitReason }}
              </div>
            </div>
          </el-timeline-item>
        </el-timeline>
      </div>

      <!-- 空状态 -->
      <el-empty
        v-if="archiveData && (!archiveData.timelineEvents || archiveData.timelineEvents.length === 0)"
        :description="t('merchant.workbench.archive.noRecords')"
        :image-size="120"
      />
    </div>
  </el-drawer>
</template>

<script setup>
import { ref, computed } from 'vue'
import { useI18n } from 'vue-i18n'
import { getAssetArchive } from '@/api/merchant/workbench'

const { t } = useI18n()
const emit = defineEmits(['close'])

const visible = ref(false)
const loading = ref(false)
const archiveData = ref(null)
const shopName = ref('')

const drawerTitle = computed(() => {
  return t('merchant.workbench.archive.title', { name: shopName.value || '' })
})

const open = async (assetId, name) => {
  shopName.value = name || ''
  visible.value = true
  loading.value = true
  try {
    const res = await getAssetArchive(assetId)
    archiveData.value = res.data
  } catch (e) {
    console.error('加载铺位档案失败:', e)
  } finally {
    loading.value = false
  }
}

const handleClose = () => {
  visible.value = false
  archiveData.value = null
  emit('close')
}

const getStatusType = (status) => {
  const map = {
    OPERATING: 'success',
    VACANT: 'info',
    RENOVATING: 'warning',
    RESERVED: 'primary'
  }
  return map[status] || 'info'
}

const getStatusLabel = (status) => {
  const map = {
    OPERATING: t('merchant.workbench.archive.operating'),
    VACANT: t('merchant.workbench.archive.vacant'),
    RENOVATING: t('merchant.workbench.archive.renovating'),
    RESERVED: t('merchant.workbench.archive.reserved')
  }
  return map[status] || t('common.unknown')
}

const getEventTypeColor = (type) => {
  const map = {
    CONTRACT: 'success',
    VACANCY: 'info',
    RENOVATION: 'warning',
    EXIT: 'danger',
    INTENTION: 'primary'
  }
  return map[type] || 'info'
}

const getEventTypeName = (type) => {
  const map = {
    CONTRACT: t('merchant.workbench.archive.eventContract'),
    VACANCY: t('merchant.workbench.archive.eventVacancy'),
    RENOVATION: t('merchant.workbench.archive.eventRenovation'),
    EXIT: t('merchant.workbench.archive.eventExit'),
    INTENTION: t('merchant.workbench.archive.eventIntention')
  }
  return map[type] || type
}

const formatDateRange = (start, end) => {
  if (!start) return ''
  const s = start.substring(0, 10)
  if (!end) return s
  const e = end.substring(0, 10)
  return `${s} ~ ${e}`
}

const formatMoney = (val) => {
  if (!val) return '0'
  return Number(val).toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
}

defineExpose({ open })
</script>

<style lang="scss" scoped>
.archive-content {
  padding: 0 20px 20px;
}

.overview-cards {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 16px;
  margin-bottom: 20px;
}

.overview-item {
  background: var(--bg-muted);
  border-radius: 8px;
  padding: 12px 16px;
  display: flex;
  flex-direction: column;
  gap: 4px;

  .overview-label {
    font-size: 12px;
    color: var(--text-secondary);
  }

  .overview-value {
    font-size: 14px;
    font-weight: 600;
    color: var(--text-primary);
    display: flex;
    align-items: center;
    gap: 6px;

    .current-merchant {
      font-weight: normal;
      color: var(--text-secondary);
      font-size: 12px;
    }
  }
}

.warning-banner {
  margin-bottom: 20px;
}

.section-title {
  margin: 0 0 16px;
  font-size: 15px;
  font-weight: 600;
  color: var(--text-primary);
}

.timeline-event {
  .event-header {
    display: flex;
    align-items: center;
    gap: 8px;
    margin-bottom: 4px;
  }

  .event-merchant {
    font-size: 14px;
    color: var(--text-primary);
    margin-bottom: 4px;

    .merchant-name {
      font-weight: 600;
    }

    .brand-name {
      color: var(--text-secondary);
      font-size: 13px;
    }
  }

  .event-detail {
    font-size: 12px;
    color: var(--text-secondary);
    line-height: 1.6;
  }
}
</style>
