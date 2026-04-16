<template>
  <div class="merge-form-content">
    <!-- 源资产列表 -->
    <el-form-item :label="t('asset.adjustment.sourceAssets')">
      <div class="source-assets-wrapper">
        <el-table :data="sourceAssets" border size="small" style="width: 100%">
          <el-table-column prop="code" :label="t('asset.adjustment.newCode')" width="140" show-overflow-tooltip />
          <el-table-column prop="name" :label="t('asset.adjustment.newName')" min-width="140" show-overflow-tooltip />
          <el-table-column prop="area" :label="t('asset.adjustment.newArea')" width="120" align="right">
            <template #default="{ row }">
              {{ row.area != null ? row.area + ' ' + t('asset.adjustment.areaUnit') : '-' }}
            </template>
          </el-table-column>
          <el-table-column v-if="!isView" width="80" align="center">
            <template #default="{ $index }">
              <el-button
                link
                type="danger"
                size="small"
                :disabled="sourceAssets.length <= 2"
                @click="emit('remove-asset', $index)"
              >
                {{ t('asset.adjustment.removeItem') }}
              </el-button>
            </template>
          </el-table-column>
        </el-table>

        <div v-if="!isView" style="margin-top: 8px; display: flex; gap: 8px; align-items: center;">
          <el-select
            v-model="addAssetType"
            :teleported="false"
            :disabled="!!lockedAssetType"
            style="width: 140px"
          >
            <el-option
              v-for="opt in mergeableTypes"
              :key="opt.value"
              :value="opt.value"
              :label="opt.label"
            />
          </el-select>
          <el-select
            v-model="addAssetIds"
            :teleported="false"
            filterable
            remote
            multiple
            reserve-keyword
            collapse-tags
            collapse-tags-tooltip
            :placeholder="t('asset.table.searchPlaceholder')"
            :remote-method="searchAssets"
            :loading="assetSearchLoading"
            style="flex: 1"
            value-key="id"
          >
            <el-option
              v-for="item in assetOptions"
              :key="item.id"
              :label="item.code + ' - ' + item.name + ' (' + item.area + '㎡)'"
              :value="item.id"
              :disabled="isAlreadyAdded(item.id)"
            />
          </el-select>
          <el-button type="primary" size="small" :disabled="addAssetIds.length === 0" @click="handleConfirmAdd">
            {{ t('asset.adjustment.addItem') }}
          </el-button>
        </div>
      </div>
    </el-form-item>

    <!-- 是否相邻 -->
    <el-form-item :label="t('asset.adjustment.isAdjacent')">
      <el-tag
        :type="formData.isAdjacent ? 'success' : 'warning'"
        size="small"
      >
        {{ formData.isAdjacent ? t('asset.adjustment.adjacent') : t('asset.adjustment.notAdjacent') }}
      </el-tag>
    </el-form-item>

    <!-- 目标资产 -->
    <div class="section-title">{{ t('asset.adjustment.targetAsset') }}</div>

    <el-row :gutter="20">
      <el-col :span="12">
        <el-form-item :label="t('asset.adjustment.targetCode')" prop="targetCode">
          <el-input
            v-if="!isView"
            v-model="formData.targetCode"
            :placeholder="t('asset.adjustment.targetCode')"
          />
          <span v-else class="form-text">{{ formData.targetCode }}</span>
        </el-form-item>
      </el-col>
      <el-col :span="12">
        <el-form-item :label="t('asset.adjustment.targetName')" prop="targetName">
          <el-input
            v-if="!isView"
            v-model="formData.targetName"
            :placeholder="t('asset.adjustment.targetName')"
          />
          <span v-else class="form-text">{{ formData.targetName }}</span>
        </el-form-item>
      </el-col>
    </el-row>

    <el-form-item :label="t('asset.adjustment.targetArea')">
      <span class="form-text">{{ targetArea }} {{ t('asset.adjustment.areaUnit') }}</span>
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
  sourceAssets: {
    type: Array,
    default: () => []
  },
  isView: {
    type: Boolean,
    default: false
  }
})

const emit = defineEmits(['add-asset', 'remove-asset'])

// 可合并的资产类型
const mergeableTypes = computed(() => {
  const types = ['SHOP', 'SHARED_SPACE', 'WAREHOUSE']
  return types.map(key => ({
    value: key,
    label: t(ASSET_TYPES[key]?.label || key)
  }))
})

const addAssetType = ref('SHOP')
const addAssetIds = ref([])
const assetSearchLoading = ref(false)
const assetOptions = ref([])
let searchTimer = null       // 防抖定时器
let searchSeq = 0            // 请求序号，用于忽略过期的响应

