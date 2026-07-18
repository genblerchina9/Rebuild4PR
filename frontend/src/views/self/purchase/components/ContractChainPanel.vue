<template>
  <el-dialog v-model="visible" title="合同历史" width="600px" :teleported="false" @close="handleClose">
    <div v-loading="loading">
      <el-timeline v-if="chainData.length">
        <el-timeline-item
          v-for="node in chainData"
          :key="node.id"
          :timestamp="node.createTime"
          placement="top"
          :type="node.current ? 'primary' : 'info'"
          :hollow="!node.current"
        >
          <div class="chain-node">
            <div class="chain-header">
              <span class="chain-no">{{ node.contractNo }}</span>
              <el-tag v-if="node.contractType === 'RENEWAL'" type="warning" size="small">续签</el-tag>
              <el-tag v-else-if="node.contractType === 'AMENDMENT'" type="info" size="small">变更</el-tag>
              <el-tag v-else size="small">新签</el-tag>
              <el-tag :type="statusTagType(node.contractStatus)" size="small" effect="plain">
                {{ statusLabel(node.contractStatus) }}
              </el-tag>
              <el-tag v-if="node.current" type="success" size="small" effect="dark">当前</el-tag>
            </div>
            <div class="chain-info" v-if="node.contractStart">
              {{ node.contractStart }} ~ {{ node.contractEnd || '未定' }}
              <span v-if="node.version"> | 版本 v{{ node.version }}</span>
            </div>
          </div>
        </el-timeline-item>
      </el-timeline>
      <el-empty v-else description="暂无历史记录" />
    </div>
  </el-dialog>
</template>

<script setup>
import { ref } from 'vue'
import { getPurchaseContractChain } from '@/api/self/index'

const visible = ref(false)
const loading = ref(false)
const chainData = ref([])

const statusTagType = (status) => {
  const map = { DRAFT: 'info', PENDING: 'warning', ACTIVE: 'success', REJECTED: 'danger', TERMINATED: 'danger', EXPIRED: 'danger', CANCELLED: 'info' }
  return map[status] || 'info'
}

const statusLabel = (status) => {
  const map = { DRAFT: '草稿', PENDING: '审批中', ACTIVE: '已生效', REJECTED: '已驳回', TERMINATED: '已终止', EXPIRED: '已到期', CANCELLED: '已取消' }
  return map[status] || status || '-'
}

const open = async (contractId) => {
  visible.value = true
  loading.value = true
  chainData.value = []
  try {
    const res = await getPurchaseContractChain(contractId)
    if (res.code === 200 && res.data) {
      chainData.value = res.data.chain || []
    }
  } catch (e) {
    console.error('获取合同链路失败', e)
  } finally {
    loading.value = false
  }
}

const handleClose = () => {
  visible.value = false
}

defineExpose({ open })
</script>

<style scoped>
.chain-node { line-height: 1.6; }
.chain-header { display: flex; align-items: center; gap: 6px; }
.chain-no { font-weight: 600; font-size: 14px; }
.chain-info { color: var(--text-secondary); font-size: 12px; margin-top: 4px; }
</style>
