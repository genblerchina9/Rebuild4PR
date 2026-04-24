<template>
  <div class="page-container">
    <!-- 搜索条件 -->
    <el-form :model="queryParams" ref="queryFormRef" :inline="true" v-show="showSearch" label-width="80px">
      <el-form-item :label="t('operation.utility.meter.meterType')" prop="meterType">
        <el-select v-model="queryParams.meterType" :placeholder="t('common.all')" clearable style="width: 120px">
          <el-option :label="t('operation.utility.meter.typeWater')" value="WATER" />
          <el-option :label="t('operation.utility.meter.typeElectric')" value="ELECTRIC" />
          <el-option :label="t('operation.utility.meter.typeGas')" value="GAS" />
        </el-select>
      </el-form-item>
      <el-form-item :label="t('operation.utility.meter.meterUsage')" prop="meterUsage">
        <el-select v-model="queryParams.meterUsage" :placeholder="t('common.all')" clearable style="width: 120px">
          <el-option :label="t('operation.utility.meter.usagePrivate')" value="PRIVATE" />
          <el-option :label="t('operation.utility.meter.usagePublic')" value="PUBLIC" />
        </el-select>
      </el-form-item>
      <el-form-item :label="t('operation.utility.meter.status')" prop="status">
        <el-select v-model="queryParams.status" :placeholder="t('common.all')" clearable style="width: 120px">
          <el-option :label="t('operation.utility.meter.statusActive')" value="ACTIVE" />
          <el-option :label="t('operation.utility.meter.statusInactive')" value="INACTIVE" />
          <el-option :label="t('operation.utility.meter.statusScrapped')" value="SCRAPPED" />
        </el-select>
      </el-form-item>
      <el-form-item :label="t('operation.utility.meter.keyword')" prop="keyword">
        <el-input v-model="queryParams.keyword" :placeholder="t('operation.utility.meter.keywordPlaceholder')" clearable @keyup.enter="handleQuery" />
      </el-form-item>
      <el-form-item>
        <el-button type="primary" @click="handleQuery"><Search class="el-icon--left" />{{ t('common.search') }}</el-button>
        <el-button @click="resetQuery"><RefreshCw class="el-icon--left" />{{ t('common.reset') }}</el-button>
      </el-form-item>
    </el-form>

    <!-- 操作按钮 -->
    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5">
        <el-button type="primary" plain v-hasPermi="['utility:meter:add']" @click="handleAdd">
          <Plus class="el-icon--left" />{{ t('operation.utility.meter.addMeter') }}
        </el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button plain @click="showSearch = !showSearch">
          <Search class="el-icon--left" />{{ showSearch ? t('common.hideSearch') : t('common.showSearch') }}
        </el-button>
      </el-col>
    </el-row>

    <!-- 数据表格 -->
    <el-table v-loading="loading" :data="meterList" border stripe>
      <el-table-column :label="t('operation.utility.meter.meterCode')" prop="meterCode" min-width="130" />
      <el-table-column :label="t('operation.utility.meter.meterName')" prop="meterName" min-width="140" />
      <el-table-column :label="t('operation.utility.meter.meterType')" prop="meterType" width="90" align="center">
        <template #default="{ row }">
          <el-tag :type="meterTypeTag(row.meterType)" size="small">{{ meterTypeLabel(row.meterType) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column :label="t('operation.utility.meter.meterUsage')" prop="meterUsage" width="90" align="center">
        <template #default="{ row }">
          <el-tag :type="row.meterUsage === 'PUBLIC' ? 'warning' : 'info'" size="small">
            {{ row.meterUsage === 'PUBLIC' ? t('operation.utility.meter.usagePublic') : t('operation.utility.meter.usagePrivate') }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column :label="t('operation.utility.meter.shop')" prop="shopName" min-width="120" show-overflow-tooltip />
      <el-table-column :label="t('operation.utility.meter.merchant')" prop="merchantName" min-width="130" show-overflow-tooltip />
      <el-table-column :label="t('operation.utility.meter.building')" prop="buildingName" width="100" show-overflow-tooltip />
      <el-table-column :label="t('operation.utility.meter.floor')" prop="floorName" width="80" />
      <el-table-column :label="t('operation.utility.meter.multiplier')" prop="multiplier" width="70" align="center" />
      <el-table-column :label="t('operation.utility.meter.lastReading')" prop="lastReading" width="100" align="right">
        <template #default="{ row }">{{ row.lastReading != null ? row.lastReading : '-' }}</template>
      </el-table-column>
      <el-table-column :label="t('operation.utility.meter.lastReadingMonth')" prop="lastReadingMonth" width="100" align="center" />
      <el-table-column :label="t('operation.utility.meter.status')" prop="status" width="80" align="center">
        <template #default="{ row }">
          <el-tag :type="statusTag(row.status)" size="small">{{ statusLabel(row.status) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column :label="t('common.operation')" width="200" fixed="right" align="center">
        <template #default="{ row }">
          <el-button link type="primary" v-hasPermi="['utility:meter:edit']" @click="handleEdit(row)" :disabled="row.status === 'SCRAPPED'">
            {{ t('common.edit') }}
          </el-button>
          <el-button link type="warning" v-hasPermi="['utility:meter:edit']" @click="handleReplace(row)" :disabled="row.status === 'SCRAPPED'">
            {{ t('operation.utility.meter.replaceMeter') }}
          </el-button>
          <el-button link type="danger" v-hasPermi="['utility:meter:remove']" @click="handleDelete(row)" :disabled="row.status === 'SCRAPPED'">
            {{ t('common.delete') }}
          </el-button>
        </template>
      </el-table-column>
    </el-table>

    <!-- 分页 -->
    <el-pagination
      v-model:current-page="queryParams.pageNum"
      v-model:page-size="queryParams.pageSize"
      :page-sizes="[20, 50, 100]"
      :total="total"
      layout="total, sizes, prev, pager, next, jumper"
      @size-change="handleQuery"
      @current-change="handleQuery"
      class="mt12"
    />

    <!-- 新增/编辑对话框 -->
    <el-dialog
      v-model="formVisible"
      :title="formMode === 'add' ? t('operation.utility.meter.addMeter') : t('operation.utility.meter.editMeter')"
      width="650px"
      destroy-on-close
    >
      <el-form ref="formRef" :model="formData" :rules="formRules" label-width="100px">
        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item :label="t('operation.utility.meter.meterCode')" prop="meterCode">
              <el-input v-model="formData.meterCode" :placeholder="t('operation.utility.meter.meterCodePlaceholder')" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item :label="t('operation.utility.meter.meterName')" prop="meterName">
              <el-input v-model="formData.meterName" :placeholder="t('operation.utility.meter.meterNamePlaceholder')" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item :label="t('operation.utility.meter.meterType')" prop="meterType">
              <el-select v-model="formData.meterType" :placeholder="t('operation.utility.meter.meterTypePlaceholder')" :teleported="false" style="width: 100%">
                <el-option :label="t('operation.utility.meter.typeWater')" value="WATER" />
                <el-option :label="t('operation.utility.meter.typeElectric')" value="ELECTRIC" />
                <el-option :label="t('operation.utility.meter.typeGas')" value="GAS" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item :label="t('operation.utility.meter.meterUsage')" prop="meterUsage">
              <el-select v-model="formData.meterUsage" :placeholder="t('operation.utility.meter.meterUsagePlaceholder')" :teleported="false" style="width: 100%" @change="onUsageChange">
                <el-option :label="t('operation.utility.meter.usagePrivate')" value="PRIVATE" />
                <el-option :label="t('operation.utility.meter.usagePublic')" value="PUBLIC" />
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item :label="t('operation.utility.meter.building')" prop="buildingId">
              <el-select v-model="formData.buildingId" :placeholder="t('operation.utility.meter.buildingPlaceholder')" :teleported="false" style="width: 100%" clearable filterable @change="onBuildingChange">
                <el-option v-for="b in buildingList" :key="b.id" :label="b.buildingName" :value="b.id" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item :label="t('operation.utility.meter.floor')" prop="floorId">
              <el-select v-model="formData.floorId" :placeholder="t('operation.utility.meter.floorPlaceholder')" :teleported="false" style="width: 100%" clearable filterable>
                <el-option v-for="f in filteredFloors" :key="f.id" :label="f.floorName" :value="f.id" />
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item v-if="formData.meterUsage === 'PRIVATE'" :label="t('operation.utility.meter.shop')" prop="shopId">
          <el-select v-model="formData.shopId" :placeholder="t('operation.utility.meter.shopPlaceholder')" :teleported="false" style="width: 100%" clearable filterable>
            <el-option v-for="s in filteredShops" :key="s.id" :label="s.shopCode + ' - ' + s.shopName" :value="s.id" />
          </el-select>
        </el-form-item>
        <el-row :gutter="16">
          <el-col :span="8">
            <el-form-item :label="t('operation.utility.meter.multiplier')" prop="multiplier">
              <el-input-number v-model="formData.multiplier" :min="1" :max="9999" :precision="0" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item :label="t('operation.utility.meter.initialReading')" prop="initialReading">
              <el-input-number v-model="formData.initialReading" :min="0" :precision="2" controls-position="right" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item :label="t('operation.utility.meter.unit')" prop="unit">
              <el-input v-model="formData.unit" :placeholder="t('operation.utility.meter.unitPlaceholder')" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="16" v-if="formData.meterUsage === 'PUBLIC'">
          <el-col :span="12">
            <el-form-item :label="t('operation.utility.meter.shareMethod')" prop="shareMethod">
              <el-select v-model="formData.shareMethod" :placeholder="t('operation.utility.meter.shareMethodPlaceholder')" :teleported="false" style="width: 100%">
                <el-option :label="t('operation.utility.meter.shareByArea')" value="BY_AREA" />
                <el-option :label="t('operation.utility.meter.shareByUsage')" value="BY_USAGE" />
                <el-option :label="t('operation.utility.meter.shareEqual')" value="EQUAL" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item :label="t('operation.utility.meter.shareScope')" prop="shareScope">
              <el-input v-model="formData.shareScope" :placeholder="t('operation.utility.meter.shareScopePlaceholder')" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item :label="t('operation.utility.meter.installDate')" prop="installDate">
          <el-date-picker v-model="formData.installDate" type="date" value-format="YYYY-MM-DD" :placeholder="t('operation.utility.meter.installDatePlaceholder')" :teleported="false" style="width: 100%" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="formVisible = false">{{ t('common.cancel') }}</el-button>
        <el-button type="primary" :loading="submitLoading" @click="handleSubmitForm">{{ t('common.confirm') }}</el-button>
      </template>
    </el-dialog>

    <!-- 换表对话框 -->
    <el-dialog v-model="replaceVisible" :title="t('operation.utility.meter.replaceTitle')" width="500px" destroy-on-close>
      <el-form ref="replaceFormRef" :model="replaceData" :rules="replaceRules" label-width="120px">
        <el-form-item :label="t('operation.utility.meter.meterCode')">
          <el-input :model-value="replaceData.oldMeterCode" disabled />
        </el-form-item>
        <el-form-item :label="t('operation.utility.meter.finalReading')" prop="finalReading">
          <el-input-number v-model="replaceData.finalReading" :min="0" :precision="2" controls-position="right" style="width: 100%" :placeholder="t('operation.utility.meter.finalReadingPlaceholder')" />
        </el-form-item>
        <el-form-item :label="t('operation.utility.meter.newMeterCode')" prop="newMeterCode">
          <el-input v-model="replaceData.newMeterCode" :placeholder="t('operation.utility.meter.newMeterCodePlaceholder')" />
        </el-form-item>
        <el-form-item :label="t('operation.utility.meter.newInitialReading')" prop="newInitialReading">
          <el-input-number v-model="replaceData.newInitialReading" :min="0" :precision="2" controls-position="right" style="width: 100%" :placeholder="t('operation.utility.meter.newInitialReadingPlaceholder')" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="replaceVisible = false">{{ t('common.cancel') }}</el-button>
        <el-button type="primary" :loading="submitLoading" @click="handleSubmitReplace">{{ t('common.confirm') }}</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { useI18n } from 'vue-i18n'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getMeterPage, createMeter, updateMeter, deleteMeter, replaceMeter } from '@/api/operation/utilityMeter'
import { getBuildingList } from '@/api/asset/building'
import { getFloorList } from '@/api/asset/floor'
import { getShopList } from '@/api/asset/shop'

const { t } = useI18n()

// 查询参数
const queryParams = reactive({
  pageNum: 1,
  pageSize: 20,
  meterType: '',
  meterUsage: '',
  status: '',
  keyword: '',
})
const showSearch = ref(true)
const loading = ref(false)
const meterList = ref([])
const total = ref(0)

// 表单
const formVisible = ref(false)
const formMode = ref('add')
const formRef = ref(null)
const submitLoading = ref(false)
const formData = reactive({
  id: null,
  meterCode: '',
  meterName: '',
  meterType: '',
  meterUsage: 'PRIVATE',
  shopId: null,
  buildingId: null,
  floorId: null,
  multiplier: 1,
  initialReading: 0,
  unit: '',
  shareMethod: 'BY_AREA',
  shareScope: '',
  installDate: '',
})

const formRules = computed(() => ({
  meterCode: [{ required: true, message: t('operation.utility.meter.meterCodeRequired'), trigger: 'blur' }],
  meterName: [{ required: true, message: t('operation.utility.meter.meterNameRequired'), trigger: 'blur' }],
  meterType: [{ required: true, message: t('operation.utility.meter.meterTypeRequired'), trigger: 'change' }],
  meterUsage: [{ required: true, message: t('operation.utility.meter.meterUsageRequired'), trigger: 'change' }],
  shopId: formData.meterUsage === 'PRIVATE' ? [{ required: true, message: t('operation.utility.meter.shopRequired'), trigger: 'change' }] : [],
}))

// 换表
const replaceVisible = ref(false)
const replaceFormRef = ref(null)
const replaceData = reactive({
  meterId: null,
  oldMeterCode: '',
  finalReading: 0,
  newMeterCode: '',
  newInitialReading: 0,
})
const replaceRules = {
  finalReading: [{ required: true, message: t('operation.utility.meter.finalReadingPlaceholder'), trigger: 'blur' }],
  newMeterCode: [{ required: true, message: t('operation.utility.meter.meterCodeRequired'), trigger: 'blur' }],
}

// 下拉数据
const buildingList = ref([])
const floorList = ref([])
const shopList = ref([])

const filteredFloors = computed(() => {
  if (!formData.buildingId) return floorList.value
  return floorList.value.filter(f => String(f.buildingId) === String(formData.buildingId))
})
const filteredShops = computed(() => {
  if (formData.floorId) return shopList.value.filter(s => String(s.floorId) === String(formData.floorId))
  if (formData.buildingId) return shopList.value.filter(s => String(s.buildingId) === String(formData.buildingId))
  return shopList.value
})

// 辅助
function meterTypeLabel(type) {
  const map = { WATER: t('operation.utility.meter.typeWater'), ELECTRIC: t('operation.utility.meter.typeElectric'), GAS: t('operation.utility.meter.typeGas') }
  return map[type] || type
}
function meterTypeTag(type) {
  const map = { WATER: 'primary', ELECTRIC: 'warning', GAS: 'danger' }
  return map[type] || 'info'
}
function statusLabel(status) {
  const map = { ACTIVE: t('operation.utility.meter.statusActive'), INACTIVE: t('operation.utility.meter.statusInactive'), SCRAPPED: t('operation.utility.meter.statusScrapped') }
  return map[status] || status
}
function statusTag(status) {
  const map = { ACTIVE: 'success', INACTIVE: 'info', SCRAPPED: 'danger' }
  return map[status] || 'info'
}

// 数据加载
async function loadData() {
  loading.value = true
  try {
    const res = await getMeterPage(queryParams)
    meterList.value = res.data?.records || []
    total.value = res.data?.total || 0
  } finally {
    loading.value = false
  }
}
async function loadDropdowns() {
  try {
    const [bRes, fRes, sRes] = await Promise.all([getBuildingList(), getFloorList(), getShopList()])
    buildingList.value = bRes.data || []
    floorList.value = fRes.data || []
    shopList.value = sRes.data || []
  } catch (e) {
    console.warn('加载下拉数据失败', e)
  }
}
function handleQuery() { queryParams.pageNum = 1; loadData() }
function resetQuery() {
  queryParams.meterType = ''; queryParams.meterUsage = ''; queryParams.status = ''; queryParams.keyword = ''
  handleQuery()
}

// 新增
function handleAdd() {
  formMode.value = 'add'
  Object.assign(formData, { id: null, meterCode: '', meterName: '', meterType: '', meterUsage: 'PRIVATE', shopId: null, buildingId: null, floorId: null, multiplier: 1, initialReading: 0, unit: '', shareMethod: 'BY_AREA', shareScope: '', installDate: '' })
  formVisible.value = true
}
// 编辑
function handleEdit(row) {
  formMode.value = 'edit'
  Object.assign(formData, {
    id: row.id, meterCode: row.meterCode, meterName: row.meterName, meterType: row.meterType, meterUsage: row.meterUsage,
    shopId: row.shopId, buildingId: row.buildingId, floorId: row.floorId, multiplier: row.multiplier || 1,
    initialReading: row.initialReading || 0, unit: row.unit, shareMethod: row.shareMethod || 'BY_AREA',
    shareScope: row.shareScope || '', installDate: row.installDate || '',
  })
  formVisible.value = true
}
function onUsageChange() {
  if (formData.meterUsage === 'PUBLIC') formData.shopId = null
}
function onBuildingChange() {
  formData.floorId = null
  formData.shopId = null
}

async function handleSubmitForm() {
  await formRef.value?.validate()
  submitLoading.value = true
  try {
    if (formMode.value === 'add') {
      await createMeter(formData)
      ElMessage.success(t('operation.utility.meter.createSuccess'))
    } else {
      await updateMeter(formData)
      ElMessage.success(t('operation.utility.meter.updateSuccess'))
    }
    formVisible.value = false
    loadData()
  } finally {
    submitLoading.value = false
  }
}

// 删除
function handleDelete(row) {
  ElMessageBox.confirm(t('operation.utility.meter.deleteConfirm'), t('common.warning'), { type: 'warning' })
    .then(() => deleteMeter(row.id))
    .then(() => { ElMessage.success(t('operation.utility.meter.deleteSuccess')); loadData() })
    .catch(() => {})
}

// 换表
function handleReplace(row) {
  Object.assign(replaceData, { meterId: row.id, oldMeterCode: row.meterCode, finalReading: row.lastReading || 0, newMeterCode: '', newInitialReading: 0 })
  replaceVisible.value = true
}
async function handleSubmitReplace() {
  await replaceFormRef.value?.validate()
  await ElMessageBox.confirm(t('operation.utility.meter.replaceConfirm'), t('common.warning'), { type: 'warning' })
  submitLoading.value = true
  try {
    await replaceMeter(replaceData.meterId, {
      finalReading: replaceData.finalReading,
      newMeterCode: replaceData.newMeterCode,
      newInitialReading: replaceData.newInitialReading,
    })
    ElMessage.success(t('operation.utility.meter.replaceSuccess'))
    replaceVisible.value = false
    loadData()
  } finally {
    submitLoading.value = false
  }
}

onMounted(() => {
  loadData()
  loadDropdowns()
})
</script>

<style lang="scss" scoped>
.mt12 { margin-top: 12px; }
</style>
