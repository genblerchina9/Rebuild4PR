<template>
  <el-dialog
    :title="orderType === 'split' ? t('asset.splitMerge.splitOrder') : t('asset.splitMerge.mergeOrder')"
    v-model="dialogVisible"
    width="700px"
    destroy-on-close
    append-to-body
  >
    <div v-loading="loading">
      <!-- 基本信息 -->
      <el-descriptions :column="2" border size="small" v-if="detail">
        <el-descriptions-item :label="t('asset.splitMerge.orderNo')">{{ detail.orderNo }}</el-descriptions-item>
        <el-descriptions-item :label="t('asset.table.columnStatus')">
          <el-tag :type="statusTagType(detail.status)" size="small">{{ t('asset.splitMerge.status.' + detail.status) || detail.status }}</el-tag>
        </el-descriptions-item>
        <el-descriptions-item :label="t('asset.splitMerge.effectiveDate')">{{ detail.effectiveDate }}</el-descriptions-item>
        <el-descriptions-item :label="t('asset.splitMerge.reason')">{{ detail.reason || '-' }}</el-descriptions-item>
        <el-descriptions-item :label="t('common.createTime')">{{ detail.createTime }}</el-descriptions-item>
        <el-descriptions-item :label="t('asset.table.columnCreateTime')">{{ detail.createTime }}</el-descriptions-item>
      </el-descriptions>

      <!-- 拆分明细 -->
      <template v-if="orderType === 'split' && detail">
        <h4 style="margin: 16px 0 8px">{{ t('asset.splitMerge.sourceAsset') }}</h4>
        <el-descriptions :column="3" border size="small">
          <el-descriptions-item :label="t('asset.table.columnCode')">{{ detail.sourceAssetCode || '-' }}</el-descriptions-item>
          <el-descriptions-item :label="t('asset.table.columnName')">{{ detail.sourceAssetName || '-' }}</el-descriptions-item>
          <el-descriptions-item :label="t('asset.table.columnArea')">{{ detail.sourceAssetArea || '-' }} ㎡</el-descriptions-item>
        </el-descriptions>

        <h4 style="margin: 16px 0 8px">{{ t('asset.splitMerge.splitCount') }}</h4>
        <el-table :data="detail.items || []" border size="small">
          <el-table-column :label="t('asset.splitMerge.newCode')" prop="newCode" />
          <el-table-column :label="t('asset.splitMerge.newName')" prop="newName" />
          <el-table-column :label="t('asset.splitMerge.newArea')" prop="newArea">
            <template #default="{ row }">{{ row.newArea }} ㎡</template>
          </el-table-column>
        </el-table>
      </template>

      <!-- 合并明细 -->
      <template v-if="orderType === 'merge' && detail">
        <h4 style="margin: 16px 0 8px">{{ t('asset.splitMerge.sourceCount') }}</h4>
        <el-table :data="detail.items || []" border size="small">
          <el-table-column :label="t('asset.table.columnCode')" prop="sourceAssetCode" />
          <el-table-column :label="t('asset.table.columnName')" prop="sourceAssetName" />
          <el-table-column :label="t('asset.table.columnArea')" prop="sourceAssetArea">
            <template #default="{ row }">{{ row.sourceAssetArea }} ㎡</template>
          </el-table-column>
        </el-table>

        <h4 style="margin: 16px 0 8px">{{ t('asset.splitMerge.targetAsset') }}</h4>
        <el-descriptions :column="3" border size="small">
          <el-descriptions-item :label="t('asset.splitMerge.targetCode')">{{ detail.targetCode || '-' }}</el-descriptions-item>
          <el-descriptions-item :label="t('asset.splitMerge.targetName')">{{ detail.targetName || '-' }}</el-descriptions-item>
          <el-descriptions-item :label="t('asset.splitMerge.targetArea')">{{ detail.targetArea || '-' }} ㎡</el-descriptions-item>
        </el-descriptions>
        <div style="margin-top: 8px">
          <el-tag :type="detail.isAdjacent === 1 ? 'success' : 'warning'" size="small">
            {{ detail.isAdjacent === 1 ? t('asset.splitMerge.adjacent') : t('asset.splitMerge.notAdjacent') }}
          </el-tag>
        </div>
      </template>
    </div>

    <template #footer>
      <el-button @click="dialogVisible = false">{{ t('common.close') }}</el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { ref } from 'vue'
import { useI18n } from 'vue-i18n'
import { getSplitOrderDetail } from '@/api/asset/splitOrder'
import { getMergeOrderDetail } from '@/api/asset/mergeOrder'

const { t } = useI18n()
const props = defineProps({
  orderType: { type: String, default: 'split' }
})

const dialogVisible = ref(false)
const loading = ref(false)
const detail = ref(null)

const statusTagType = (status) => {
  const map = { DRAFT: 'info', PENDING: 'warning', APPROVED: 'success', EFFECTIVE: '', CANCELLED: 'danger' }
  return map[status] || 'info'
}

async function open(id, type) {
  dialogVisible.value = true
  loading.value = true
  detail.value = null
  try {
    const api = type === 'split' ? getSplitOrderDetail : getMergeOrderDetail
    const res = await api(id)
    if (res.code === 200) {
      detail.value = res.data
    }
  } catch (error) {
    console.error('Load detail failed', error)
  } finally {
    loading.value = false
  }
}

defineExpose({ open })
</script>
