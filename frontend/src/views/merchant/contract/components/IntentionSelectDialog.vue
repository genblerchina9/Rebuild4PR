<template>
  <el-dialog
    v-model="visible"
    :title="t('merchant.contract.selectIntention')"
    width="900px"
    destroy-on-close
    @close="handleClose"
  >
    <div class="intention-select-hint">
      {{ t('merchant.contract.selectIntentionHint') }}
    </div>

    <!-- 搜索栏 -->
    <el-input
      v-model="keyword"
      :placeholder="t('merchant.contract.searchIntentionPlaceholder')"
      clearable
      style="margin-bottom: 12px;"
      @input="handleSearch"
    >
      <template #prefix>
        <Icon name="Search" :size="16" />
      </template>
    </el-input>

    <!-- 意向列表 -->
    <el-table
      v-loading="loading"
      :data="filteredList"
      border
      stripe
      highlight-current-row
      max-height="400"
      @current-change="handleCurrentChange"
    >
      <el-table-column :label="t('merchant.contract.intentionNo')" prop="intentionNo" min-width="140" show-overflow-tooltip />
      <el-table-column :label="t('merchant.contract.intentionMerchant')" prop="merchantName" min-width="120" show-overflow-tooltip />
      <el-table-column :label="t('merchant.contract.intentionBrand')" prop="brandName" min-width="100" show-overflow-tooltip />
      <el-table-column :label="t('merchant.contract.intentionShop')" prop="assetName" min-width="100" show-overflow-tooltip />
      <el-table-column :label="t('merchant.contract.intentionRent')" prop="proposedRent" width="110" align="right">
        <template #default="{ row }">
          {{ row.proposedRent ? `${row.proposedRent} ${t('merchant.contract.unitYuan')}` : '-' }}
        </template>
      </el-table-column>
      <el-table-column :label="t('merchant.contract.intentionArea')" prop="proposedArea" width="110" align="right">
        <template #default="{ row }">
          {{ row.proposedArea ? `${row.proposedArea} ${t('merchant.contract.unitSqm')}` : '-' }}
        </template>
      </el-table-column>
      <el-table-column :label="t('merchant.contract.intentionPeriod')" min-width="180" align="center">
        <template #default="{ row }">
          <span v-if="row.proposedStartDate && row.proposedEndDate">
            {{ row.proposedStartDate }} {{ t('merchant.contract.periodTo') }} {{ row.proposedEndDate }}
          </span>
          <span v-else>-</span>
        </template>
      </el-table-column>
    </el-table>

    <el-empty v-if="!loading && filteredList.length === 0" :description="t('merchant.contract.noActiveIntention')" :image-size="80" />

    <template #footer>
      <el-button @click="visible = false">{{ t('common.cancel') }}</el-button>
      <el-button type="primary" :disabled="!selectedIntention" :loading="creating" @click="handleConfirm">
        {{ t('common.confirm') }}
      </el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { ref, computed } from 'vue'
import { useI18n } from 'vue-i18n'
import { ElMessage, ElMessageBox } from 'element-plus'
import Icon from '@/components/Icon/index.vue'
import { getIntentionPage } from '@/api/merchant/intention'
import { createContractFromIntention } from '@/api/merchant/contract'

const { t } = useI18n()

const emit = defineEmits(['success'])

const visible = ref(false)
const loading = ref(false)
const creating = ref(false)
const keyword = ref('')
const intentionList = ref([])
const selectedIntention = ref(null)

const filteredList = computed(() => {
  if (!keyword.value) return intentionList.value
  const kw = keyword.value.toLowerCase()
  return intentionList.value.filter(item =>
    (item.intentionNo || '').toLowerCase().includes(kw) ||
    (item.merchantName || '').toLowerCase().includes(kw) ||
    (item.brandName || '').toLowerCase().includes(kw) ||
    (item.assetName || '').toLowerCase().includes(kw)
  )
})

const open = async () => {
  visible.value = true
  keyword.value = ''
  selectedIntention.value = null
  await loadIntentions()
}

const loadIntentions = async () => {
  loading.value = true
  try {
    const res = await getIntentionPage({ intentionStatus: 'ACTIVE', size: 200 })
    intentionList.value = res.data?.records || []
  } catch (e) {
    console.error('加载意向列表失败:', e)
    intentionList.value = []
  } finally {
    loading.value = false
  }
}

const handleSearch = () => {
  // 前端过滤，无需额外操作
}

const handleCurrentChange = (row) => {
  selectedIntention.value = row
}

const handleConfirm = async () => {
  if (!selectedIntention.value) return

  try {
    await ElMessageBox.confirm(
      t('merchant.contract.confirmCreateFromIntention'),
      t('merchant.contract.confirmAction'),
      { type: 'warning' }
    )

    creating.value = true
    const res = await createContractFromIntention(selectedIntention.value.id)
    ElMessage.success(t('merchant.contract.createFromIntentionSuccess'))
    visible.value = false
    emit('success', { id: res.data?.id || res.data })
  } catch (e) {
    if (e !== 'cancel') {
      ElMessage.error(t('common.operationFailed'))
    }
  } finally {
    creating.value = false
  }
}

const handleClose = () => {
  selectedIntention.value = null
  keyword.value = ''
}

defineExpose({ open })
</script>

<style scoped lang="scss">
.intention-select-hint {
  padding: 10px 14px;
  margin-bottom: 12px;
  background: var(--bg-success-light);
  border: 1px solid #e1f3d8;
  border-radius: 6px;
  color: #67c23a;
  font-size: 13px;
  line-height: 1.6;
}
</style>
