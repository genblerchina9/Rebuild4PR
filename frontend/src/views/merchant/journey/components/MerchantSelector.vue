<template>
  <el-select
    v-model="selectedId"
    :placeholder="t('merchant.journey.searchPlaceholder')"
    filterable
    remote
    :remote-method="handleSearch"
    :loading="searching"
    clearable
    style="width: 280px"
    @change="handleChange"
  >
    <el-option
      v-for="item in options"
      :key="item.merchantId"
      :label="item.merchantName"
      :value="item.merchantId"
    >
      <span>{{ item.merchantName }}</span>
      <span v-if="item.brandName" style="float: right; color: var(--text-secondary); font-size: 12px">
        {{ item.brandName }}
      </span>
    </el-option>
  </el-select>
</template>

<script setup>
import { ref } from 'vue'
import { useI18n } from 'vue-i18n'
import { searchMerchants } from '@/api/merchant/journey'

const { t } = useI18n()
const emit = defineEmits(['select'])

const selectedId = ref(null)
const options = ref([])
const searching = ref(false)
let searchTimer = null

const handleSearch = (query) => {
  if (!query || query.length < 1) {
    options.value = []
    return
  }
  clearTimeout(searchTimer)
  searchTimer = setTimeout(async () => {
    searching.value = true
    try {
      const res = await searchMerchants(query)
      options.value = res.data || []
    } catch (e) {
      console.error('搜索商户失败:', e)
    } finally {
      searching.value = false
    }
  }, 300)
}

const handleChange = (val) => {
  if (val) {
    emit('select', val)
  }
}
</script>
