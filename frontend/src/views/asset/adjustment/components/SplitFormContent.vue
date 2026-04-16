<template>
  <div class="split-form-content">
    <!-- 源资产选择 -->
    <el-row :gutter="20">
      <el-col :span="12">
        <el-form-item :label="t('asset.adjustment.sourceAssetType')" prop="sourceAssetType">
          <el-select
            v-if="!isView"
            v-model="formData.sourceAssetType"
            :teleported="false"
            style="width: 100%"
            @change="handleSourceTypeChange"
          >
            <el-option
              v-for="opt in splitableTypes"
              :key="opt.value"
              :value="opt.value"
              :label="opt.label"
            />
          </el-select>
          <span v-else class="form-text">{{ sourceTypeLabel }}</span>
        </el-form-item>
      </el-col>
      <el-col :span="12">
        <el-form-item :label="t('asset.adjustment.sourceInfo')" prop="sourceAssetId">
          <el-select
            v-if="!isView"
            v-model="formData.sourceAssetId"
            :teleported="false"
            filterable
            remote
            reserve-keyword
            :placeholder="t('asset.table.searchPlaceholder')"
            :remote-method="searchAssets"
            :loading="assetSearchLoading"
            style="width: 100%"
            value-key="id"
            @change="handleSourceAssetChange"
          >
            <el-option
              v-for="item in assetOptions"
              :key="item.id"
              :label="item.code + ' - ' + item.name + ' (' + item.area + '㎡)'"
              :value="item.id"
            />
          </el-select>
          <span v-else class="form-text">{{ selectedAssetLabel }}</span>
        </el-form-item>
      </el-col>
    </el-row>

    <el-row :gutter="20">
      <el-col :span="12">
        <el-form-item :label="t('asset.adjustment.buildingId')">
          <span class="form-text">{{ formData.buildingName || formData.buildingId || '-' }}</span>
        </el-form-item>
      </el-col>
      <el-col :span="12">
        <el-form-item :label="t('asset.adjustment.floorId')">
          <span class="form-text">{{ formData.floorName || formData.floorId || '-' }}</span>
        </el-form-item>
      </el-col>
    </el-row>

    <!-- 拆分方式 -->
    <el-form-item :label="t('asset.adjustment.splitMethod')">
      <el-radio-group v-if="!isView" v-model="formData.splitMethod">
        <el-radio value="FORM">{{ t('asset.adjustment.form') }}</el-radio>
        <el-radio value="CANVAS">{{ t('asset.adjustment.visual') }}</el-radio>
      </el-radio-group>
      <span v-else class="form-text">
        {{ formData.splitMethod === 'CANVAS' ? t('asset.adjustment.visual') : t('asset.adjustment.form') }}
      </span>
    </el-form-item>

    <!-- 源资产面积 -->
    <el-form-item v-if="sourceArea > 0" :label="t('asset.table.columnArea')">
      <span class="form-text">{{ sourceArea }} {{ t('asset.adjustment.areaUnit') }}</span>
    </el-form-item>

    <!-- 拆分明细 -->
    <el-form-item :label="t('asset.adjustment.splitItems')">
      <div class="split-items-wrapper">
        <div v-for="(item, index) in formData.items" :key="index" class="split-item-row">
          <el-input
            v-if="!isView"
            v-model="item.newCode"
            :placeholder="t('asset.adjustment.newCode')"
            style="width: 160px"
          />
          <span v-else class="form-text cell-text" style="width: 160px">{{ item.newCode }}</span>

          <el-input
            v-if="!isView"
            v-model="item.newName"
            :placeholder="t('asset.adjustment.newName')"
            style="width: 140px"
          />
          <span v-else class="form-text cell-text" style="width: 140px">{{ item.newName }}</span>

          <el-input-number
            v-if="!isView"
            v-model="item.newArea"
            :placeholder="t('asset.adjustment.newArea')"
            :min="0.01"
            :precision="2"
            :controls="false"
            style="width: 110px"
          />
          <span v-else class="form-text cell-text" style="width: 110px">{{ item.newArea }}</span>

          <span class="area-unit">{{ t('asset.adjustment.areaUnit') }}</span>

          <el-button
            v-if="!isView && formData.items.length > 2"
            link
            type="danger"
            size="small"
            @click="removeItem(index)"
          >
            {{ t('asset.adjustment.removeItem') }}
          </el-button>
        </div>

        <el-button
          v-if="!isView"
          size="small"
          @click="addItem"
          style="margin-top: 8px"
        >
          {{ t('asset.adjustment.addItem') }}
        </el-button>

        <div class="area-summary" :class="{ error: areaExceeded, warning: areaMismatch && !areaExceeded }">
          {{ t('asset.adjustment.areaSummary') }}: {{ totalArea }} / {{ sourceArea || 0 }} {{ t('asset.adjustment.areaUnit') }}
          <span v-if="areaExceeded" class="area-warning">
            ({{ t('asset.adjustment.areaExceeded') }})
          </span>
          <span v-else-if="areaMismatch" class="area-warning-text">
            ({{ t('asset.splitMerge.areaMismatch') || '拆分面积之和与源资产面积不一致' }})
          </span>
        </div>
      </div>
    </el-form-item>
  </div>
