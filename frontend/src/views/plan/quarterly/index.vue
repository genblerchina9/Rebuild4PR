<template>
  <div class="page-container">
    <el-card shadow="never">
      <template #header>
        <span>{{ $t('plan.quarterly.title') }}</span>
        <el-select v-model="selectedAnnualPlanId" :placeholder="$t('plan.annual.selectPlaceholder')" style="float: right; width: 200px" @change="fetchData">
          <el-option v-for="p in annualPlans" :key="p.id" :label="p.planName" :value="p.id" />
        </el-select>
      </template>

      <el-row :gutter="16">
        <el-col :span="6" v-for="q in quarterlyList" :key="q.id">
          <el-card shadow="hover" :body-style="{ padding: '20px' }">
            <div style="text-align: center; margin-bottom: 12px">
              <el-tag :type="q.quarterStatus === 'COMPLETED' ? 'success' : q.quarterStatus === 'ACTIVE' ? 'primary' : 'info'" size="large">
                {{ q.yearQuarter || ('Q' + q.quarter) }}
              </el-tag>
            </div>
            <div style="font-size: 13px; color: var(--text-secondary); margin-bottom: 8px">{{ q.planName }}</div>
            <div style="font-size: 12px; color: var(--text-secondary)">{{ q.startDate }} ~ {{ q.endDate }}</div>
            <div style="font-size: 12px; color: var(--text-secondary); margin-top: 4px">{{ $t('plan.quarterly.responsiblePerson') }}: {{ q.responsiblePerson || '-' }}</div>
            <div style="margin-top: 12px">
              <el-button v-if="q.quarterStatus === 'DRAFT'" size="small" type="primary" @click="handleActivate(q)">{{ $t('plan.quarterly.activateBtn') }}</el-button>
              <el-button v-if="q.quarterStatus === 'ACTIVE'" size="small" type="success" @click="handleComplete(q)">{{ $t('plan.quarterly.completeBtn') }}</el-button>
            </div>
          </el-card>
        </el-col>
      </el-row>

      <el-empty v-if="!quarterlyList.length && !loading" :description="$t('plan.quarterly.emptyMessage')" />
    </el-card>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useI18n } from 'vue-i18n'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getQuarterlyByAnnualPlan, activateQuarterly, completeQuarterly } from '@/api/plan/quarterly'
import { getPlanAnnualPage } from '@/api/plan/annual'

const { t } = useI18n()
const loading = ref(false)
const quarterlyList = ref([])
const annualPlans = ref([])
const selectedAnnualPlanId = ref(null)

const fetchAnnualPlans = async () => {
  try {
    const res = await getPlanAnnualPage({ page: 1, size: 100 })
    if (res.code === 200) {
      annualPlans.value = res.data?.records || []
      if (annualPlans.value.length) {
        const active = annualPlans.value.find(p => p.planStatus === 'ACTIVE')
        selectedAnnualPlanId.value = active?.id || annualPlans.value[0].id
        fetchData()
      }
    }
  } catch (e) { console.error(e) }
}

const fetchData = async () => {
  if (!selectedAnnualPlanId.value) return
  loading.value = true
  try {
    const res = await getQuarterlyByAnnualPlan(selectedAnnualPlanId.value)
    if (res.code === 200) quarterlyList.value = res.data || []
  } catch (e) { console.error(e) }
  loading.value = false
}

const handleActivate = async (q) => {
  try {
    await ElMessageBox.confirm(`${t('plan.quarterly.activateBtn')} ${q.yearQuarter || ('Q' + q.quarter)}？`, t('common.tip'))
    const res = await activateQuarterly(q.id)
    if (res.code === 200) { ElMessage.success(t('common.operationSuccess')); fetchData() }
  } catch (e) { /* cancelled */ }
}

const handleComplete = async (q) => {
  try {
    await ElMessageBox.confirm(`${t('plan.quarterly.completeBtn')} ${q.yearQuarter || ('Q' + q.quarter)}？`, t('common.tip'))
    const res = await completeQuarterly(q.id)
    if (res.code === 200) { ElMessage.success(t('common.operationSuccess')); fetchData() }
  } catch (e) { /* cancelled */ }
}

onMounted(fetchAnnualPlans)
</script>
