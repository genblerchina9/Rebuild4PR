<template>
  <div class="page-container">
    <el-card shadow="never">
      <el-form :model="queryParams" inline style="margin-bottom: 12px">
        <el-form-item :label="$t('plan.review.reviewType')">
          <el-select v-model="queryParams.reviewType" clearable style="width: 130px">
            <el-option v-for="(label, key) in typeMap" :key="key" :label="label" :value="key" />
          </el-select>
        </el-form-item>
        <el-form-item :label="$t('plan.review.reviewStatus')">
          <el-select v-model="queryParams.reviewStatus" clearable style="width: 120px">
            <el-option v-for="(label, key) in statusMap" :key="key" :label="label" :value="key" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleQuery">{{ $t('common.search') }}</el-button>
          <el-button type="success" @click="handleCreate">{{ $t('plan.review.create') }}</el-button>
        </el-form-item>
      </el-form>

      <el-table :data="tableData" border stripe v-loading="loading">
        <el-table-column :label="$t('plan.review.reviewType')" prop="reviewType" min-width="120" align="center">
          <template #default="{ row }">{{ typeMap[row.reviewType] || row.reviewType }}</template>
        </el-table-column>
        <el-table-column :label="$t('plan.review.reviewPeriod')" prop="reviewPeriod" min-width="130" />
        <el-table-column :label="$t('plan.review.reviewDate')" prop="reviewDate" min-width="120" />
        <el-table-column :label="$t('plan.review.summary')" prop="summary" min-width="200" show-overflow-tooltip />
        <el-table-column :label="$t('plan.review.score')" prop="score" min-width="100" align="center">
          <template #default="{ row }">
            <span :style="{ color: getScoreColor(row.score), fontWeight: 'bold' }">{{ row.score != null ? row.score : '-' }}</span>
          </template>
        </el-table-column>
        <el-table-column :label="$t('plan.review.reviewStatus')" prop="reviewStatus" min-width="100" align="center">
          <template #default="{ row }">
            <el-tag :type="row.reviewStatus === 'PUBLISHED' ? 'success' : 'info'" size="small">{{ statusMap[row.reviewStatus] || row.reviewStatus }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column :label="$t('common.operation')" width="120" fixed="right" align="center">
          <template #default="{ row }">
            <div class="op-cell">
              <el-button link type="primary" size="small" @click="handleEdit(row)">{{ $t('common.edit') }}</el-button>
              <el-dropdown trigger="click" @command="(cmd) => handleCommand(cmd, row)">
                <el-button link type="info" size="small" class="op-more">
                  <Icon name="MoreVertical" :size="14" />
                </el-button>
                <template #dropdown>
                  <el-dropdown-menu>
                    <el-dropdown-item v-if="row.reviewStatus === 'DRAFT'" command="publish">
                      <Icon name="Send" :size="14" style="margin-right: 6px; color: var(--success);" />
                      {{ $t('plan.review.publish') }}
                    </el-dropdown-item>
                    <el-dropdown-item v-if="row.reviewStatus === 'DRAFT'" command="delete" divided>
                      <Icon name="Trash2" :size="14" style="margin-right: 6px; color: var(--danger);" />
                      {{ $t('common.delete') }}
                    </el-dropdown-item>
                  </el-dropdown-menu>
                </template>
              </el-dropdown>
            </div>
          </template>
        </el-table-column>
      </el-table>

      <el-pagination style="margin-top: 12px; justify-content: flex-end" v-model:current-page="queryParams.page"
        v-model:page-size="queryParams.size" :total="total" :page-sizes="[10, 20, 50]"
        layout="total, sizes, prev, pager, next" @size-change="fetchData" @current-change="fetchData" />
    </el-card>

    <!-- 新建/编辑复盘弹窗 -->
    <el-dialog v-model="dialogVisible" :title="isEdit ? $t('plan.review.edit') : $t('plan.review.create')" width="650px" destroy-on-close>
      <el-form ref="formRef" :model="form" label-width="100px">
        <el-form-item :label="$t('plan.review.reviewType')">
          <el-select v-model="form.reviewType" style="width: 100%" :teleported="false">
            <el-option v-for="(label, key) in typeMap" :key="key" :label="label" :value="key" />
          </el-select>
        </el-form-item>
        <el-form-item :label="$t('plan.review.reviewPeriod')">
          <el-input v-model="form.reviewPeriod" :placeholder="$t('plan.review.periodPlaceholder')" />
        </el-form-item>
        <el-form-item :label="$t('plan.review.reviewDate')">
          <el-date-picker v-model="form.reviewDate" value-format="YYYY-MM-DD" style="width: 100%" :teleported="false" />
        </el-form-item>
        <el-form-item :label="$t('plan.review.summary')">
          <el-input v-model="form.summary" type="textarea" :rows="3" />
        </el-form-item>
        <el-form-item :label="$t('plan.review.issues')">
          <el-input v-model="form.issues" type="textarea" :rows="3" />
        </el-form-item>
        <el-form-item :label="$t('plan.review.lessons')">
          <el-input v-model="form.lessons" type="textarea" :rows="3" />
        </el-form-item>
        <el-form-item :label="$t('plan.review.actionItems')">
          <el-input v-model="form.actionItems" type="textarea" :rows="3" />
        </el-form-item>
        <el-form-item :label="$t('plan.review.score')">
          <el-input-number v-model="form.score" :min="0" :max="100" :precision="1" style="width: 100%" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">{{ $t('common.cancel') }}</el-button>
        <el-button type="primary" @click="submitForm">{{ $t('common.confirm') }}</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed } from 'vue'
