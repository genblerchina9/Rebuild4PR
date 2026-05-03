<template>
  <div class="page-container">
    <!-- 页面标题区 -->
    <div class="page-header">
      <div>
        <h1 class="page-title">{{ t('systemMgmt.codeRule.title') }}</h1>
        <p class="page-subtitle">{{ t('systemMgmt.codeRule.subtitle') }}</p>
      </div>
    </div>

    <!-- 数据表格 -->
    <el-card class="table-card">
      <div class="table-header">
        <h3 class="table-title">{{ t('systemMgmt.codeRule.ruleList') }}</h3>
      </div>

      <el-table
        :data="pagedData"
        v-loading="loading"
        row-key="id"
        border
        style="width: 100%"
      >
        <el-table-column prop="ruleName" :label="t('systemMgmt.codeRule.ruleName')" min-width="140" show-overflow-tooltip />
        <el-table-column prop="codePattern" :label="t('systemMgmt.codeRule.codePattern')" width="130" align="center">
          <template #default="{ row }">
            <el-tag :type="patternTagType(row.codePattern)" effect="light" size="small">
              {{ patternLabel(row.codePattern) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="prefix" :label="t('systemMgmt.codeRule.prefix')" width="80" align="center">
          <template #default="{ row }">
            <span>{{ row.prefix || '-' }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="separator" :label="t('systemMgmt.codeRule.separator')" width="80" align="center">
          <template #default="{ row }">
            <span>{{ row.separator || '-' }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="seqLength" :label="t('systemMgmt.codeRule.seqLength')" width="90" align="center">
          <template #default="{ row }">
            <span v-if="row.seqLength">{{ row.seqLength }} {{ t('systemMgmt.codeRule.digits') }}</span>
            <el-text v-else type="info" size="small">-</el-text>
          </template>
        </el-table-column>
        <el-table-column prop="example" :label="t('systemMgmt.codeRule.example')" min-width="180" show-overflow-tooltip>
          <template #default="{ row }">
            <code class="code-example">{{ row.example || '-' }}</code>
          </template>
        </el-table-column>
        <el-table-column prop="genMode" :label="t('systemMgmt.codeRule.genMode')" width="100" align="center">
          <template #default="{ row }">
            <el-tag :type="row.genMode === 'AUTO' ? 'success' : 'info'" size="small" effect="light">
              {{ row.genMode === 'AUTO' ? t('systemMgmt.codeRule.autoGen') : t('systemMgmt.codeRule.manualGen') }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="status" :label="t('common.status')" width="80" align="center">
          <template #default="{ row }">
            <el-switch
              v-model="row.status"
              :active-value="1"
              :inactive-value="0"
              :disabled="row.isSystem === 1"
              @change="handleToggleStatus(row)"
              inline-prompt
              :active-text="t('systemMgmt.common.enableShort')"
              :inactive-text="t('systemMgmt.common.stopShort')"
              size="small"
            />
          </template>
        </el-table-column>
        <el-table-column :label="t('common.operation')" width="100" align="center">
          <template #default="{ row }">
            <el-button link type="primary" size="small" @click="handleEdit(row)" v-if="hasPermission('system:codeRule:edit')">
              {{ t('common.edit') }}
            </el-button>
          </template>
        </el-table-column>
      </el-table>

      <div class="pagination-wrapper">
        <el-pagination
          v-model:current-page="currentPage"
          v-model:page-size="pageSize"
          :page-sizes="[10, 20, 50]"
          :total="tableData.length"
          layout="total, sizes, prev, pager, next, jumper"
          background
        />
      </div>
    </el-card>

    <!-- 编辑弹窗 -->
    <EditCodeRule
      v-model="editVisible"
      :rule="currentRule"
      @success="handleEditSuccess"
    />
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useI18n } from 'vue-i18n'
import { ElMessage } from 'element-plus'
import Icon from '@/components/Icon/index.vue'
import { listCodeRules, updateCodeRule } from '@/api/system/codeRule'
import { useUserStore } from '@/stores/user'
import EditCodeRule from './components/EditCodeRule.vue'

const { t } = useI18n()
const userStore = useUserStore()

const loading = ref(false)
const tableData = ref([])
const editVisible = ref(false)
const currentRule = ref(null)
const currentPage = ref(1)
const pageSize = ref(20)

const pagedData = computed(() => {
  const start = (currentPage.value - 1) * pageSize.value
  return tableData.value.slice(start, start + pageSize.value)
})

const hasPermission = (permission) => userStore.hasPermission(permission)

// 编码模式标签
const patternLabel = (pattern) => {
  const map = {
    HIERARCHICAL: t('systemMgmt.codeRule.patternHierarchical'),
    PURE_SEQ: t('systemMgmt.codeRule.patternPureSeq'),
    DATE_SEQ: t('systemMgmt.codeRule.patternDateSeq')
  }
  return map[pattern] || pattern
}

const patternTagType = (pattern) => {
  const map = {
    HIERARCHICAL: 'warning',
    PURE_SEQ: 'primary',
    DATE_SEQ: 'success'
  }
  return map[pattern] || 'info'
}

// 加载数据
const fetchData = async () => {
  loading.value = true
  try {
    const response = await listCodeRules()
    if (response.code === 200) {
      tableData.value = response.data || []
    } else {
      ElMessage.error(response.message || t('systemMgmt.codeRule.fetchFailed'))
    }
  } catch (error) {
    console.error('fetchCodeRules failed:', error)
    ElMessage.error(t('systemMgmt.codeRule.fetchFailed'))
  } finally {
    loading.value = false
  }
}

// 编辑
const handleEdit = (row) => {
  currentRule.value = { ...row }
  editVisible.value = true
}

// 切换状态
const handleToggleStatus = async (row) => {
  try {
    const response = await updateCodeRule({ id: row.id, status: row.status })
    if (response.code === 200) {
      ElMessage.success(t('common.operationSuccess'))
    } else {
      row.status = row.status === 1 ? 0 : 1
      ElMessage.error(response.message || t('common.operationFailed'))
    }
  } catch (error) {
    row.status = row.status === 1 ? 0 : 1
    ElMessage.error(t('common.operationFailed'))
  }
}

const handleEditSuccess = () => {
  editVisible.value = false
  fetchData()
}

onMounted(() => {
  fetchData()
})
</script>

<style lang="scss" scoped>
.page-container {
  padding: var(--content-padding);
}

.page-header {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  margin-bottom: var(--space-md);
}

.page-title {
  font-size: var(--font-size-page-title);
  font-weight: var(--font-weight-semibold);
  color: var(--text-primary);
  margin: 0 0 var(--space-xs) 0;
}

.page-subtitle {
  font-size: var(--font-size-secondary);
  color: var(--text-secondary);
  margin: 0;
}

.table-card {
  :deep(.el-card__body) {
    padding: var(--space-md);
  }
}

.table-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: var(--space-sm);
}

.table-title {
  font-size: var(--font-size-base);
  font-weight: var(--font-weight-medium);
  color: var(--text-primary);
  margin: 0;
}

.code-example {
  font-family: 'Consolas', 'Monaco', monospace;
  background: var(--el-fill-color-light);
  padding: 2px 6px;
  border-radius: 3px;
  font-size: 12px;
  color: var(--el-color-primary);
}

.pagination-wrapper {
  display: flex;
  justify-content: flex-end;
  margin-top: var(--space-md);
}
</style>
