<template>
  <el-dialog
    :title="t('asset.splitMerge.createMerge')"
    v-model="dialogVisible"
    width="750px"
    :close-on-click-modal="false"
    destroy-on-close
    append-to-body
    @close="handleClose"
  >
    <!-- 源资产列表 -->
    <div class="source-list" v-if="sourceAssets.length">
      <el-table :data="sourceAssets" border size="small" style="margin-bottom: 16px">
        <el-table-column :label="t('asset.table.columnCode')" prop="code" width="140" />
        <el-table-column :label="t('asset.table.columnName')" prop="name" />
        <el-table-column :label="t('asset.table.columnArea')" prop="area" width="100">
          <template #default="{ row }">{{ row.area }} ㎡</template>
        </el-table-column>
        <el-table-column :label="t('asset.table.columnStatus')" prop="status" width="100" />
      </el-table>
      <div class="adjacent-hint">
        <el-tag v-if="isAdjacentFlag" type="success" size="small">{{ t('asset.splitMerge.adjacent') }}</el-tag>
        <el-tag v-else type="warning" size="small">{{ t('asset.splitMerge.notAdjacent') }}</el-tag>
      </div>
    </div>

    <el-form ref="formRef" :model="formData" :rules="rules" label-width="120px" @submit.prevent>
      <!-- 合并后信息 -->
      <el-form-item :label="t('asset.splitMerge.targetCode')" prop="targetCode">
        <el-input v-model="formData.targetCode" :placeholder="t('asset.splitMerge.targetCode')" />
      </el-form-item>
      <el-form-item :label="t('asset.splitMerge.targetName')" prop="targetName">
        <el-input v-model="formData.targetName" :placeholder="t('asset.splitMerge.targetName')" />
      </el-form-item>
      <el-form-item :label="t('asset.splitMerge.targetArea')">
        <el-input :model-value="totalArea + ' ㎡'" disabled />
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
      <el-button type="primary" :loading="submitting" @click="handleSubmit">
        {{ t('common.confirm') }}
      </el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { ref, computed } from 'vue'
import { useI18n } from 'vue-i18n'
import { ElMessage } from 'element-plus'
import { createMergeOrder } from '@/api/asset/mergeOrder'

const { t } = useI18n()
const emit = defineEmits(['success'])

const dialogVisible = ref(false)
const submitting = ref(false)
const sourceAssets = ref([])
const isAdjacentFlag = ref(false)
const formRef = ref(null)

const formData = ref({
  targetCode: '',
  targetName: '',
  effectiveDate: '',
  reason: ''
})

const rules = {
  targetCode: [{ required: true, message: t('common.required'), trigger: 'blur' }],
  targetName: [{ required: true, message: t('common.required'), trigger: 'blur' }],
  effectiveDate: [{ required: true, message: t('common.required'), trigger: 'change' }]
}

const totalArea = computed(() => {
  return sourceAssets.value.reduce((sum, a) => sum + (a.area || 0), 0)
})

function open(assetList, adjacent) {
  sourceAssets.value = assetList || []
  isAdjacentFlag.value = !!adjacent

  const first = assetList?.[0]
  const assetType = first?.assetType || 'SHOP'
  formData.value = {
    sourceAssetType: assetType,
    sourceAssetIds: assetList.map(a => a.id),
    buildingId: first?.buildingId,
    floorId: first?.floorId,
    isAdjacent: adjacent ? 1 : 0,
    targetCode: '',
    targetName: '',
    targetArea: totalArea.value,
    effectiveDate: '',
    reason: ''
  }
  dialogVisible.value = true
}

async function handleSubmit() {
  try {
    await formRef.value?.validate()
  } catch { return }

  submitting.value = true
  try {
    const payload = {
      ...formData.value,
      targetArea: totalArea.value
    }
    const res = await createMergeOrder(payload)
    if (res.code === 200) {
      ElMessage.success(t('common.addSuccess'))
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
  sourceAssets.value = []
  isAdjacentFlag.value = false
  formRef.value?.resetFields()
}

defineExpose({ open })
</script>

<style scoped>
.adjacent-hint { margin-bottom: 16px; }
</style>
