<template>
  <el-form :model="searchForm" :inline="true" label-width="80px">
    <el-form-item :label="t('merchant.contract.keyword')">
      <el-input
        v-model="searchForm.keyword"
        :placeholder="t('merchant.contract.keywordPlaceholder')"
        clearable
        style="width: 200px"
        @keyup.enter="handleSearch"
      />
    </el-form-item>
    <el-form-item :label="t('merchant.contract.contractStatus')">
      <el-select
        v-model="searchForm.contractStatus"
        :placeholder="t('common.all')"
        clearable
        style="width: 140px"
      >
        <el-option :label="t('merchant.contract.statusDraft')" value="DRAFT" />
        <el-option :label="t('merchant.contract.statusPending')" value="PENDING" />
        <el-option :label="t('merchant.contract.statusActive')" value="ACTIVE" />
        <el-option :label="t('merchant.contract.statusPendingEffective')" value="PENDING_EFFECTIVE" />
        <el-option :label="t('merchant.contract.statusExpired')" value="EXPIRED" />
        <el-option :label="t('merchant.contract.statusTerminated')" value="TERMINATED" />
        <el-option :label="t('merchant.contract.statusArchived')" value="ARCHIVED" />
      </el-select>
    </el-form-item>
    <el-form-item :label="t('merchant.contract.contractType')">
      <el-select
        v-model="searchForm.contractType"
        :placeholder="t('common.all')"
        clearable
        style="width: 100px"
      >
        <el-option :label="t('merchant.contract.typeNew')" value="NEW" />
        <el-option :label="t('merchant.contract.typeRenewal')" value="RENEWAL" />
        <el-option :label="t('merchant.contract.typeAmendment')" value="AMENDMENT" />
      </el-select>
    </el-form-item>
    <el-form-item :label="t('merchant.contract.merchant')">
      <el-select
        v-model="searchForm.merchantId"
        :placeholder="t('merchant.contract.allMerchants')"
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
    <el-form-item label="资产类型">
      <el-select
        v-model="searchForm.assetType"
        placeholder="全部"
        clearable
        style="width: 120px"
      >
        <el-option label="铺位" value="SHOP" />
        <el-option label="写字楼" value="OFFICE_SPACE" />
        <el-option label="广告位" value="ADVERTISING" />
        <el-option label="仓库" value="WAREHOUSE" />
        <el-option label="车位" value="PARKING" />
        <el-option label="共享空间" value="SHARED_SPACE" />
      </el-select>
    </el-form-item>
    <el-form-item>
      <el-button type="primary" :icon="Search" @click="handleSearch">{{ t('common.search') }}</el-button>
      <el-button :icon="Refresh" @click="handleReset">{{ t('common.reset') }}</el-button>
    </el-form-item>
  </el-form>
</template>

<script setup>
import { reactive } from 'vue'
import { useI18n } from 'vue-i18n'
import { Search, Refresh } from '@element-plus/icons-vue'

const { t } = useI18n()

defineProps({
  merchantOptions: { type: Array, default: () => [] }
})

const emit = defineEmits(['search', 'reset'])

const searchForm = reactive({
  keyword: '',
  contractStatus: '',
  contractType: '',
  merchantId: null,
  assetType: ''
})

const handleSearch = () => {
  emit('search', { ...searchForm })
}

const handleReset = () => {
  searchForm.keyword = ''
  searchForm.contractStatus = ''
  searchForm.contractType = ''
  searchForm.merchantId = null
  searchForm.assetType = ''
  emit('reset')
}
</script>