</template>

<script setup>
import { ref, computed, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import { ElMessage } from 'element-plus'
import request from '@/utils/request'
import { ASSET_TYPES } from '@/config/assetTypes'

const { t } = useI18n()

const props = defineProps({
  formData: {
    type: Object,
    required: true
  },
  isView: {
    type: Boolean,
    default: false
  },
  sourceArea: {
    type: Number,
    default: 0
  }
})

const emit = defineEmits(['source-selected'])

// 可拆分的资产类型
const splitableTypes = computed(() => {
  const types = ['SHOP', 'SHARED_SPACE', 'WAREHOUSE']
  return types.map(key => ({
    value: key,
    label: t(ASSET_TYPES[key]?.label || key)
  }))
})

const sourceTypeLabel = computed(() => {
  const key = props.formData.sourceAssetType
  return t(ASSET_TYPES[key]?.label || key)
})

// 资产搜索
const assetSearchLoading = ref(false)
const assetOptions = ref([])

// 资产类型对应的列表 API 路径和字段映射
function getApiConfig(assetType) {
  const configs = {
    SHOP: {
      pageUrl: '/asset/shop/page',
      codeField: 'shopCode',
      nameField: 'shopName',
      areaField: 'area',
      buildingField: 'buildingId',
      floorField: 'floorId'
    },
    SHARED_SPACE: {
      pageUrl: '/asset/shared-space/page',
      codeField: 'code',
      nameField: 'name',
      areaField: 'rentableArea',
      buildingField: 'buildingId',
      floorField: 'floorId'
    },
    WAREHOUSE: {
      pageUrl: '/asset/warehouse/page',
      codeField: 'code',
      nameField: 'name',
      areaField: 'rentableArea',
      buildingField: 'buildingId',
      floorField: 'floorId'
    }
  }
  return configs[assetType] || configs.SHOP
}

async function searchAssets(query) {
  if (!query || query.length < 1) {
    assetOptions.value = []
    return
  }
  const assetType = props.formData.sourceAssetType
  const config = getApiConfig(assetType)
  assetSearchLoading.value = true
  try {
    const res = await request({
      url: config.pageUrl,
      method: 'get',
      params: { keyword: query, page: 1, size: 50 }
    })
    const list = res.data?.records || res.data?.list || res.data || []
    assetOptions.value = list.map(item => ({
      id: String(item.id),
      code: item[config.codeField] || '',
      name: item[config.nameField] || '',
      area: item[config.areaField] || 0,
      buildingId: item[config.buildingField] || null,
      floorId: item[config.floorField] || null,
      buildingName: item.buildingName || '',
      floorName: item.floorName || ''
    }))
  } catch (e) {
    console.error('Asset search failed:', e)
    assetOptions.value = []
  } finally {
    assetSearchLoading.value = false
  }
}

function handleSourceTypeChange() {
  // 切换资产类型时清空已选资产
  props.formData.sourceAssetId = null
  props.formData.sourceArea = 0
  props.formData.buildingId = null
  props.formData.buildingName = ''
  props.formData.floorId = null
  props.formData.floorName = ''
  selectedSourceAsset.value = null
  props.formData.items = [
    { newCode: '', newName: '', newArea: 0 },
    { newCode: '', newName: '', newArea: 0 }
  ]
  assetOptions.value = []
}

async function handleSourceAssetChange(assetId) {
  const selected = assetOptions.value.find(a => a.id === String(assetId))
  if (selected) {
    props.formData.sourceArea = selected.area
    props.formData.sourceAssetCode = selected.code
    props.formData.sourceAssetName = selected.name
    props.formData.buildingId = selected.buildingId
    props.formData.buildingName = selected.buildingName
    props.formData.floorId = selected.floorId
    props.formData.floorName = selected.floorName
    // 自动填充拆分明细：默认2行，编码/名称基于源资产
    autoFillSplitItems(selected)
    emit('source-selected', selected)

    // 检查资产是否有冲突的待处理单据
    try {
      const res = await request({
        url: '/asset/split-order/check-eligible',
        method: 'get',
        params: { assetType: props.formData.sourceAssetType, assetId: assetId }
      })
      if (res.data && !res.data.eligible) {
        const conflicts = res.data.conflicts || []
        const details = conflicts.map(c => {
          const typeLabel = c.type === 'split' ? t('asset.adjustment.split') : t('asset.adjustment.merge')
          return typeLabel + ' ' + c.orderNo + ' (' + c.status + ')'
        }).join(', ')
        ElMessage.warning(
          t('asset.adjustment.assetHasPendingOrders', '该资产已有未完成的拆分/合并单') + ': ' + details
        )
      }
    } catch (e) {
      // 校验接口失败不阻塞操作
      console.warn('Eligibility check failed:', e)
    }
  }
}

// 缓存选中的源资产信息，用于新增行时自动生成编码/名称
const selectedSourceAsset = ref(null)

function autoFillSplitItems(source) {
  selectedSourceAsset.value = source
  const code = source.code || ''
  const name = source.name || ''
  props.formData.items = [
    { newCode: code ? code + '-1' : '', newName: name ? name + '-1' : '', newArea: 0 },
    { newCode: code ? code + '-2' : '', newName: name ? name + '-2' : '', newArea: 0 }
  ]
}

// 查看模式下显示选中资产标签
const selectedAssetLabel = computed(() => {
  // 优先使用快照中保存的编码/名称
  const code = props.formData.sourceAssetCode
  const name = props.formData.sourceAssetName
  if (code || name) return (code || '') + ' - ' + (name || '')
  // 兜底：从搜索结果中匹配
  if (props.formData.sourceAssetId) {
    const id = String(props.formData.sourceAssetId)
    const found = assetOptions.value.find(a => a.id === id)
    if (found) return found.code + ' - ' + found.name
    return String(props.formData.sourceAssetId)
  }
  return '-'
})

const totalArea = computed(() => {
  if (!props.formData.items) return 0
  return props.formData.items.reduce((sum, item) => sum + (item.newArea || 0), 0)
})

const areaExceeded = computed(() => {
  if (!props.sourceArea || props.sourceArea <= 0) return false
  return totalArea.value > props.sourceArea
})

const areaMismatch = computed(() => {
  if (!props.sourceArea || props.sourceArea <= 0) return false
  if (totalArea.value <= 0) return false // 还没填面积，不提示
  return Math.abs(totalArea.value - props.sourceArea) > 0.01
})

function addItem() {
  if (!props.formData.items) {
    props.formData.items = []
  }
  const idx = props.formData.items.length + 1
  const source = selectedSourceAsset.value
  const code = source?.code ? source.code + '-' + idx : ''
  const name = source?.name ? source.name + '-' + idx : ''
  props.formData.items.push({ newCode: code, newName: name, newArea: 0 })
}

function removeItem(index) {
  props.formData.items.splice(index, 1)
}

// 当 sourceArea 从父组件传入时同步到 formData
watch(() => props.sourceArea, (val) => {
  if (val) props.formData.sourceArea = val
})
</script>

<style scoped lang="scss">
.split-form-content {
  .form-text {
    font-size: 14px;
    color: var(--text-primary);
    line-height: 32px;
  }

  .cell-text {
    display: inline-block;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  .split-items-wrapper {
    width: 100%;
  }

  .split-item-row {
    display: flex;
    align-items: center;
    gap: 8px;
    margin-bottom: 8px;
  }

  .area-unit {
    color: var(--text-secondary);
    font-size: 13px;
    white-space: nowrap;
  }

  .area-summary {
    margin-top: 8px;
    font-size: 13px;
    color: var(--text-secondary);
  }

  .area-summary.error {
    color: var(--el-color-danger);
    font-weight: 500;
  }

  .area-summary.warning {
    color: var(--el-color-warning);
    font-weight: 500;
  }

  .area-warning {
    color: var(--el-color-danger);
  }

  .area-warning-text {
    color: var(--el-color-warning);
  }
}
</style>
