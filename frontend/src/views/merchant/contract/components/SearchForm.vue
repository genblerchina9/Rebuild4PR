<template>
  <el-form :model="searchForm" :inline="true" label-width="80px">
    <el-form-item label="关键字">
      <el-input
        v-model="searchForm.keyword"
        placeholder="合同号/商户名/铺位"
        clearable
        style="width: 200px"
        @keyup.enter="handleSearch"
      />
    </el-form-item>
    <el-form-item label="合同状态">
      <el-select
        v-model="searchForm.contractStatus"
        placeholder="全部"
        clearable
        style="width: 140px"
      >
        <el-option label="草稿" value="DRAFT" />
        <el-option label="待审核" value="PENDING" />
        <el-option label="生效中" value="ACTIVE" />
        <el-option label="已到期" value="EXPIRED" />
        <el-option label="已终止" value="TERMINATED" />
      </el-select>
    </el-form-item>
    <el-form-item label="商户">
      <el-select
        v-model="searchForm.merchantId"
        placeholder="全部商户"
        filterable
        clearable
        style="width: 180px"
      >
        <el-option
          v-for="item in merchantOptions"
          :key="item.id"
          :label="item.merchantName || item.name"
          :value="item.id"
        />
      </el-select>
    </el-form-item>
    <el-form-item>
      <el-button type="primary" :icon="Search" @click="handleSearch">搜索</el-button>
      <el-button :icon="Refresh" @click="handleReset">重置</el-button>
    </el-form-item>
  </el-form>
</template>

<script setup>
import { reactive } from 'vue'
import { Search, Refresh } from '@element-plus/icons-vue'

defineProps({
  merchantOptions: { type: Array, default: () => [] }
})

const emit = defineEmits(['search', 'reset'])

const searchForm = reactive({
  keyword: '',
  contractStatus: '',
  merchantId: null
})

const handleSearch = () => {
  emit('search', { ...searchForm })
}

const handleReset = () => {
  searchForm.keyword = ''
  searchForm.contractStatus = ''
  searchForm.merchantId = null
  emit('reset')
}
</script>
