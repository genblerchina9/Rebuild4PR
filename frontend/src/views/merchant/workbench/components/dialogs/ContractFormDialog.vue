<template>
  <el-dialog
    v-model="visible"
    :title="t('merchant.dialogs.contractFormTitle')"
    width="700px"
    append-to-body
    @close="handleClose"
  >
    <div v-loading="creating">
      <!-- 创建前：确认信息 -->
      <template v-if="!contractData">
        <el-alert type="info" :closable="false" show-icon style="margin-bottom: 16px">
          <template #title>
            <span>{{ t('merchant.dialogs.contractFormAlert') }}</span>
          </template>
        </el-alert>

        <el-descriptions :column="2" size="small" border v-if="assetDetail">
          <el-descriptions-item :label="t('merchant.dialogs.shopLabel')">{{ assetDetail.name || '-' }}</el-descriptions-item>
          <el-descriptions-item :label="t('common.area')">{{ assetDetail.area ? `${assetDetail.area}${t('common.squareMeter')}` : '-' }}</el-descriptions-item>
          <el-descriptions-item :label="t('merchant.dialogs.merchantLabel')">{{ assetDetail.merchantName || '-' }}</el-descriptions-item>
          <el-descriptions-item :label="t('merchant.dialogs.brandLabel')">{{ assetDetail.brandName || '-' }}</el-descriptions-item>
          <el-descriptions-item :label="t('merchant.dialogs.proposedRent')">{{ assetDetail.proposedRent ? `${assetDetail.proposedRent} ${t('merchant.policy.unitYuanPerSqmMonth')}` : '-' }}</el-descriptions-item>
          <el-descriptions-item :label="t('common.status')">
            <el-tag type="warning" size="small">{{ t('merchant.dialogs.progressIntention') }}</el-tag>
          </el-descriptions-item>
        </el-descriptions>
      </template>

      <!-- 创建后：显示合同草稿 -->
      <template v-else>
        <el-result icon="success" :title="t('merchant.dialogs.contractDraftCreated')" :sub-title="`${t('merchant.dialogs.contractNo')}${contractData.contractNo}`">
          <template #extra>
            <el-descriptions :column="2" size="small" border style="margin-top: 16px">
              <el-descriptions-item :label="t('merchant.dialogs.contractNo')">{{ contractData.contractNo }}</el-descriptions-item>
              <el-descriptions-item :label="t('common.status')"><el-tag type="info" size="small">{{ t('common.draft') }}</el-tag></el-descriptions-item>
              <el-descriptions-item :label="t('merchant.dialogs.merchantLabel')">{{ contractData.merchantName || '-' }}</el-descriptions-item>
              <el-descriptions-item :label="t('merchant.dialogs.shopLabel')">{{ contractData.assetName || '-' }}</el-descriptions-item>
              <el-descriptions-item :label="t('merchant.dialogs.standardRent')">{{ contractData.standardRent ? `${contractData.standardRent} ${t('merchant.policy.unitYuanPerSqmMonth')}` : '-' }}</el-descriptions-item>
              <el-descriptions-item :label="t('merchant.dialogs.contractTerm')">
                <span v-if="contractData.contractStart && contractData.contractEnd">
                  {{ contractData.contractStart }} 至 {{ contractData.contractEnd }}
                </span>
                <span v-else>-</span>
              </el-descriptions-item>
            </el-descriptions>
          </template>
        </el-result>
      </template>
    </div>

    <template #footer>
      <template v-if="!contractData">
        <el-button @click="handleClose">{{ t('common.cancel') }}</el-button>
        <el-button type="primary" :loading="creating" @click="handleCreate">
          {{ t('merchant.dialogs.confirmCreateContract') }}
        </el-button>
      </template>
      <template v-else>
        <el-button @click="handleClose">{{ t('common.close') }}</el-button>
        <el-button type="primary" @click="handleGoToContract">
          {{ t('merchant.dialogs.viewContractDetail') }}
        </el-button>
      </template>
    </template>
  </el-dialog>
</template>

<script setup>
import { ref, computed, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import { useRouter } from 'vue-router'
import { createContractFromIntention } from '@/api/merchant/contract'
import { ElMessage } from 'element-plus'

const { t } = useI18n()

const router = useRouter()

const props = defineProps({
  modelValue: Boolean,
  assetDetail: { type: Object, default: null }
})

const emit = defineEmits(['update:modelValue', 'success'])

const visible = computed({
  get: () => props.modelValue,
  set: (val) => emit('update:modelValue', val)
})

const creating = ref(false)
const contractData = ref(null)

const handleCreate = async () => {
  if (!props.assetDetail?.intentionId) {
    ElMessage.error(t('merchant.dialogs.noValidIntention'))
    return
  }

  creating.value = true
  try {
    const res = await createContractFromIntention(props.assetDetail.intentionId)
    contractData.value = res.data
    ElMessage.success(t('merchant.dialogs.contractDraftSuccess'))
    emit('success')
  } catch (e) {
    ElMessage.error(e.message || t('merchant.dialogs.contractCreateFailed'))
  } finally {
    creating.value = false
  }
}

const handleGoToContract = () => {
  if (contractData.value?.id) {
    router.push({ path: '/contract/rent', query: { id: contractData.value.id } })
    handleClose()
  }
}

const handleClose = () => {
  visible.value = false
}

watch(visible, (val) => {
  if (val) {
    contractData.value = null
  }
})
</script>