import { useI18n } from 'vue-i18n'
import { ElMessage, ElMessageBox } from 'element-plus'
import Icon from '@/components/Icon/index.vue'
import { getPlanReviewPage, createPlanReview, updatePlanReview, publishPlanReview, deletePlanReview } from '@/api/plan/review'

const { t } = useI18n()
const loading = ref(false)
const tableData = ref([])
const total = ref(0)
const dialogVisible = ref(false)
const isEdit = ref(false)
const form = ref({})

const queryParams = reactive({ page: 1, size: 20, reviewType: '', reviewStatus: '' })

const typeMap = computed(() => ({
  WEEKLY: t('plan.review.type.WEEKLY'),
  MONTHLY: t('plan.review.type.MONTHLY'),
  QUARTERLY: t('plan.review.type.QUARTERLY'),
  ANNUAL: t('plan.review.type.ANNUAL')
}))

const statusMap = computed(() => ({
  DRAFT: t('plan.review.status.DRAFT'),
  PUBLISHED: t('plan.review.status.PUBLISHED')
}))

const getScoreColor = (score) => {
  if (score == null) return 'var(--text-secondary)'
  if (score >= 80) return '#67c23a'
  if (score >= 60) return '#e6a23c'
  return '#f56c6c'
}

const fetchData = async () => {
  loading.value = true
  try {
    const res = await getPlanReviewPage(queryParams)
    if (res.code === 200) {
      tableData.value = res.data?.records || []
      total.value = res.data?.total || 0
    }
  } catch (e) { console.error(e) }
  loading.value = false
}

const handleQuery = () => { queryParams.page = 1; fetchData() }

const handleCreate = () => {
  isEdit.value = false
  form.value = { reviewType: 'QUARTERLY', reviewPeriod: '', reviewDate: '', summary: '', issues: '', lessons: '', actionItems: '', score: null }
  dialogVisible.value = true
}

const handleEdit = (row) => {
  isEdit.value = true
  form.value = { ...row }
  dialogVisible.value = true
}

const submitForm = async () => {
  try {
    const res = isEdit.value ? await updatePlanReview(form.value) : await createPlanReview(form.value)
    if (res.code === 200) {
      ElMessage.success(isEdit.value ? t('common.editSuccess') : t('common.addSuccess'))
      dialogVisible.value = false
      fetchData()
    } else {
      ElMessage.error(res.message || t('common.operationFailed'))
    }
  } catch (e) { ElMessage.error(e.message) }
}

const handlePublish = async (row) => {
  try {
    await ElMessageBox.confirm(t('plan.review.publishConfirm'), t('common.tip'))
    const res = await publishPlanReview(row.id)
    if (res.code === 200) { ElMessage.success(t('common.operationSuccess')); fetchData() }
  } catch (e) { /* cancelled */ }
}

const handleDelete = async (row) => {
  try {
    await ElMessageBox.confirm(t('plan.review.deleteConfirm'), t('common.tip'), { type: 'warning' })
    const res = await deletePlanReview(row.id)
    if (res.code === 200) { ElMessage.success(t('common.deleteSuccess')); fetchData() }
  } catch (e) { /* cancelled */ }
}

const handleCommand = (cmd, row) => {
  switch (cmd) {
    case 'publish': handlePublish(row); break
    case 'delete': handleDelete(row); break
  }
}

fetchData()
</script>

<style lang="scss" scoped>
.op-cell {
  display: inline-flex;
  align-items: center;
  gap: 2px;
}
.op-more {
  padding: 2px 4px !important;
}
</style>
