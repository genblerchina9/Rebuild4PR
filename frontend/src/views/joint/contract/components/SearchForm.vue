<template>
  <el-form :model="searchForm" :inline="true" label-width="80px">
    <el-form-item :label="t('joint.contract.keyword')">
      <el-input
        v-model="searchForm.keyword"
        :placeholder="t('joint.contract.keywordPlaceholder')"
        clearable
        style="width: 200px"
        @keyup.enter="handleSearch"
      />
    </el-form-item>
    <el-form-item :label="t('joint.contract.contractStatus')">
      <el-select
        v-model="searchForm.contractStatus"
        :placeholder="t('common.all')"
        clearable
        style="width: 140px"
      >
        <el-option :label="t('joint.contract.statusDraft')" value="DRAFT" />
        <el-option :label="t('joint.contract.statusPending')" value="PENDING" />
        <el-option :label="t('joint.contract.statusEffective')" value="EFFECTIVE" />
        <el-option :label="t('joint.contract.statusExpired')" value="EXPIRED" />
        <el-option :label="t('joint.contract.statusTerminated')" value="TERMINATED" />
      </el-select>
    </el-form-item>
    <el-form-item :label="t('joint.contract.contractType')">
      <el-select
        v-model="searchForm.contractType"
        :placeholder="t('common.all')"
        clearable
        style="width: 100px"
      >
        <el-option :label="t('joint.contract.typeNew')" value="NEW" />
        <el-option :label="t('joint.contract.typeRenew')" value="RENEW" />
        <el-option :label="t('joint.contract.typeChange')" value="CHANGE" />
      </el-select>
    </el-form-item>
    <el-form-item :label="t('joint.contract.merchant')">
      <el-select
        v-model="searchForm.merchantId"
        :placeholder="t('joint.contract.allMerchants')"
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
      <el-button type="primary" @click="handleSearch">
        <Icon name="Search" :size="14" />
        {{ t('common.search') }}
      </el-button>
      <el-button @click="handleReset">
        <Icon name="RefreshCcw" :size="14" />
        {{ t('common.reset') }}
      </el-button>
    </el-form-item>
  </el-form>
</template>

<script setup>
import { reactive } from 'vue'
import { useI18n } from 'vue-i18n'

const { t } = useI18n()

defineProps({
  merchantOptions: { type: Array, default: () => [] }
})

const emit = defineEmits(['search', 'reset'])

const searchForm = reactive({
  keyword: '',
  contractStatus: '',
  contractType: '',
  merchantId: null
})

const handleSearch = () => {
  emit('search', { ...searchForm })
}

const handleReset = () => {
  searchForm.keyword = ''
  searchForm.contractStatus = ''
  searchForm.contractType = ''
  searchForm.merchantId = null
  emit('reset')
}
</script>
