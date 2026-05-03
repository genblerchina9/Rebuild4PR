<template>
  <div class="merchant-panel" v-loading="loading">
    <!-- 面板头部 -->
    <div class="panel-header">
      <h3>{{ assetDetail?.name || t('merchant.workbench.assetDetail') }}</h3>
      <div class="header-actions">
        <el-tooltip v-if="assetDetail?.id" :content="t('merchant.workbench.archive.openArchive')" placement="bottom">
          <el-button :icon="Clock" text @click="openArchive" />
        </el-tooltip>
        <el-button :icon="Close" text @click="handleClose" />
      </div>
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

      <!-- 1. 基本信息（无激活节点时显示） -->
      <el-card v-show="!activeNodeKey" class="info-card" shadow="never">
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
          </div>
        </el-collapse-transition>
      </el-card>

      <!-- 1b. 模拟落位（点击 BUSINESS_PLAN 节点时显示，仅铺位/写字间） -->
      <el-card v-if="isFullFlowAsset && activeNodeKey === 'BUSINESS_PLAN'" class="info-card" shadow="never">
        <template #header>
          <div class="card-header" @click="toggleCard('simPlacement')" style="cursor: pointer;">
            <el-icon><Location /></el-icon>
            <span>{{ t('merchant.workbench.simulatedPlacementInfo') }}</span>
            <span v-if="simulatedPlacementCount > 0" class="record-count">({{ simulatedPlacementCount }})</span>
            <div class="card-actions" @click.stop>
              <el-button
                v-if="simulatedPlacementCount > 0"
                type="primary"
                text
                size="small"
                @click="emitAction('VIEW_PLACEMENT', { assetId: assetDetail?.id })"
              >
                {{ t('common.detail') }}
              </el-button>
            </div>
            <el-icon class="collapse-arrow" :class="{ 'is-collapsed': collapsedCards.simPlacement }">
              <ArrowUp />
            </el-icon>
          </div>
        </template>
        <el-collapse-transition>
          <div v-show="!collapsedCards.simPlacement">
            <template v-if="simulatedPlacementCount > 0">
              <div
                v-for="(item, index) in displayedSimulatedPlacements"
                :key="item.id"
                class="record-item record-item--detail"
                :class="{ 'record-item--border': index < displayedSimulatedPlacements.length - 1 }"
              >
                <div class="record-info">
                  <div class="record-row">
                    <span class="record-brand">{{ item.brandName || item.merchantName || '-' }}</span>
                  </div>
                  <div class="record-row record-row--secondary">
                    <span>{{ getBrandTypeName(item.brandType) }}</span>
                    <el-divider direction="vertical" />
                    <span>{{ getBrandLevelName(item.brandLevel) }}</span>
                    <el-divider direction="vertical" />
                    <span>{{ item.businessTypeName || '-' }}</span>
                  </div>
                </div>
              </div>
            </template>
            <el-empty v-else :description="t('merchant.workbench.noSimulatedPlacement')" :image-size="60" />
          </div>
        </el-collapse-transition>
      </el-card>

      <!-- 2. 招商政策（点击 POLICY_SETTING 节点时显示，仅铺位/写字间） -->
      <el-card v-if="isFullFlowAsset && activeNodeKey === 'POLICY_SETTING'" class="info-card" shadow="never">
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
              <div v-if="!assetDetail?.contractId && userStore.hasPermission('merchant:policy:add')" style="margin-top: 12px">
                <el-select
                  v-model="selectedPolicyId"
                  :placeholder="t('merchant.workbench.changePolicy')"
                  filterable
                  clearable
                  style="width: 100%"
                  :loading="loadingPolicies"
                  @focus="loadPolicies"
                  @change="handlePolicySelect"
                >
                  <el-option
                    v-for="policy in otherPolicyOptions"
                    :key="policy.id"
                    :label="policy.policyName"
                    :value="policy.id"
                  >
                    <span>{{ policy.policyName }}</span>
                    <span style="float: right; color: var(--text-secondary); font-size: 12px">
                      {{ policy.standardRent ? `${policy.standardRent}${t('merchant.policy.unitYuanPerSqmMonth')}` : '' }}
                    </span>
                  </el-option>
                </el-select>
              </div>
            </template>
            <el-empty v-else :description="t('merchant.workbench.noPolicy')" :image-size="60" />
          </div>
        </el-collapse-transition>
      </el-card>

      <!-- 3. 业务卡片（并列显示，合同/意向/洽谈各自独立展示） -->

      <!-- 3a. 合同信息卡片（点击 CONTRACT_SIGNED 节点时显示） -->
      <el-card v-show="activeNodeKey === 'CONTRACT_SIGNED'" class="info-card" shadow="never">
        <template #header>
          <div class="card-header" @click="toggleCard('contract')" style="cursor: pointer;">
            <el-icon><Document /></el-icon>
            <span>{{ t('merchant.workbench.contractInfo') }}</span>
            <span v-if="contractRecords.length > 0" class="record-count">({{ contractRecords.length }})</span>
            <div class="card-actions" @click.stop>
              <el-button
                v-if="contractRecords.length > 1"
                type="primary"
                text
                size="small"
                @click="emitAction('VIEW_CONTRACT_LIST')"
              >
                {{ t('common.viewAll') }}
              </el-button>
              <el-button
                v-if="userStore.hasPermission('merchant:contract:add')"
                type="success"
                text
                size="small"
                @click="emitAction('SIGN_CONTRACT')"
              >
                {{ t('common.add') }}
              </el-button>
            </div>
            <el-icon class="collapse-arrow" :class="{ 'is-collapsed': collapsedCards.contract }">
              <ArrowUp />
            </el-icon>
          </div>
        </template>
        <el-collapse-transition>
          <div v-show="!collapsedCards.contract">
            <template v-if="contractRecords.length > 0">
              <div
                v-for="(item, index) in displayedContracts"
                :key="item.id"
                class="record-item"
                :class="{ 'record-item--border': index < displayedContracts.length - 1 }"
              >
                <div class="record-info">
                  <span class="record-brand">{{ item.contractNo || '-' }}</span>
                  <el-tag size="small" :type="getContractStatusType(item.contractStatus)">
                    {{ getContractStatusLabel(item.contractStatus) }}
                  </el-tag>
                </div>
                <el-button
                  type="primary"
                  text
                  size="small"
                  @click="emitAction('VIEW_CONTRACT')"
                >
                  {{ t('common.detail') }}
                </el-button>
              </div>
            </template>
            <el-empty v-else :description="t('merchant.workbench.noContract')" :image-size="60" />
          </div>
        </el-collapse-transition>
      </el-card>

      <!-- 3b. 洽谈记录卡片（点击 NEGOTIATION 节点时显示） -->
      <el-card v-show="activeNodeKey === 'NEGOTIATION'" class="info-card" shadow="never">
        <template #header>
          <div class="card-header" @click="toggleCard('negotiation')" style="cursor: pointer;">
            <el-icon><ChatDotRound /></el-icon>
            <span>{{ t('merchant.workbench.negotiationRecords') }}</span>
            <span v-if="negotiationRecords.length > 0" class="record-count">({{ negotiationTotal }})</span>
            <div class="card-actions" @click.stop>
              <el-button
                v-if="negotiationTotal > 1"
                type="primary"
                text
                size="small"
                @click="emitAction('VIEW_NEGOTIATION_LIST')"
              >
                {{ t('common.viewAll') }}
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
            </div>
            <el-icon class="collapse-arrow" :class="{ 'is-collapsed': collapsedCards.negotiation }">
              <ArrowUp />
            </el-icon>
          </div>
        </template>
        <el-collapse-transition>
          <div v-show="!collapsedCards.negotiation">
            <template v-if="negotiationRecords.length > 0">
              <div
                v-for="(item, index) in displayedNegotiations"
                :key="item.id"
                class="record-item"
                :class="{ 'record-item--border': index < displayedNegotiations.length - 1 }"
              >
                <div class="record-info">
                  <span class="record-brand">{{ item.brandName || item.merchantName || t('merchant.negotiation.unknownMerchant') }}</span>
                  <el-tag size="small" :type="getNegotiationResultType(item.result || item.negotiationResult)">
                    {{ item.result || item.negotiationResult || t('merchant.workbench.resultPending') }}
                  </el-tag>
                </div>
                <el-button
                  v-if="!item.intentionId"
                  type="success"
                  text
                  size="small"
                  @click="emitAction('CREATE_INTENTION_FROM_NEGOTIATION', item)"
                >
                  {{ t('merchant.workbench.createIntentionFromNeg') }}
                </el-button>
                <el-button
                  type="primary"
                  text
                  size="small"
                  @click="emitAction('VIEW_NEGOTIATION_LIST')"
                >
                  {{ t('common.detail') }}
                </el-button>
              </div>
            </template>
            <el-empty v-else :description="t('merchant.negotiation.noRecords')" :image-size="60" />
          </div>
        </el-collapse-transition>
      </el-card>

      <!-- 3c. 意向记录卡片（点击 INTENTION 节点时显示） -->
      <el-card v-show="activeNodeKey === 'INTENTION'" class="info-card" shadow="never">
        <template #header>
          <div class="card-header" @click="toggleCard('intention')" style="cursor: pointer;">
            <el-icon><UserFilled /></el-icon>
            <span>{{ t('merchant.workbench.intentionInfo') }}</span>
            <span v-if="intentionRecords.length > 0" class="record-count">({{ intentionRecords.length }})</span>
            <div class="card-actions" @click.stop>
              <el-button
                v-if="intentionRecords.length > 3"
                type="primary"
                text
                size="small"
                @click="emitAction('VIEW_INTENTION_DETAIL')"
              >
                {{ t('common.viewAll') }}
              </el-button>
              <el-button
                v-if="userStore.hasPermission('merchant:intention:add')"
                type="success"
                text
                size="small"
                @click="emitAction('CREATE_INTENTION')"
              >
                {{ t('common.add') }}
              </el-button>
            </div>
            <el-icon class="collapse-arrow" :class="{ 'is-collapsed': collapsedCards.intention }">
              <ArrowUp />
            </el-icon>
          </div>
        </template>
        <el-collapse-transition>
          <div v-show="!collapsedCards.intention">
            <template v-if="intentionRecords.length > 0">
              <div
                v-for="(item, index) in displayedIntentions"
                :key="item.id"
                class="record-item"
                :class="{ 'record-item--border': index < displayedIntentions.length - 1 }"
              >
                <div class="record-info">
                  <span class="record-brand">{{ item.brandName || item.merchantName || '-' }}</span>
                  <el-tag size="small" :type="getIntentionStatusType(item.intentionStatus)">
                    {{ getIntentionStatusLabel(item.intentionStatus) }}
                  </el-tag>
                </div>
                <el-button
                  type="primary"
                  text
                  size="small"
                  @click="emitAction('VIEW_INTENTION_DETAIL')"
                >
                  {{ t('common.detail') }}
                </el-button>
              </div>
            </template>
            <el-empty v-else :description="t('merchant.intention.noRecords')" :image-size="60" />
          </div>
        </el-collapse-transition>
      </el-card>

      <!-- 3d. 正式落位卡片（点击 FORMAL_PLACEMENT 节点时显示，仅铺位/写字间） -->
      <el-card v-if="isFullFlowAsset && activeNodeKey === 'FORMAL_PLACEMENT'" class="info-card" shadow="never">
        <template #header>
          <div class="card-header" @click="toggleCard('placement')" style="cursor: pointer;">
            <el-icon><Location /></el-icon>
            <span>{{ t('merchant.workbench.placementInfo') }}</span>
            <span v-if="formalPlacementCount > 0" class="record-count">({{ formalPlacementCount }})</span>
            <div class="card-actions" @click.stop>
              <el-button
                v-if="formalPlacementCount > 0"
                type="primary"
                text
                size="small"
                @click="emitAction('VIEW_FORMAL_PLACEMENT')"
              >
                {{ t('common.viewAll') }}
              </el-button>
              <el-button
                v-if="userStore.hasPermission('merchant:placement:add')"
                type="success"
                text
                size="small"
                @click="emitAction('CREATE_FORMAL_PLACEMENT')"
              >
                {{ t('common.add') }}
              </el-button>
            </div>
            <el-icon class="collapse-arrow" :class="{ 'is-collapsed': collapsedCards.placement }">
              <ArrowUp />
            </el-icon>
          </div>
        </template>
        <el-collapse-transition>
          <div v-show="!collapsedCards.placement">
            <template v-if="formalPlacementCount > 0">
              <div
                v-for="(item, index) in displayedPlacements"
                :key="item.id"
                class="record-item"
                :class="{ 'record-item--border': index < displayedPlacements.length - 1 }"
              >
                <div class="record-info">
                  <span class="record-brand">{{ item.brandName || item.merchantName || '-' }}</span>
                  <el-tag size="small" :type="getPlacementStatusType(item.placementStatus)">
                    {{ getPlacementStatusLabel(item.placementStatus) }}
                  </el-tag>
                </div>
                <el-button
                  type="primary"
                  text
                  size="small"
                  @click="emitAction('VIEW_FORMAL_PLACEMENT')"
                >
                  {{ t('common.detail') }}
                </el-button>
              </div>
            </template>
            <el-empty v-else :description="t('merchant.formalPlacement.noRecords')" :image-size="60" />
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
              :asset-type="assetType"
              :pending-approvals="pendingApprovals"
              :active-node-key="activeNodeKey"
              @action="handleLifecycleAction"
              @stage-click="handleStageClick"
            />
          </div>
        </el-collapse-transition>
      </el-card>
    </el-scrollbar>

    <!-- 铺位档案 Drawer -->
    <AssetArchiveDrawer ref="archiveDrawerRef" />
  </div>
