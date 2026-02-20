<template>
  <div class="merchant-panel" v-loading="loading">
    <!-- 面板头部 -->
    <div class="panel-header">
      <h3>{{ assetDetail?.name || t('merchant.workbench.assetDetail') }}</h3>
      <el-button :icon="Close" text @click="handleClose" />
    </div>

    <el-scrollbar class="panel-content">
      <!-- 审批状态提示 -->
      <div v-if="pendingApprovals.length > 0" class="approval-banner">
        <el-alert type="warning" :closable="false" show-icon>
          <template #title>
            <span>{{ t('merchant.workbench.approvalPending', { count: pendingApprovals.length }) }}</span>
          </template>
        </el-alert>
      </div>

      <!-- 1. 基本信息（固定） -->
      <el-card class="info-card" shadow="never">
        <template #header>
          <div class="card-header" @click="toggleCard('basic')" style="cursor: pointer;">
            <el-icon><Document /></el-icon>
            <span>{{ t('merchant.workbench.basicInfo') }}</span>
            <el-icon class="collapse-arrow" :class="{ 'is-collapsed': collapsedCards.basic }">
              <ArrowUp />
            </el-icon>
          </div>
        </template>
        <el-collapse-transition>
          <div v-show="!collapsedCards.basic">
            <el-descriptions :column="1" size="small" border>
              <el-descriptions-item :label="t('merchant.workbench.assetCode')">
                {{ assetDetail?.code || '-' }}
              </el-descriptions-item>
              <el-descriptions-item :label="t('common.area')">
                {{ assetDetail?.area ? `${assetDetail.area} ${t('common.squareMeter')}` : '-' }}
              </el-descriptions-item>
              <el-descriptions-item :label="t('merchant.workbench.shopStatus')">
                <el-tag :type="getStatusType(assetDetail?.status)" size="small">
                  {{ getStatusLabel(assetDetail?.status) }}
                </el-tag>
              </el-descriptions-item>
              <el-descriptions-item :label="t('merchant.workbench.merchantProgress')">
                <el-tag :type="merchantProgress.type" size="small">
                  {{ merchantProgress.label }}
                </el-tag>
              </el-descriptions-item>
            </el-descriptions>
            <!-- 业态选择（可编辑） -->
            <div style="margin-top: 12px; padding: 0 12px;">
              <div style="display: flex; align-items: center; gap: 8px;">
                <span style="color: #606266; font-size: 13px; width: 60px;">{{ t('merchant.workbench.businessTypePlanning') }}</span>
                <el-tree-select
                  v-model="selectedBusinessTypeId"
                  :data="businessTypeTree"
                  :props="{ label: 'typeName', value: 'id', children: 'children' }"
                  :placeholder="t('merchant.workbench.selectBusinessType')"
                  clearable
                  filterable
                  check-strictly
                  style="flex: 1"
                  :teleported="false"
                  @change="handleBusinessTypeChange"
                >
                  <template #default="{ data }">
                    <span>
                      <span
                        class="color-dot"
                        :style="{ backgroundColor: data.color || '#909399', width: '8px', height: '8px', borderRadius: '50%', display: 'inline-block', marginRight: '6px' }"
                      />
                      {{ data.typeName }}
                    </span>
                  </template>
                </el-tree-select>
              </div>
            </div>
          </div>
        </el-collapse-transition>
      </el-card>

      <!-- 2. 招商政策（固定） -->
      <el-card class="info-card" shadow="never">
        <template #header>
          <div class="card-header" @click="toggleCard('policy')" style="cursor: pointer;">
            <el-icon><Tickets /></el-icon>
            <span>{{ t('merchant.workbench.policyInfo') }}</span>
            <div class="card-actions" @click.stop>
              <el-button
                v-if="assetDetail?.policyId"
                type="primary"
                text
                size="small"
                @click="emit('action', 'VIEW_POLICY')"
              >
                {{ t('common.detail') }}
              </el-button>
              <el-button
                v-if="assetDetail?.policyId && userStore.hasPermission('merchant:policy:edit')"
                type="primary"
                text
                size="small"
                @click="emit('action', 'EDIT_POLICY')"
              >
                {{ t('common.edit') }}
              </el-button>
            </div>
            <el-icon class="collapse-arrow" :class="{ 'is-collapsed': collapsedCards.policy }">
              <ArrowUp />
            </el-icon>
          </div>
        </template>
        <el-collapse-transition>
          <div v-show="!collapsedCards.policy">
            <template v-if="assetDetail?.policyId">
              <el-descriptions :column="1" size="small" border>
                <el-descriptions-item :label="t('merchant.workbench.policyName')">
                  {{ assetDetail?.policyName || '-' }}
                </el-descriptions-item>
                <el-descriptions-item :label="t('merchant.policy.standardRent')">
                  {{ assetDetail?.standardRent ? `${assetDetail.standardRent} ${t('merchant.policy.unitYuanPerSqmMonth')}` : '-' }}
                </el-descriptions-item>
                <el-descriptions-item :label="t('merchant.policy.managementFee')">
                  {{ assetDetail?.managementFee ? `${assetDetail.managementFee} ${t('merchant.policy.unitYuanPerSqmMonth')}` : '-' }}
                </el-descriptions-item>
              </el-descriptions>
            </template>
            <template v-else-if="userStore.hasPermission('merchant:policy:add')">
              <el-select
                v-model="selectedPolicyId"
                :placeholder="t('merchant.workbench.selectPolicy')"
                filterable
                clearable
                style="width: 100%"
                :loading="loadingPolicies"
                @focus="loadPolicies"
                @change="handlePolicySelect"
              >
                <el-option
                  v-for="policy in policyOptions"
                  :key="policy.id"
                  :label="policy.policyName"
                  :value="policy.id"
                >
                  <span>{{ policy.policyName }}</span>
                  <span style="float: right; color: #909399; font-size: 12px">
                    {{ policy.standardRent ? `${policy.standardRent}${t('merchant.policy.unitYuanPerSqmMonth')}` : '' }}
                  </span>
                </el-option>
              </el-select>
            </template>
            <el-empty v-else :description="t('merchant.workbench.noPolicy')" :image-size="60" />
          </div>
        </el-collapse-transition>
      </el-card>

      <!-- 3. 动态业务卡片（根据状态三选一） -->

      <!-- 3a. 合同信息卡片 -->
      <el-card v-if="activeBusinessCard === 'CONTRACT'" class="info-card" shadow="never">
        <template #header>
          <div class="card-header" @click="toggleCard('business')" style="cursor: pointer;">
            <el-icon><Document /></el-icon>
            <span>{{ t('merchant.workbench.contractInfo') }}</span>
            <div class="card-actions" @click.stop>
              <el-button
                type="primary"
                text
                size="small"
                @click="emitAction('VIEW_CONTRACT')"
              >
                {{ t('common.detail') }}
              </el-button>
              <el-button
                type="warning"
                text
                size="small"
                @click="emitAction('VIEW_RENOVATION')"
              >
                {{ t('merchant.workbench.renovation') }}
              </el-button>
            </div>
            <el-icon class="collapse-arrow" :class="{ 'is-collapsed': collapsedCards.business }">
              <ArrowUp />
            </el-icon>
          </div>
        </template>
        <el-collapse-transition>
          <div v-show="!collapsedCards.business">
            <el-descriptions :column="1" size="small" border>
              <el-descriptions-item :label="t('merchant.contract.contractNo')">
                {{ assetDetail?.contractNo || '-' }}
              </el-descriptions-item>
              <el-descriptions-item :label="t('merchant.contract.contractStatus')">
                <el-tag :type="getContractStatusType(assetDetail?.contractStatus)" size="small">
                  {{ getContractStatusLabel(assetDetail?.contractStatus) }}
                </el-tag>
              </el-descriptions-item>
              <el-descriptions-item :label="t('merchant.contract.contractPeriod')">
                <span v-if="assetDetail?.contractStart && assetDetail?.contractEnd">
                  {{ assetDetail.contractStart }} 至 {{ assetDetail.contractEnd }}
                </span>
                <span v-else>-</span>
              </el-descriptions-item>
            </el-descriptions>
          </div>
        </el-collapse-transition>
      </el-card>

      <!-- 3b. 意向信息卡片 -->
      <el-card v-else-if="activeBusinessCard === 'INTENTION'" class="info-card" shadow="never">
        <template #header>
          <div class="card-header" @click="toggleCard('business')" style="cursor: pointer;">
            <el-icon><UserFilled /></el-icon>
            <span>{{ t('merchant.workbench.intentionInfo') }}</span>
            <div class="card-actions" @click.stop>
              <el-button
                type="primary"
                text
                size="small"
                @click="emitAction('VIEW_INTENTION_DETAIL')"
              >
                {{ t('common.detail') }}
              </el-button>
              <el-button
                v-if="userStore.hasPermission('merchant:contract:add')"
                type="primary"
                text
                size="small"
                :disabled="pendingApprovals.length > 0"
                @click="emitAction('SIGN_CONTRACT')"
              >
                {{ t('merchant.workbench.signContract') }}
              </el-button>
              <el-button
                v-if="userStore.hasPermission('merchant:intention:edit')"
                type="success"
                text
                size="small"
                :disabled="pendingApprovals.length > 0"
                @click="emitAction('CONVERT_CONTRACT')"
              >
                {{ t('merchant.workbench.convert') }}
              </el-button>
              <el-button
                v-if="userStore.hasPermission('merchant:intention:edit')"
                type="danger"
                text
                size="small"
                @click="emitAction('CANCEL_INTENTION')"
              >
                {{ t('common.cancel') }}
              </el-button>
            </div>
            <el-icon class="collapse-arrow" :class="{ 'is-collapsed': collapsedCards.business }">
              <ArrowUp />
            </el-icon>
          </div>
        </template>
        <el-collapse-transition>
          <div v-show="!collapsedCards.business">
            <el-descriptions :column="1" size="small" border>
              <el-descriptions-item :label="t('merchant.intention.intentionStatus')">
                <el-tag :type="getIntentionStatusType(assetDetail?.intentionStatus)" size="small">
                  {{ getIntentionStatusLabel(assetDetail?.intentionStatus) }}
                </el-tag>
              </el-descriptions-item>
              <el-descriptions-item :label="t('merchant.intention.merchantName')">
                {{ assetDetail?.merchantName || '-' }}
              </el-descriptions-item>
              <el-descriptions-item :label="t('merchant.intention.brandName')">
                {{ assetDetail?.brandName || '-' }}
              </el-descriptions-item>
              <el-descriptions-item :label="t('merchant.intention.proposedRent')">
                {{ assetDetail?.proposedRent ? `${assetDetail.proposedRent} ${t('merchant.policy.unitYuanPerSqmMonth')}` : '-' }}
              </el-descriptions-item>
            </el-descriptions>
          </div>
        </el-collapse-transition>
      </el-card>

      <!-- 3c. 洽谈记录卡片（默认） -->
      <el-card v-else class="info-card" shadow="never">
        <template #header>
          <div class="card-header" @click="toggleCard('business')" style="cursor: pointer;">
            <el-icon><ChatDotRound /></el-icon>
            <span>{{ t('merchant.workbench.negotiationRecords') }}</span>
            <div class="card-actions" @click.stop>
              <el-button
                type="primary"
                text
                size="small"
                @click="emitAction('VIEW_NEGOTIATION_LIST')"
              >
                {{ t('common.detail') }}
              </el-button>
              <el-button
                v-if="userStore.hasPermission('merchant:negotiation:add')"
                type="primary"
                text
                size="small"
                @click="emitAction('ADD_NEGOTIATION')"
              >
                {{ t('common.add') }}
              </el-button>
              <el-button
                v-if="userStore.hasPermission('merchant:intention:add')"
                type="success"
                text
                size="small"
                @click="emitAction('CREATE_INTENTION')"
              >
                {{ t('merchant.workbench.createIntention') }}
              </el-button>
            </div>
            <el-icon class="collapse-arrow" :class="{ 'is-collapsed': collapsedCards.business }">
              <ArrowUp />
            </el-icon>
          </div>
        </template>
        <el-collapse-transition>
          <div v-show="!collapsedCards.business">
            <template v-if="latestNegotiation">
              <div class="negotiation-summary">
                <div class="negotiation-header">
                  <span class="negotiation-merchant">{{ latestNegotiation.merchantName || t('merchant.negotiation.unknownMerchant') }}</span>
                  <span class="negotiation-date">{{ formatDate(latestNegotiation.negotiationDate || latestNegotiation.createTime) }}</span>
                </div>
                <el-tag size="small" :type="getNegotiationResultType(latestNegotiation.result || latestNegotiation.negotiationResult)">
                  {{ latestNegotiation.result || latestNegotiation.negotiationResult || '待跟进' }}
                </el-tag>
              </div>
            </template>
            <el-empty v-else :description="t('merchant.negotiation.noRecords')" :image-size="60" />
          </div>
        </el-collapse-transition>
      </el-card>

      <!-- 4. 生命周期时间轴（固定，放最后） -->
      <el-card class="info-card lifecycle-card" shadow="never">
        <template #header>
          <div class="card-header" @click="toggleCard('lifecycle')" style="cursor: pointer;">
            <el-icon><Timer /></el-icon>
            <span>{{ t('merchant.workbench.lifecycle') }}</span>
            <el-icon class="collapse-arrow" :class="{ 'is-collapsed': collapsedCards.lifecycle }">
              <ArrowUp />
            </el-icon>
          </div>
        </template>
        <el-collapse-transition>
          <div v-show="!collapsedCards.lifecycle">
            <LifecycleTimeline
              :lifecycle-data="lifecycleData"
              :pending-approvals="pendingApprovals"
              @action="handleLifecycleAction"
            />
          </div>
        </el-collapse-transition>
      </el-card>
    </el-scrollbar>
  </div>
