<template>
  <el-dialog
    v-model="visible"
    title="正式签约 — 从意向创建合同"
    width="700px"
    @close="handleClose"
  >
    <div v-loading="creating">
      <!-- 创建前：确认信息 -->
      <template v-if="!contractData">
        <el-alert type="info" :closable="false" show-icon style="margin-bottom: 16px">
          <template #title>
            <span>将从当前意向自动结转创建合同草稿，意向中的条款信息将自动填充到合同中。</span>
          </template>
        </el-alert>

        <el-descriptions :column="2" size="small" border v-if="assetDetail">
          <el-descriptions-item label="铺位">{{ assetDetail.name || '-' }}</el-descriptions-item>
          <el-descriptions-item label="面积">{{ assetDetail.area ? `${assetDetail.area}㎡` : '-' }}</el-descriptions-item>
          <el-descriptions-item label="商户">{{ assetDetail.merchantName || '-' }}</el-descriptions-item>
          <el-descriptions-item label="品牌">{{ assetDetail.brandName || '-' }}</el-descriptions-item>
          <el-descriptions-item label="拟议租金">{{ assetDetail.proposedRent ? `${assetDetail.proposedRent} 元/㎡/月` : '-' }}</el-descriptions-item>
          <el-descriptions-item label="意向状态">
            <el-tag type="warning" size="small">意向中</el-tag>
          </el-descriptions-item>
        </el-descriptions>
      </template>

      <!-- 创建后：显示合同草稿 -->
      <template v-else>
        <el-result icon="success" title="合同草稿已创建" :sub-title="`合同编号：${contractData.contractNo}`">
          <template #extra>
            <el-descriptions :column="2" size="small" border style="margin-top: 16px">
              <el-descriptions-item label="合同编号">{{ contractData.contractNo }}</el-descriptions-item>
              <el-descriptions-item label="状态"><el-tag type="info" size="small">草稿</el-tag></el-descriptions-item>
              <el-descriptions-item label="商户">{{ contractData.merchantName || '-' }}</el-descriptions-item>
              <el-descriptions-item label="铺位">{{ contractData.assetName || '-' }}</el-descriptions-item>
              <el-descriptions-item label="标准租金">{{ contractData.standardRent ? `${contractData.standardRent} 元/㎡/月` : '-' }}</el-descriptions-item>
              <el-descriptions-item label="合同期限">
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
        <el-button @click="handleClose">取消</el-button>
        <el-button type="primary" :loading="creating" @click="handleCreate">
          确认创建合同
        </el-button>
      </template>
      <template v-else>
        <el-button @click="handleClose">关闭</el-button>
        <el-button type="primary" @click="handleGoToContract">
          查看合同详情
        </el-button>
      </template>
    </template>
  </el-dialog>
</template>

<script setup>
import { ref, computed, watch } from 'vue'
import { useRouter } from 'vue-router'
import { createContractFromIntention } from '@/api/merchant/contract'
import { ElMessage } from 'element-plus'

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
    ElMessage.error('未找到有效意向')
    return
  }

  creating.value = true
  try {
    const res = await createContractFromIntention(props.assetDetail.intentionId)
    contractData.value = res.data
    ElMessage.success('合同草稿创建成功')
    emit('success')
  } catch (e) {
    ElMessage.error(e.message || '创建合同失败')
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
