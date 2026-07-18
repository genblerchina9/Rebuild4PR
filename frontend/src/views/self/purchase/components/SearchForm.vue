<template>
  <el-form :model="searchForm" :inline="true" label-width="80px">
    <el-form-item label="关键词">
      <el-input
        v-model="searchForm.keyword"
        placeholder="合同编号/供应商名称"
        clearable
        style="width: 200px"
        @keyup.enter="handleSearch"
      />
    </el-form-item>
    <el-form-item label="供应商">
      <el-select
        v-model="searchForm.supplierId"
        placeholder="全部"
        filterable
        clearable
        style="width: 180px"
      >
        <el-option
          v-for="item in supplierOptions"
          :key="item.id"
          :label="item.merchantName || item.name"
          :value="item.id"
        />
      </el-select>
    </el-form-item>
    <el-form-item label="采购方式">
      <el-select v-model="searchForm.purchaseMode" placeholder="全部" clearable style="width: 120px">
        <el-option label="直采" value="DIRECT" />
        <el-option label="买断" value="BUYOUT" />
        <el-option label="代销" value="CONSIGNMENT" />
      </el-select>
    </el-form-item>
    <el-form-item label="状态">
      <el-select v-model="searchForm.status" placeholder="全部" clearable style="width: 120px">
        <el-option label="草稿" value="DRAFT" />
        <el-option label="审批中" value="PENDING" />
        <el-option label="已生效" value="ACTIVE" />
        <el-option label="已驳回" value="REJECTED" />
        <el-option label="已终止" value="TERMINATED" />
        <el-option label="已到期" value="EXPIRED" />
        <el-option label="已取消" value="CANCELLED" />
      </el-select>
    </el-form-item>
    <el-form-item>
      <el-button type="primary" @click="handleSearch">
        <Search :size="14" />
        搜索
      </el-button>
      <el-button @click="handleReset">
        <RefreshCcw :size="14" />
        重置
      </el-button>
    </el-form-item>
  </el-form>
</template>

<script setup>
import { reactive } from 'vue'

defineProps({
  supplierOptions: { type: Array, default: () => [] }
})

const emit = defineEmits(['search', 'reset'])

const searchForm = reactive({
  keyword: '',
  supplierId: null,
  purchaseMode: '',
  status: ''
})

const handleSearch = () => {
  emit('search', { ...searchForm })
}

const handleReset = () => {
  searchForm.keyword = ''
  searchForm.supplierId = null
  searchForm.purchaseMode = ''
  searchForm.status = ''
  emit('reset')
}
</script>
