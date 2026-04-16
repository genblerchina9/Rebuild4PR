<template>
  <el-dialog
    :title="t('asset.splitMerge.createSplit')"
    v-model="dialogVisible"
    width="750px"
    :close-on-click-modal="false"
    destroy-on-close
    append-to-body
    @close="handleClose"
  >
    <!-- 源资产信息 -->
    <div class="source-info" v-if="sourceAsset">
      <el-descriptions :column="3" border size="small">
        <el-descriptions-item :label="t('asset.table.columnCode')">{{ sourceAsset.code }}</el-descriptions-item>
        <el-descriptions-item :label="t('asset.table.columnName')">{{ sourceAsset.name }}</el-descriptions-item>
        <el-descriptions-item :label="t('asset.table.columnArea')">{{ sourceAsset.area }} ㎡</el-descriptions-item>
      </el-descriptions>
    </div>

    <el-form ref="formRef" :model="formData" :rules="rules" label-width="100px" @submit.prevent>
      <!-- 手动创建时选择源资产类型和ID -->
      <template v-if="!sourceAsset">
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item :label="t('asset.table.columnType')" prop="sourceAssetType">
              <el-select v-model="formData.sourceAssetType" :teleported="false" style="width: 100%">
                <el-option value="SHOP" label="铺位" />
                <el-option value="SHARED_SPACE" label="共享空间" />
                <el-option value="WAREHOUSE" label="仓库" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item :label="t('asset.table.columnCode') + '/ID'" prop="sourceAssetId">
              <el-input v-model="formData.sourceAssetId" placeholder="请输入源资产ID" />
            </el-form-item>
          </el-col>
        </el-row>
      </template>
      <!-- 拆分方式 -->
      <el-form-item :label="t('asset.splitMerge.splitMethod')">
        <el-radio-group v-model="formData.splitMethod">
          <el-radio value="FORM">{{ t('asset.splitMerge.form') }}</el-radio>
          <el-radio value="CANVAS">{{ t('asset.splitMerge.visual') }}</el-radio>
        </el-radio-group>
      </el-form-item>

      <!-- 子资产列表 -->
      <el-form-item :label="t('asset.splitMerge.splitCount')" prop="items">
        <div class="split-items-wrapper">
          <div v-for="(item, index) in formData.items" :key="index" class="split-item-row">
            <el-input
              v-model="item.newCode"
              :placeholder="t('asset.splitMerge.newCode')"
              style="width: 160px"
            />
            <el-input
              v-model="item.newName"
              :placeholder="t('asset.splitMerge.newName')"
              style="width: 140px"
            />
            <el-input-number
              v-model="item.newArea"
              :placeholder="t('asset.splitMerge.newArea')"
              :min="0.01"
              :precision="2"
              :controls="false"
              style="width: 110px"
              @change="recalcArea"
            />
            <span class="area-unit">㎡</span>
            <el-button
              v-if="formData.items.length > 2"
              icon="Delete"
              circle
              size="small"
              type="danger"
              @click="removeItem(index)"
            />
          </div>
          <el-button icon="Plus" size="small" @click="addItem" style="margin-top: 8px">
            {{ t('common.add') }}
          </el-button>
          <div class="area-summary" :class="{ error: areaExceeded }">
            {{ t('asset.splitMerge.newArea') }}: {{ totalArea }} / {{ sourceAsset?.area || 0 }} ㎡
            <span v-if="areaExceeded" style="color: #f56c6c">({{ t('asset.splitMerge.areaExceeded') || '超出' }})</span>
          </div>
        </div>
      </el-form-item>

      <!-- 生效日期 -->
      <el-form-item :label="t('asset.splitMerge.effectiveDate')" prop="effectiveDate">
        <el-date-picker
          v-model="formData.effectiveDate"
          type="date"
          :placeholder="t('asset.splitMerge.effectiveDate')"
          value-format="YYYY-MM-DD"
          :teleported="false"
        />
      </el-form-item>

      <!-- 原因 -->
      <el-form-item :label="t('asset.splitMerge.reason')">
        <el-input
          v-model="formData.reason"
          type="textarea"
          :rows="2"
          :placeholder="t('asset.splitMerge.reason')"
        />
      </el-form-item>
    </el-form>

    <template #footer>
      <el-button @click="dialogVisible = false">{{ t('common.cancel') }}</el-button>
      <el-button type="primary" :loading="submitting" :disabled="areaExceeded" @click="handleSubmit">
        {{ t('common.confirm') }}
      </el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { ref, computed } from 'vue'
import { useI18n } from 'vue-i18n'
import { ElMessage } from 'element-plus'
import { createSplitOrder, submitSplitOrder, approveSplitOrder } from '@/api/asset/splitOrder'

const { t } = useI18n()
const emit = defineEmits(['success'])