</template>

<script setup>
import { ref, computed, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import { Document, Tickets, UserFilled, Timer, ChatDotRound, ArrowUp, Close } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { useUserStore } from '@/stores/user'
import { getPolicyList } from '@/api/merchant/policy'
import { setAssetPolicy, setAssetBusinessType } from '@/api/merchant/workbench'
import { businessTypeApi } from '@/api/system/businessType'
import LifecycleTimeline from './LifecycleTimeline.vue'

const { t } = useI18n()
const userStore = useUserStore()

const props = defineProps({
  assetDetail: {
    type: Object,
    default: null
  },
  lifecycleData: {
    type: Object,
    default: null
  },
  negotiationRecords: {
    type: Array,
    default: () => []
  },
  pendingApprovals: {
    type: Array,
    default: () => []
  },
  loading: {
    type: Boolean,
    default: false
  }
})

const emit = defineEmits(['close', 'action'])

// ==================== 卡片收起/展开 ====================
const collapsedCards = ref({
  basic: false,
  policy: false,
  business: false,
  lifecycle: false
})

// ==================== 政策选择器 ====================
const policyOptions = ref([])
const loadingPolicies = ref(false)
const selectedPolicyId = ref(null)

const loadPolicies = async () => {
  if (policyOptions.value.length > 0) return // 已加载过
  loadingPolicies.value = true
  try {
    const res = await getPolicyList({ status: 1 })
    policyOptions.value = res.data || []
  } catch (e) {
    console.error('加载政策列表失败:', e)
  } finally {
    loadingPolicies.value = false
  }
}

const handlePolicySelect = async (policyId) => {
  if (!policyId || !props.assetDetail?.id) return
  try {
    await setAssetPolicy(props.assetDetail.id, policyId)
    ElMessage.success(t('merchant.workbench.policyLinked'))
    selectedPolicyId.value = null
    emit('action', 'REFRESH')
  } catch (e) {
    ElMessage.error(t('merchant.workbench.policyLinkFailed'))
  }
}

// ==================== 业态选择器 ====================
const businessTypeTree = ref([])
const loadingBusinessTypes = ref(false)
const selectedBusinessTypeId = ref(null)

const loadBusinessTypes = async () => {
  if (businessTypeTree.value.length > 0) return // 已加载过
  loadingBusinessTypes.value = true
  try {
    const res = await businessTypeApi.getBusinessTypeTree()
    businessTypeTree.value = res.data || []
  } catch (e) {
    console.error('加载业态列表失败:', e)
  } finally {
    loadingBusinessTypes.value = false
  }
}

const handleBusinessTypeChange = async (typeId) => {
  if (!props.assetDetail?.id) return
  try {
    await setAssetBusinessType(props.assetDetail.id, typeId || 0)
    ElMessage.success(typeId ? t('merchant.workbench.businessTypeSet') : t('merchant.workbench.businessTypeCleared'))
    emit('action', 'REFRESH')
  } catch (e) {
    ElMessage.error(t('merchant.workbench.businessTypeFailed'))
  }
}

// 监听资产变化，同步业态选择器
watch(() => props.assetDetail, (newVal) => {
  selectedPolicyId.value = null
  selectedBusinessTypeId.value = newVal?.businessTypeId || null
  // 预加载业态列表
  if (newVal?.id && businessTypeTree.value.length === 0) {
    loadBusinessTypes()
  }
}, { immediate: true })

const toggleCard = (key) => {
  collapsedCards.value[key] = !collapsedCards.value[key]
}

// ==================== 动态业务卡片 ====================
const activeBusinessCard = computed(() => {
  if (props.assetDetail?.contractId) return 'CONTRACT'
  if (props.assetDetail?.intentionStatus === 'ACTIVE') return 'INTENTION'
  return 'NEGOTIATION'
})

const latestNegotiation = computed(() => {
  return props.negotiationRecords.length > 0 ? props.negotiationRecords[0] : null
})

// ==================== 招商进度（前端派生，独立于铺位状态） ====================
const merchantProgress = computed(() => {
  const detail = props.assetDetail
  if (!detail) return { label: t('common.unknown'), type: 'info' }

  if (detail.status === 'RENTED') return { label: t('merchant.workbench.progressEntered'), type: 'success' }
  if (detail.intentionStatus === 'CONVERTED' || detail.contractId) return { label: t('merchant.workbench.progressSigned'), type: 'primary' }
  if (detail.intentionStatus === 'ACTIVE') return { label: t('merchant.workbench.progressActive'), type: 'warning' }
  if (props.negotiationRecords.length > 0 || detail.negotiationCount > 0) return { label: t('merchant.workbench.progressNegotiating'), type: 'info' }
  if (detail.status === 'RESERVED') return { label: t('merchant.workbench.statusReserved'), type: 'info' }
  if (detail.status === 'MAINTENANCE') return { label: t('merchant.workbench.statusMaintenance'), type: 'danger' }
  return { label: t('merchant.workbench.progressVacant'), type: 'info' }
})

// ==================== 状态映射 ====================
const getStatusType = (status) => {
  const map = {
    RENTED: 'success',
    AVAILABLE: 'primary',
    RESERVED: 'warning',
    MAINTENANCE: 'danger'
  }
  return map[status] || 'info'
}

const getStatusLabel = (status) => {
  const map = {
    RENTED: t('merchant.workbench.statusRented'),
    AVAILABLE: t('merchant.workbench.statusAvailable'),
    RESERVED: t('merchant.workbench.statusReserved'),
    MAINTENANCE: t('merchant.workbench.statusMaintenance')
  }
  return map[status] || t('common.unknown')
}

const getIntentionStatusType = (status) => {
  const map = {
    CONVERTED: 'success',
    ACTIVE: 'warning',
    EXPIRED: 'info',
    CANCELLED: 'danger'
  }
  return map[status] || 'info'
}

const getIntentionStatusLabel = (status) => {
  const map = {
    CONVERTED: t('merchant.workbench.intentionConverted'),
    ACTIVE: t('merchant.workbench.intentionActive'),
    EXPIRED: t('merchant.workbench.intentionExpired'),
    CANCELLED: t('merchant.workbench.intentionCancelled')
  }
  return map[status] || t('common.unknown')
}

const getContractStatusType = (status) => {
  const map = {
    DRAFT: 'info',
    PENDING: 'warning',
    ACTIVE: 'success',
    EXPIRED: 'info',
    TERMINATED: 'danger'
  }
  return map[status] || 'info'
}

const getContractStatusLabel = (status) => {
  const map = {
    DRAFT: t('merchant.workbench.contractDraft'),
    PENDING: t('merchant.workbench.contractPending'),
    ACTIVE: t('merchant.workbench.contractActive'),
    EXPIRED: t('merchant.workbench.contractExpired'),
    TERMINATED: t('merchant.workbench.contractTerminated')
  }
  return map[status] || t('common.unknown')
}

const getNegotiationResultType = (result) => {
  if (!result || result === '待跟进') return 'info'
  if (result.includes('成功') || result.includes('达成')) return 'success'
  if (result.includes('失败') || result.includes('拒绝')) return 'danger'
  return 'warning'
}

const formatDate = (date) => {
  if (!date) return '-'
  return new Date(date).toLocaleDateString('zh-CN')
}

const handleClose = () => {
  emit('close')
}

const emitAction = (action, data) => {
  emit('action', { action, data })
}

const handleLifecycleAction = (action) => {
  emit('action', action)
}
</script>

<style scoped lang="scss">
.merchant-panel {
  height: 100%;
  display: flex;
  flex-direction: column;
  background: #fff;

  .panel-header {
    padding: 16px;
    border-bottom: 1px solid #e4e7ed;
    display: flex;
    justify-content: space-between;
    align-items: center;

    h3 {
      margin: 0;
      font-size: 16px;
      font-weight: 600;
      color: #303133;
    }
  }

  .approval-banner {
    padding: 12px 16px 0;
  }

  .panel-content {
    flex: 1;
    overflow: hidden;

    .info-card {
      margin: 16px;
      margin-top: 0;

      &:first-child {
        margin-top: 16px;
      }

      .card-header {
        display: flex;
        align-items: center;
        gap: 8px;
        font-weight: 600;
        color: #303133;

        .el-button, .card-actions {
          margin-left: auto;
        }

        .card-actions {
          display: flex;
          gap: 4px;
          margin-left: auto;
        }

        .collapse-arrow {
          margin-left: 8px;
          transition: transform 0.3s;
          color: #909399;
          flex-shrink: 0;

          &.is-collapsed {
            transform: rotate(180deg);
          }
        }
      }

      :deep(.el-card__header) {
        padding: 12px 16px;
        background: #fafafa;
      }

      :deep(.el-card__body) {
        padding: 12px 16px;
      }

      :deep(.el-descriptions__label) {
        width: 80px;
        background: #fafafa;
      }

      :deep(.el-empty__description) {
        margin-top: 8px;
      }
    }

    .lifecycle-card {
      :deep(.el-card__body) {
        padding: 0;
      }
    }
  }
}

.negotiation-summary {
  .negotiation-header {
    display: flex;
    justify-content: space-between;
    align-items: center;
    margin-bottom: 8px;

    .negotiation-merchant {
      font-size: 13px;
      font-weight: 600;
      color: #303133;
    }

    .negotiation-date {
      font-size: 12px;
      color: #909399;
    }
  }
}
</style>