// 一旦已添加资产，锁定类型选择器（不允许混合类型合并）
const lockedAssetType = computed(() => {
  if (props.sourceAssets && props.sourceAssets.length > 0) {
    return props.sourceAssets[0].assetType
  }
  return null
})

// 已有资产时自动同步类型选择器
watch(lockedAssetType, (type) => {
  if (type) {
    addAssetType.value = type
  }
}, { immediate: true })

function getApiConfig(assetType) {
  const configs = {
    SHOP: {
      pageUrl: '/asset/shop/page',
      codeField: 'shopCode',
      nameField: 'shopName',
      areaField: 'area'
    },
    SHARED_SPACE: {
      pageUrl: '/asset/shared-space/page',
      codeField: 'code',
      nameField: 'name',
      areaField: 'rentableArea'
    },
    WAREHOUSE: {
      pageUrl: '/asset/warehouse/page',
      codeField: 'code',
      nameField: 'name',
      areaField: 'rentableArea'
    }
  }
  return configs[assetType] || configs.SHOP
}

// 防抖 + 序号：防止输入过程中的竞态条件导致旧请求覆盖新结果
function searchAssets(query) {
  if (searchTimer) clearTimeout(searchTimer)
  if (!query || query.length < 1) {
    assetOptions.value = []
    return
  }
  // 防抖 300ms，避免每次按键都发请求
  searchTimer = setTimeout(() => doSearch(query), 300)
}

async function doSearch(query) {
  const thisSeq = ++searchSeq
  const config = getApiConfig(addAssetType.value)
  assetSearchLoading.value = true
  try {
    const res = await request({
      url: config.pageUrl,
      method: 'get',
      params: { keyword: query, page: 1, size: 50 }
    })
    // 忽略过期响应（序号不匹配说明有更新的搜索已发出）
    if (thisSeq !== searchSeq) return
    const list = res.data?.records || res.data?.list || res.data || []
    assetOptions.value = list.map(item => ({
      id: String(item.id),
      code: item[config.codeField] || '',
      name: item[config.nameField] || '',
      area: item[config.areaField] || 0,
      buildingId: item.buildingId || null,
      floorId: item.floorId || null
    }))
  } catch (e) {
    if (thisSeq !== searchSeq) return
    console.error('Asset search failed:', e)
    assetOptions.value = []
  } finally {
    if (thisSeq === searchSeq) {
      assetSearchLoading.value = false
    }
  }
}

async function handleConfirmAdd() {
  const type = addAssetType.value
  const conflictAssets = []

  // 逐个检查资产是否有冲突的待处理单据
  for (const assetId of addAssetIds.value) {
    try {
      const res = await request({
        url: '/asset/split-order/check-eligible',
        method: 'get',
        params: { assetType: type, assetId: assetId }
      })
      if (res.data && !res.data.eligible) {
        const selected = assetOptions.value.find(a => a.id === String(assetId))
        const label = selected ? selected.code + ' - ' + selected.name : assetId
        const conflicts = res.data.conflicts || []
        const details = conflicts.map(c => {
          const typeLabel = c.type === 'split' ? t('asset.adjustment.split') : t('asset.adjustment.merge')
          return typeLabel + ' ' + c.orderNo + ' (' + c.status + ')'
        }).join(', ')
        conflictAssets.push(label + ': ' + details)
      }
    } catch (e) {
      // 校验接口失败不阻塞
      console.warn('Eligibility check failed for asset:', assetId, e)
    }
  }

  if (conflictAssets.length > 0) {
    ElMessage.warning(
      t('asset.adjustment.assetHasPendingOrders', '以下资产已有未完成的拆分/合并单') + ':\n' + conflictAssets.join('\n')
    )
  }

  for (const assetId of addAssetIds.value) {
    const selected = assetOptions.value.find(a => a.id === String(assetId))
    if (selected) {
      emit('add-asset', { ...selected, assetType: type, buildingId: selected.buildingId, floorId: selected.floorId })
    }
  }
  // 重置
  addAssetIds.value = []
  assetOptions.value = []
}

function isAlreadyAdded(id) {
  return props.sourceAssets.some(a => a.id === String(id))
}

const targetArea = computed(() => {
  return props.sourceAssets.reduce((sum, a) => sum + (a.area || 0), 0)
})
</script>

<style scoped lang="scss">
.merge-form-content {
  .form-text {
    font-size: 14px;
    color: var(--text-primary);
    line-height: 32px;
  }

  .source-assets-wrapper {
    width: 100%;
  }

  .section-title {
    font-size: 14px;
    font-weight: 600;
    color: var(--text-primary);
    margin-bottom: 12px;
    padding-left: 2px;
  }
}
</style>