const dialogVisible = ref(false)
const submitting = ref(false)
const sourceAsset = ref(null)
const formRef = ref(null)

const formData = ref({
  splitMethod: 'FORM',
  effectiveDate: '',
  reason: '',
  items: [
    { newCode: '', newName: '', newArea: 0 },
    { newCode: '', newName: '', newArea: 0 }
  ]
})

const rules = {
  effectiveDate: [{ required: true, message: t('common.required'), trigger: 'change' }],
  sourceAssetType: [{ required: true, message: t('common.required'), trigger: 'change' }],
  sourceAssetId: [{ required: true, message: t('common.required'), trigger: 'blur' }],
  items: [{ required: true, type: 'array', min: 2, message: t('asset.splitMerge.splitCount'), trigger: 'change' }]
}

const totalArea = computed(() => {
  return formData.value.items.reduce((sum, item) => sum + (item.newArea || 0), 0)
})

const areaExceeded = computed(() => {
  if (!sourceAsset.value) return false
  return totalArea.value > sourceAsset.value.area
})

function open(assetData) {
  console.log('[SplitFormDialog] open called, assetData:', assetData)
  sourceAsset.value = assetData

  if (!assetData) {
    // 从列表页新建，无预选资产
    formData.value = {
      sourceAssetType: 'SHOP',
      sourceAssetId: null,
      buildingId: null,
      floorId: null,
      splitMethod: 'FORM',
      effectiveDate: '',
      reason: '',
      items: [
        { newCode: '', newName: '', newArea: 0 },
        { newCode: '', newName: '', newArea: 0 }
      ]
    }
  } else {
    const code = assetData.code || ''
    const name = assetData.name || ''
    const canvasItems = assetData._splitItems
    const splitMethod = assetData._splitMethod || 'FORM'

    formData.value = {
      sourceAssetType: assetData.assetType,
      sourceAssetId: assetData.id,
      buildingId: assetData.buildingId,
      floorId: assetData.floorId,
      splitMethod: splitMethod,
      effectiveDate: '',
      reason: '',
      items: canvasItems
        ? canvasItems.map((item, idx) => ({
            newCode: item.newCode,
            newName: item.newName,
            newArea: item.newArea,
            newPosition: item.newPosition ? JSON.stringify(item.newPosition) : null,
            sortOrder: idx + 1
          }))
        : [
            { newCode: code + '-1', newName: name + '-1', newArea: Math.round(assetData.area / 2 * 100) / 100 },
            { newCode: code + '-2', newName: name + '-2', newArea: Math.round(assetData.area / 2 * 100) / 100 }
          ]
    }
  }
  dialogVisible.value = true
}

function addItem() {
  const code = sourceAsset.value?.code || ''
  const name = sourceAsset.value?.name || ''
  const idx = formData.value.items.length + 1
  formData.value.items.push({ newCode: `${code}-${idx}`, newName: `${name}-${idx}`, newArea: 0 })
}

function removeItem(index) {
  formData.value.items.splice(index, 1)
}

function recalcArea() {
  // no-op, computed handles display
}

async function handleSubmit() {
  if (areaExceeded.value) {
    ElMessage.warning(t('asset.splitMerge.areaExceeded') || '面积超出')
    return
  }
  try {
    await formRef.value?.validate()
  } catch { return }

  submitting.value = true
  try {
    const payload = {
      ...formData.value,
      items: formData.value.items.map((item, idx) => ({
        newCode: item.newCode,
        newName: item.newName,
        newArea: item.newArea,
        newPosition: item.newPosition || null,
        sortOrder: item.sortOrder || (idx + 1)
      }))
    }
    const res = await createSplitOrder(payload)
    if (res.code === 200) {
      const orderId = res.data?.id || res.data
      if (orderId) {
        try {
          // 自动提交 → 自动审批 → 立即生效
          await submitSplitOrder(orderId)
          await approveSplitOrder(orderId, '画布拆分自动审批')
        } catch (e) {
          console.warn('自动审批失败，可能权限不足:', e)
        }
      }
      ElMessage.success(t('asset.splitMerge.splitExecuted') || '拆分已执行')
      dialogVisible.value = false
      emit('success')
    } else {
      throw new Error(res.message || 'Failed')
    }
  } catch (error) {
    ElMessage.error(error.message || t('common.deleteFailed'))
  } finally {
    submitting.value = false
  }
}

function handleClose() {
  sourceAsset.value = null
  formRef.value?.resetFields()
}

defineExpose({ open })
</script>

<style scoped>
.source-info { margin-bottom: 16px; }
.split-items-wrapper { width: 100%; }
.split-item-row {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 8px;
}
.area-unit { color: #909399; font-size: 13px; white-space: nowrap; }
.area-summary {
  margin-top: 8px;
  font-size: 13px;
  color: #606266;
}
.area-summary.error { color: #f56c6c; font-weight: 500; }
</style>
