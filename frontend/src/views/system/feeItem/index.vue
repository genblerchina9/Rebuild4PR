<template>
  <div class="page-container">
    <!-- 页面标题区 -->
    <div class="page-header">
      <div>
        <h1 class="page-title">{{ t('systemMgmt.feeItem.title') }}</h1>
        <p class="page-subtitle">{{ t('systemMgmt.feeItem.subtitle') }}</p>
      </div>
      <div class="page-actions">
        <el-button
          type="primary"
          @click="handleAdd"
          v-if="hasPermission('base:feeItem:add')"
        >
          <Icon name="Plus" :size="16" />
          {{ t('systemMgmt.feeItem.addItem') }}
        </el-button>
      </div>
    </div>

    <!-- 搜索筛选区 -->
    <el-card class="search-card">
      <el-form :inline="true">
        <el-form-item :label="t('common.search')">
          <el-input
            v-model="queryParams.keyword"
            :placeholder="t('systemMgmt.feeItem.searchPlaceholder')"
            clearable
            style="width: 200px"
            @keyup.enter="handleSearch"
          />
        </el-form-item>
        <el-form-item :label="t('systemMgmt.feeItem.category')">
          <el-select
            v-model="queryParams.itemCategory"
            :placeholder="t('systemMgmt.feeItem.categoryPlaceholder')"
            clearable
            style="width: 140px"
            :teleported="false"
          >
            <el-option
              v-for="item in categoryOptions"
              :key="item.value"
              :label="item.label"
              :value="item.value"
            />
          </el-select>
        </el-form-item>
        <el-form-item :label="t('common.status')">
          <el-select
            v-model="queryParams.status"
            :placeholder="t('systemMgmt.feeItem.statusPlaceholder')"
            clearable
            style="width: 100px"
            :teleported="false"
          >
            <el-option :label="t('common.enable')" :value="1" />
            <el-option :label="t('common.disable')" :value="0" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleSearch">
            <Icon name="Search" :size="16" />
            {{ t('common.search') }}
          </el-button>
          <el-button @click="handleReset">{{ t('common.reset') }}</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <!-- 数据表格 -->
    <el-card class="table-card">
      <div class="table-header">
        <h3 class="table-title">{{ t('systemMgmt.feeItem.itemList') }}</h3>
      </div>

      <el-table
        :data="tableData"
        v-loading="loading"
        row-key="id"
        border
        class="data-table"
      >
        <el-table-column prop="itemCode" :label="t('systemMgmt.feeItem.itemCode')" width="140" show-overflow-tooltip>
          <template #default="{ row }">
            <el-text type="info" size="small">{{ row.itemCode }}</el-text>
          </template>
        </el-table-column>
        <el-table-column prop="itemName" :label="t('systemMgmt.feeItem.itemName')" min-width="160" show-overflow-tooltip />
        <el-table-column prop="itemCategory" :label="t('systemMgmt.feeItem.category')" width="120" align="center">
          <template #default="{ row }">
            <el-tag size="small" :type="getCategoryTagType(row.itemCategory)">
              {{ getCategoryLabel(row.itemCategory) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="calcType" :label="t('systemMgmt.feeItem.calcType')" width="120" align="center">
          <template #default="{ row }">
            <span>{{ getCalcTypeLabel(row.calcType) }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="feeAttribute" :label="t('systemMgmt.feeItem.feeAttribute')" width="100" align="center">
          <template #default="{ row }">
            <el-tag v-if="row.feeAttribute === 'COST'" type="warning" size="small">
              {{ t('systemMgmt.feeItem.feeAttributeCost') }}
            </el-tag>
            <el-tag v-else type="success" size="small">
              {{ t('systemMgmt.feeItem.feeAttributeFee') }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="collectionMethod" :label="t('systemMgmt.feeItem.collectionMethod')" width="100" align="center">
          <template #default="{ row }">
            <el-tag v-if="row.collectionMethod === 'CASH'" size="small">
              {{ t('systemMgmt.feeItem.collectionMethodCash') }}
            </el-tag>
            <el-tag v-else type="primary" size="small">
              {{ t('systemMgmt.feeItem.collectionMethodDeduct') }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="defaultValue" :label="t('systemMgmt.feeItem.defaultValue')" width="120" align="right">
          <template #default="{ row }">
            <span v-if="row.defaultValue !== null && row.defaultValue !== undefined">
              {{ row.defaultValue }}
              <span v-if="row.calcType === 'PERCENT'">%</span>
              <span v-else-if="row.calcType === 'PER_AREA'">元/㎡</span>
              <span v-else>元</span>
            </span>
            <span v-else>-</span>
          </template>
        </el-table-column>
        <el-table-column prop="unit" :label="t('systemMgmt.feeItem.unit')" width="80" align="center">
          <template #default="{ row }">
            <span>{{ row.unit || '-' }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="invoiceGoodsName" :label="t('systemMgmt.feeItem.invoiceGoodsName')" min-width="130" show-overflow-tooltip>
          <template #default="{ row }">
            <span v-if="row.invoiceGoodsName">{{ row.invoiceGoodsName }}</span>
            <el-text v-else type="warning" size="small">{{ t('systemMgmt.feeItem.invoiceNotSet') }}</el-text>
          </template>
        </el-table-column>
        <el-table-column prop="taxRate" :label="t('systemMgmt.feeItem.taxRate')" width="80" align="center">
          <template #default="{ row }">
            <span v-if="row.taxRate !== null && row.taxRate !== undefined">{{ (row.taxRate * 100).toFixed(0) }}%</span>
            <span v-else>-</span>
          </template>
        </el-table-column>
        <el-table-column prop="isSystem" :label="t('systemMgmt.feeItem.isSystem')" width="80" align="center">
          <template #default="{ row }">
            <el-tag v-if="row.isSystem === 1" type="warning" size="small">
              {{ t('systemMgmt.feeItem.systemBuilt') }}
            </el-tag>
            <span v-else>-</span>
          </template>
        </el-table-column>
        <el-table-column prop="isRequired" :label="t('systemMgmt.feeItem.isRequired')" width="80" align="center">
          <template #default="{ row }">
            <el-tag v-if="row.isRequired === 1" type="success" size="small">
              {{ t('systemMgmt.feeItem.required') }}
            </el-tag>
            <span v-else>{{ t('systemMgmt.feeItem.optional') }}</span>
          </template>
        </el-table-column>
        <el-table-column label="收费主体配置" width="110" align="center">
          <template #default="{ row }">
            <el-button
              link
              type="primary"
              size="small"
              @click="openCompanyDialog(row)"
              v-if="hasPermission('base:feeItem:edit')"
            >
              <Icon name="Building2" :size="14" style="margin-right: 2px;" />
              配置
            </el-button>
            <span v-else>-</span>
          </template>
        </el-table-column>
        <el-table-column prop="status" :label="t('common.status')" width="70" align="center">
          <template #default="{ row }">
            <el-switch
              v-model="row.status"
              :active-value="1"
              :inactive-value="0"
              :disabled="!hasPermission('base:feeItem:edit')"
              @change="handleToggleStatus(row)"
              inline-prompt
              :active-text="t('systemMgmt.feeItem.activeText')"
              :inactive-text="t('systemMgmt.feeItem.inactiveText')"
              size="small"
            />
          </template>
        </el-table-column>
        <el-table-column :label="t('common.operation')" width="100" fixed="right" align="center">
          <template #default="{ row }">
            <div class="op-cell">
              <el-button link type="primary" size="small" @click="handleEdit(row)" v-if="hasPermission('base:feeItem:edit')">{{ t('common.edit') }}</el-button>
              <el-dropdown trigger="click" @command="(cmd) => handleCommand(cmd, row)">
                <el-button link type="info" size="small" class="op-more">
                  <Icon name="MoreVertical" :size="14" />
                </el-button>
                <template #dropdown>
                  <el-dropdown-menu>
                    <el-dropdown-item command="delete" v-if="hasPermission('base:feeItem:delete') && row.isSystem !== 1">
                      <Icon name="Trash2" :size="14" style="margin-right: 6px; color: var(--danger);" />
                      {{ t('common.delete') }}
                    </el-dropdown-item>
                  </el-dropdown-menu>
                </template>
              </el-dropdown>
            </div>
          </template>
        </el-table-column>
      </el-table>

      <!-- 分页 -->
      <div class="pagination-wrapper">
        <el-pagination
          v-model:current-page="queryParams.pageNum"
          v-model:page-size="queryParams.pageSize"
          :page-sizes="[10, 20, 50, 100]"
          :total="total"
          layout="total, sizes, prev, pager, next, jumper"
          @size-change="handleSizeChange"
          @current-change="handleCurrentChange"
        />
      </div>
    </el-card>

    <!-- 费用项目编辑对话框 -->
    <FeeItemForm
      v-model="formDialogVisible"
      :feeItem="currentItem"
      :mode="formMode"
      @success="handleFormSuccess"
    />

    <!-- 收费主体配置对话框 -->
    <el-dialog
      v-model="companyDialogVisible"
      :title="'配置默认收费主体 - ' + (companyDialogFeeItem?.itemName || '')"
      width="560px"
      destroy-on-close
      :teleported="false"
    >
      <div v-loading="companyDialogLoading">
        <el-table :data="companyDialogRows" border size="small">
          <el-table-column prop="orgName" label="组织/项目" min-width="140" />
          <el-table-column label="默认收费主体" min-width="200">
            <template #default="{ row }">
              <el-select
                v-model="row.signCompanyId"
                placeholder="请选择"
                clearable
                filterable
                size="small"
                style="width: 100%"
                :teleported="false"
              >
                <el-option
                  v-for="company in signCompanyOptionsByOrg(row.orgId)"
                  :key="company.id"
                  :label="company.companyName || company.orgName"
                  :value="company.id"
                />
              </el-select>
            </template>
          </el-table-column>
        </el-table>
        <div style="margin-top: 8px; color: var(--el-text-color-secondary); font-size: 12px;">
          为每个组织设置该费用项的默认收款主体，合同录入时自动带出。
        </div>
      </div>
      <template #footer>
        <el-button @click="companyDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="companyDialogSaving" @click="saveCompanyBindings">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, computed } from 'vue'
import { useI18n } from 'vue-i18n'
import { ElMessage, ElMessageBox } from 'element-plus'
import Icon from '@/components/Icon/index.vue'
import { feeItemApi } from '@/api/system/feeItem'
import { useUserStore } from '@/stores/user'
import FeeItemForm from './components/FeeItemForm.vue'
import { getOrgsForSelect } from '@/api/organization'
import { getSignCompanyList } from '@/api/system/signCompany'

const { t } = useI18n()
const userStore = useUserStore()

// 响应式数据
const loading = ref(false)
const tableData = ref([])
const total = ref(0)
const queryParams = reactive({
  pageNum: 1,
  pageSize: 20,
  keyword: '',
  itemCategory: null,
  status: null
})

// 对话框状态
const formDialogVisible = ref(false)

// ========== 收费主体配置弹窗 ==========
const companyDialogVisible = ref(false)
const companyDialogLoading = ref(false)
const companyDialogSaving = ref(false)
const companyDialogFeeItem = ref(null)
const companyDialogRows = ref([])
const allSignCompanies = ref([])

// 按组织获取收费主体选项
const signCompanyOptionsByOrg = (orgId) => {
  return allSignCompanies.value.filter(c => String(c.orgId) === String(orgId))
}

// 打开收费主体配置弹窗
const openCompanyDialog = async (row) => {
  companyDialogFeeItem.value = row
  companyDialogVisible.value = true
  companyDialogLoading.value = true
  try {
    // 并行加载组织列表、收费主体列表、已有绑定
    const [orgRes, companyRes, bindingRes] = await Promise.all([
      getOrgsForSelect(),
      getSignCompanyList(),
      feeItemApi.getFeeItemCompanyBindings(row.id)
    ])
    const orgs = (orgRes.data || []).filter(o => o.orgLevel === 2)
    allSignCompanies.value = companyRes.data || []
    const bindings = bindingRes.data || []
    const bindingMap = {}
    for (const b of bindings) {
      bindingMap[b.orgId] = b.signCompanyId
    }
    companyDialogRows.value = orgs.map(org => ({
      orgId: org.id,
      orgName: org.orgName,
      signCompanyId: bindingMap[org.id] || null
    }))
  } catch (e) {
    console.error('加载收费主体配置失败:', e)
    ElMessage.error('加载数据失败')
  } finally {
    companyDialogLoading.value = false
  }
}

// 保存收费主体绑定
const saveCompanyBindings = async () => {
  companyDialogSaving.value = true
  try {
    const feeItemId = companyDialogFeeItem.value.id
    const bindings = companyDialogRows.value
      .filter(r => r.signCompanyId)
      .map(r => ({ orgId: r.orgId, signCompanyId: r.signCompanyId }))
    await feeItemApi.saveFeeItemCompanyBindings(feeItemId, bindings)
    ElMessage.success('收费主体配置已保存')
    companyDialogVisible.value = false
  } catch (e) {
    console.error('保存收费主体配置失败:', e)
    ElMessage.error('保存失败')
  } finally {
    companyDialogSaving.value = false
  }
}

// 当前操作数据
const currentItem = ref(null)
const formMode = ref('add')

// 权限检查
const hasPermission = (permission) => {
  return userStore.hasPermission(permission)
}

// 费用类别选项
const categoryOptions = computed(() => [
  { value: 'RENTAL', label: t('systemMgmt.feeItem.categoryRent') },
  { value: 'PROPERTY', label: t('systemMgmt.feeItem.categoryProperty') },
  { value: 'UTILITY', label: t('systemMgmt.feeItem.categoryUtility') },
  { value: 'DEPOSIT', label: t('systemMgmt.feeItem.categoryDeposit') },
  { value: 'MARKETING', label: t('systemMgmt.feeItem.categoryMarketing') },
  { value: 'INTENTION', label: t('systemMgmt.feeItem.categoryIntention') },
  { value: 'OTHER', label: t('systemMgmt.feeItem.categoryOther') }
])

// 获取费用类别标签类型
const getCategoryTagType = (category) => {
  const typeMap = {
    RENTAL: 'primary',
    PROPERTY: 'success',
    UTILITY: 'warning',
    DEPOSIT: 'danger',
    MARKETING: 'info',
    INTENTION: 'info',
    OTHER: 'info'
  }
  return typeMap[category] || 'info'
}

// 获取费用类别标签
const getCategoryLabel = (category) => {
  const item = categoryOptions.value.find(opt => opt.value === category)
  return item ? item.label : category
}

// 计费方式标签
const getCalcTypeLabel = (calcType) => {
  const labelMap = {
    FIXED: '固定金额',
    PER_AREA: '按面积',
    PERCENT: '按比例'
  }
  return labelMap[calcType] || calcType
}

// 搜索
const handleSearch = () => {
  queryParams.pageNum = 1
  fetchList()
}

// 重置
const handleReset = () => {
  queryParams.keyword = ''
  queryParams.itemCategory = null
  queryParams.status = null
  queryParams.pageNum = 1
  fetchList()
}

// 分页
const handleSizeChange = (size) => {
  queryParams.pageSize = size
  fetchList()
}

const handleCurrentChange = (page) => {
  queryParams.pageNum = page
  fetchList()
}

// 新增
const handleAdd = () => {
  currentItem.value = {
    status: 1,
    isSystem: 0,
    isRequired: 0,
    sortOrder: 0
  }
  formMode.value = 'add'
  formDialogVisible.value = true
}

// 编辑
const handleEdit = (row) => {
  currentItem.value = { ...row }
  formMode.value = 'edit'
  formDialogVisible.value = true
}

// 删除
const handleDelete = (row) => {
  ElMessageBox.confirm(
    t('systemMgmt.feeItem.deleteConfirm', { name: row.itemName }),
    t('common.deleteTitle'),
    {
      confirmButtonText: t('common.confirm'),
      cancelButtonText: t('common.cancel'),
      type: 'warning'
    }
  ).then(async () => {
    try {
      const response = await feeItemApi.deleteFeeItem(row.id)
      if (response.code === 200) {
        ElMessage.success(t('common.deleteSuccess'))
        fetchList()
      } else {
        ElMessage.error(response.message || t('common.deleteFailed'))
      }
    } catch (error) {
      console.error('Delete fee item failed:', error)
      ElMessage.error(error.message || t('common.deleteFailed'))
    }
  }).catch(() => {})
}

// 切换状态
const handleToggleStatus = async (row) => {
  const newStatus = row.status === 1 ? 0 : 1

  try {
    const response = await feeItemApi.updateFeeItemStatus(row.id, newStatus)
    if (response.code === 200) {
      ElMessage.success(t('common.operationSuccess'))
      fetchList()
    } else {
      row.status = newStatus === 1 ? 0 : 1
      ElMessage.error(response.message || t('common.operationFailed'))
    }
  } catch (error) {
    row.status = newStatus === 1 ? 0 : 1
    console.error('Toggle fee item status failed:', error)
    ElMessage.error(t('common.operationFailed'))
  }
}

// 更多操作
const handleCommand = (cmd, row) => {
  if (cmd === 'delete') {
    handleDelete(row)
  }
}

// 表单成功回调
const handleFormSuccess = () => {
  formDialogVisible.value = false
  fetchList()
}

// 获取列表
const fetchList = async () => {
  loading.value = true
  try {
    const response = await feeItemApi.getFeeItemPage(queryParams)
    if (response.code === 200) {
      tableData.value = response.data?.records || []
      total.value = Number(response.data?.total) || 0
    } else {
      ElMessage.error(response.message || t('systemMgmt.feeItem.fetchFailed'))
    }
  } catch (error) {
    console.error('Fetch fee item list failed:', error)
    ElMessage.error(t('systemMgmt.feeItem.fetchFailed'))
  } finally {
    loading.value = false
  }
}

// 生命周期
onMounted(() => {
  fetchList()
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
  margin-bottom: var(--space-lg);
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

.page-actions {
  display: flex;
  gap: var(--space-sm);
}

.search-card {
  margin-bottom: var(--space-md);
}

.table-card {
  :deep(.el-card__body) {
    padding: 0;
  }
}

.table-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: var(--space-md) var(--space-lg);
  border-bottom: 1px solid var(--border-light);
}

.table-title {
  font-size: var(--font-size-base);
  font-weight: var(--font-weight-medium);
  color: var(--text-primary);
  margin: 0;
}

.data-table {
  :deep(.el-table__header-wrapper) {
    .el-table__header {
      background-color: var(--bg-page);
    }
  }
}

.pagination-wrapper {
  padding: var(--space-md) var(--space-lg);
  display: flex;
  justify-content: flex-end;
  border-top: 1px solid var(--border-light);
}

.op-cell {
  display: inline-flex;
  align-items: center;
  gap: 2px;
}

.op-more {
  padding: 2px 4px !important;
}
</style>