</template>

<script setup>
import { ref, computed, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import { Document, Tickets, UserFilled, Timer, ChatDotRound, ArrowUp, Close, Location } from '@element-plus/icons-vue'
import { Clock } from 'lucide-vue-next'
import { ElMessage } from 'element-plus'
import { useUserStore } from '@/stores/user'
import { getPolicyList } from '@/api/merchant/policy'
import { setAssetPolicy } from '@/api/merchant/workbench'
import LifecycleTimeline from './LifecycleTimeline.vue'
import AssetArchiveDrawer from './AssetArchiveDrawer.vue'

const { t } = useI18n()
const userStore = useUserStore()

// 资产类型是否支持完整招商流程（铺位 + 写字间）
const isFullFlowAsset = computed(() => ['SHOP', 'OFFICE_SPACE'].includes(props.assetType))
// 受限资产类型只能操作：洽谈、意向、签约
const restrictedStages = ['NEGOTIATION', 'INTENTION', 'CONTRACT_SIGNED']

const props = defineProps({
  assetDetail: {
    type: Object,
    default: null
  },
  assetType: {
    type: String,
    default: 'SHOP'
  },
  lifecycleData: {
    type: Object,
    default: null
  },
  intentionRecords: {
    type: Array,
    default: () => []
  },
  negotiationRecords: {
    type: Array,
    default: () => []
  },
  contractRecords: {
    type: Array,
    default: () => []
  },
  placementRecords: {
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
// 默认：只展开基本信息和招商进度链
const collapsedCards = ref({
  basic: false,
  simPlacement: true,
  policy: true,
  contract: true,
  intention: true,
  negotiation: true,
  placement: true,
  lifecycle: false
})

// 当前激活的节点 key（点击进度链节点后，非空表示已激活某个节点）
const activeNodeKey = ref(null)

// 生命周期节点点击 → 激活该节点，隐藏基本信息，只显示对应卡片
const handleStageClick = (stageKey) => {
  // 点击已激活的节点 → 取消激活，恢复默认
  if (activeNodeKey.value === stageKey) {
    activeNodeKey.value = null
    collapsedCards.value = {
      basic: false,
      simPlacement: true,
      policy: true,
      contract: true,
      intention: true,
      negotiation: true,
      placement: true,
      lifecycle: false
    }
    return
  }
  activeNodeKey.value = stageKey
  // 收起所有卡片
  Object.keys(collapsedCards.value).forEach(key => {
    collapsedCards.value[key] = true
  })
  // 基本信息隐藏，只展开对应卡片和进度链
  collapsedCards.value.lifecycle = false
  switch (stageKey) {
    case 'POLICY_SETTING':
      collapsedCards.value.policy = false
      break
    case 'NEGOTIATION':
      collapsedCards.value.negotiation = false
      break
    case 'INTENTION':
      collapsedCards.value.intention = false
      break
    case 'FORMAL_PLACEMENT':
      collapsedCards.value.placement = false
      break
    case 'CONTRACT_SIGNED':
      collapsedCards.value.contract = false
      break
    case 'BUSINESS_PLAN':
      collapsedCards.value.simPlacement = false
      break
  }
}

// ==================== 政策选择器 ====================
const policyOptions = ref([])
const loadingPolicies = ref(false)
const selectedPolicyId = ref(null)

// 排除当前已设置的政策
const otherPolicyOptions = computed(() => {
  const currentId = props.assetDetail?.policyId
  if (!currentId) return policyOptions.value
  return policyOptions.value.filter(p => String(p.id) !== String(currentId))
})

const loadPolicies = async () => {
  if (policyOptions.value.length > 0) return // 已加载过
  loadingPolicies.value = true
  try {
    const res = await getPolicyList({ status: 1 })
    // 仅显示大政策（policyLevel=0），过滤掉资源政策（policyLevel=1）
    policyOptions.value = (res.data || []).filter(p => p.policyLevel === 0)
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

// 监听资产变化，重置政策选择器
watch(() => props.assetDetail, () => {
  selectedPolicyId.value = null
}, { immediate: true })

const toggleCard = (key) => {
  collapsedCards.value[key] = !collapsedCards.value[key]
}

// ==================== 业务卡片数据 ====================
// 意向面板展示前3条记录（一个铺位可能有多条意向）
const displayedIntentions = computed(() => {
  return props.intentionRecords.slice(0, 3)
})

const displayedContracts = computed(() => {
  return props.contractRecords.slice(0, 1)
})

const displayedNegotiations = computed(() => {
  return props.negotiationRecords.slice(0, 1)
})

const displayedPlacements = computed(() => {
  // 仅显示正式落位（isFormal=1），过滤掉模拟落位（isFormal=0或null）
  const formalRecords = props.placementRecords.filter(r => r.isFormal === 1)
  return formalRecords.slice(0, 1)
})

// 正式落位数量（用于计数badge，与显示保持一致）
const formalPlacementCount = computed(() => {
  return props.placementRecords.filter(r => r.isFormal === 1).length
})

// 模拟落位列表（isFormal=0 或 null）
const displayedSimulatedPlacements = computed(() => {
  return props.placementRecords.filter(r => r.isFormal === 0 || r.isFormal === null || r.isFormal === undefined).slice(0, 3)
})

const simulatedPlacementCount = computed(() => {
  return props.placementRecords.filter(r => r.isFormal === 0 || r.isFormal === null || r.isFormal === undefined).length
})

const negotiationTotal = computed(() => {
  return props.assetDetail?.negotiationCount || props.negotiationRecords.length
})

// ==================== 招商进度（前端派生，独立于铺位状态） ====================
const merchantProgress = computed(() => {
  const detail = props.assetDetail
  if (!detail) return { label: t('common.unknown'), type: 'info' }

  if (detail.status === 'PENDING_EXIT') return { label: t('merchant.workbench.statusPendingExit'), type: 'warning' }
  if (detail.status === 'RENTED' || detail.status === 'OPERATING') return { label: t('merchant.workbench.progressEntered'), type: 'success' }
  if (detail.contractId) return { label: t('merchant.workbench.progressSigned'), type: 'primary' }
  if (props.intentionRecords.length > 0) return { label: t('merchant.workbench.progressActive'), type: 'warning' }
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
    MAINTENANCE: 'danger',
    OPERATING: 'success'
  }
  return map[status] || 'info'
}

const getStatusLabel = (status) => {
  const map = {
    RENTED: t('merchant.workbench.statusRented'),
    AVAILABLE: t('merchant.workbench.statusAvailable'),
    RESERVED: t('merchant.workbench.statusReserved'),
    MAINTENANCE: t('merchant.workbench.statusMaintenance'),
    OPERATING: t('merchant.workbench.statusOperating')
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

const getPlacementStatusType = (status) => {
  const map = {
    PLACED: 'warning',
    EFFECTIVE: 'success',
    CANCELLED: 'danger'
  }
  return map[status] || 'info'
}

const getPlacementStatusLabel = (status) => {
  const map = {
    PLACED: t('merchant.formalPlacement.statusPending'),
    EFFECTIVE: t('merchant.formalPlacement.statusEffective'),
    CANCELLED: t('merchant.formalPlacement.statusCancelled')
  }
  return map[status] || status || t('common.unknown')
}

const getBrandTypeName = (type) => {
  const map = {
    ANCHOR: t('merchant.brand.typeAnchor'),
    SUB_ANCHOR: t('merchant.brand.typeSubAnchor'),
    STANDARD: t('merchant.brand.typeStandard')
  }
  return map[type] || type || '-'
}

const getBrandLevelName = (level) => {
  const map = {
    INTERNATIONAL: t('merchant.brand.levelInternational'),
    NATIONAL: t('merchant.brand.levelNational'),
    ORDINARY: t('merchant.brand.levelOrdinary')
  }
  return map[level] || level || '-'
}

const getNegotiationResultType = (result) => {
  if (!result) return 'info'
  // 使用后端枚举值判断，兼容中英文
  const upper = result.toUpperCase()
  if (upper === 'SIGN' || upper === 'CONTINUE') return 'success'
  if (upper === 'TERMINATE') return 'danger'
  if (upper === 'NEGOTIATE') return 'warning'
  return 'info'
}

const formatDate = (date) => {
  if (!date) return '-'
  const d = new Date(date)
  const year = d.getFullYear()
  const month = String(d.getMonth() + 1).padStart(2, '0')
  const day = String(d.getDate()).padStart(2, '0')
  return `${year}-${month}-${day}`
}

const handleClose = () => {
  emit('close')
}

// ==================== 铺位档案 ====================
const archiveDrawerRef = ref(null)

const openArchive = () => {
  if (archiveDrawerRef.value && props.assetDetail?.id) {
    archiveDrawerRef.value.open(props.assetDetail.id, props.assetDetail?.name)
  }
}

const emitAction = (action, data) => {
  emit('action', { action, data })
}

const handleLifecycleAction = (action) => {
  emit('action', action)
}

// 切换铺位时重置激活的节点，确保显示默认的基本信息卡片
watch(() => props.assetDetail?.id, () => {
  activeNodeKey.value = null
  collapsedCards.value = {
    basic: false,
    simPlacement: true,
    policy: true,
    contract: true,
    intention: true,
    negotiation: true,
    placement: true,
    lifecycle: false
  }
})
</script>

<style scoped lang="scss">
.merchant-panel {
  height: 100%;
  display: flex;
  flex-direction: column;
  background: var(--bg-card);

  .panel-header {
    padding: 16px;
    border-bottom: 1px solid var(--border-base);
    display: flex;
    justify-content: space-between;
    align-items: center;

    h3 {
      margin: 0;
      font-size: 16px;
      font-weight: 600;
      color: var(--text-primary);
    }

    .header-actions {
      display: flex;
      align-items: center;
      gap: 4px;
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
        color: var(--text-primary);

        .record-count {
          font-size: 12px;
          color: var(--text-secondary);
          font-weight: normal;
        }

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
          color: var(--text-secondary);
          flex-shrink: 0;

          &.is-collapsed {
            transform: rotate(180deg);
          }
        }
      }

      :deep(.el-card__header) {
        padding: 12px 16px;
        background: var(--bg-muted);
      }

      :deep(.el-card__body) {
        padding: 12px 16px;
      }

      :deep(.el-descriptions__label) {
        width: 80px;
        background: var(--bg-muted);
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

.record-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 8px 0;

  &--border {
    border-bottom: 1px solid var(--border-light);
  }

  &--detail {
    flex-direction: column;
    align-items: flex-start;
    gap: 4px;
  }

  .record-info {
    display: flex;
    align-items: center;
    gap: 8px;
    flex: 1;
    min-width: 0;

    .record-brand {
      font-size: 13px;
      font-weight: 600;
      color: var(--text-primary);
      overflow: hidden;
      text-overflow: ellipsis;
      white-space: nowrap;
    }
  }

  .record-row {
    display: flex;
    align-items: center;
    gap: 8px;

    &--secondary {
      font-size: 12px;
      color: var(--text-secondary);
    }
  }
}
</style>
