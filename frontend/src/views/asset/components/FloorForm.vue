<template>
  <el-dialog
    :title="dialogTitle"
    v-model="dialogVisible"
    width="700px"
    :close-on-click-modal="false"
    @close="handleClose"
  >
    <el-form
      ref="formRef"
      :model="formData"
      :rules="formRules"
      label-width="100px"
    >
      <!-- 编辑模式：单个楼层编辑 -->
      <template v-if="mode === 'edit'">
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item :label="t('asset.floor.name')" prop="floorName">
              <el-input v-model="formData.floorName" :placeholder="t('asset.floor.namePlaceholder')" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item :label="t('asset.floor.code')">
              <el-input :value="formData.floorCode" disabled />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item :label="t('asset.floor.floorNumber')" prop="floorNumber">
              <el-input v-model="formData.floorNumber" :placeholder="t('asset.floor.floorNumberPlaceholder')" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item :label="t('common.sort')" prop="sortOrder">
              <el-input v-model="formData.sortOrder" :placeholder="t('asset.floor.sortOrderPlaceholder')" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item :label="t('asset.floor.totalArea')" prop="totalArea">
              <el-input v-model="formData.totalArea" :placeholder="t('asset.floor.totalAreaPlaceholder')" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item :label="t('asset.floor.rentableArea')" prop="rentableArea">
              <el-input v-model="formData.rentableArea" :placeholder="t('asset.floor.rentableAreaPlaceholder')" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item :label="t('asset.floor.mainBusinessType')" prop="mainBusinessType">
              <el-select v-model="formData.mainBusinessType" :placeholder="t('asset.floor.businessTypePlaceholder')" style="width: 100%" :teleported="false">
                <el-option :label="t('asset.floor.businessRetail')" value="RETAIL" />
                <el-option :label="t('asset.floor.businessFood')" value="FOOD" />
                <el-option :label="t('asset.floor.businessEntertainment')" value="ENTERTAINMENT" />
                <el-option :label="t('asset.floor.businessService')" value="SERVICE" />
                <el-option :label="t('asset.floor.businessMixed')" value="MIXED" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item :label="t('common.status')" prop="status">
              <el-radio-group v-model="formData.status">
                <el-radio :value="1">{{ t('asset.floor.statusEnabled') }}</el-radio>
                <el-radio :value="0">{{ t('asset.floor.statusDisabled') }}</el-radio>
              </el-radio-group>
            </el-form-item>
          </el-col>
        </el-row>
        <el-row>
          <el-col :span="24">
            <el-form-item :label="t('common.remark')" prop="remark">
              <el-input v-model="formData.remark" type="textarea" :rows="2" :placeholder="t('asset.form.remarkPlaceholder')" />
            </el-form-item>
          </el-col>
        </el-row>
      </template>

      <!-- 新增模式：支持单个或批量创建 -->
      <template v-else>
        <el-row :gutter="20">
          <el-col :span="24">
            <el-form-item :label="t('asset.floor.floorRange')" prop="floorRange">
              <div class="floor-range-inputs">
                <span>{{ t('asset.floor.from') }}</span>
                <el-input v-model="formData.floorNumberStart" :placeholder="t('asset.floor.fromPlaceholder')" style="width: 100px" />
                <span style="margin: 0 10px">{{ t('asset.floor.to') }}</span>
                <el-input v-model="formData.floorNumberEnd" :placeholder="t('asset.floor.toPlaceholder')" style="width: 100px" />
                <span class="floor-range-hint" v-if="floorCount > 1">
                  ({{ t('asset.floor.willCreate') }} {{ floorCount }} {{ t('asset.floor.layers') }})
                </span>
                <span class="floor-range-hint" v-else-if="floorCount === 1">
                  ({{ t('asset.floor.willCreate') }} 1 {{ t('asset.floor.layer') }})
                </span>
              </div>
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item :label="t('asset.floor.namePrefix')">
              <el-input v-model="formData.floorNamePrefix" :placeholder="t('asset.floor.namePrefixPlaceholder')" clearable />
              <div class="form-hint">{{ t('asset.floor.namePrefixHint') }}</div>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item :label="t('asset.floor.code')">
              <el-input :value="t('asset.floor.codeAutoGeneratedTip')" disabled />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item :label="t('asset.floor.totalArea')" prop="totalArea">
              <el-input v-model="formData.totalArea" :placeholder="t('asset.floor.totalAreaPlaceholder')" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item :label="t('asset.floor.rentableArea')" prop="rentableArea">
              <el-input v-model="formData.rentableArea" :placeholder="t('asset.floor.rentableAreaPlaceholder')" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item :label="t('asset.floor.mainBusinessType')" prop="mainBusinessType">
              <el-select v-model="formData.mainBusinessType" :placeholder="t('asset.floor.businessTypePlaceholder')" style="width: 100%" :teleported="false">
                <el-option :label="t('asset.floor.businessRetail')" value="RETAIL" />
                <el-option :label="t('asset.floor.businessFood')" value="FOOD" />
                <el-option :label="t('asset.floor.businessEntertainment')" value="ENTERTAINMENT" />
                <el-option :label="t('asset.floor.businessService')" value="SERVICE" />
                <el-option :label="t('asset.floor.businessMixed')" value="MIXED" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item :label="t('common.status')" prop="status">
              <el-radio-group v-model="formData.status">
                <el-radio :value="1">{{ t('asset.floor.statusEnabled') }}</el-radio>
                <el-radio :value="0">{{ t('asset.floor.statusDisabled') }}</el-radio>
              </el-radio-group>
            </el-form-item>
          </el-col>
        </el-row>
        <el-row>
          <el-col :span="24">
            <el-form-item :label="t('common.remark')" prop="remark">
              <el-input v-model="formData.remark" type="textarea" :rows="2" :placeholder="t('asset.form.remarkPlaceholder')" />
            </el-form-item>
          </el-col>
        </el-row>
      </template>
    </el-form>
    <template #footer>
      <el-button @click="handleClose">{{ t('common.cancel') }}</el-button>
      <el-button type="primary" :loading="submitLoading" @click="handleSubmit">{{ t('common.confirm') }}</el-button>
    </template>
  </el-dialog>
</template>

<script setup name="FloorForm">
import { ref, computed, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getFloorById, createFloor, updateFloor, checkFloorNumberExists } from '@/api/asset/floor'

const { t } = useI18n()

const emit = defineEmits(['success'])

const formRef = ref(null)
const dialogVisible = ref(false)
const submitLoading = ref(false)
const floorId = ref(null)
const buildingId = ref(null)
const existingFloorNumbers = ref([]) // 记录该建筑物下已存在的楼层号

const dialogTitle = computed(() => floorId.value ? t('asset.floor.editTitle') : t('asset.floor.addTitle'))
const mode = computed(() => floorId.value ? 'edit' : 'add')

// 计算将创建的楼层数量（跳过0）
const floorCount = computed(() => {
  if (mode.value === 'edit') return 1
  const start = formData.value.floorNumberStart ?? 1
  const end = formData.value.floorNumberEnd ?? 1
  // 统计非0的楼层数量
  let count = 0
  if (start <= end) {
    for (let i = start; i <= end; i++) {
      if (i !== 0) count++
    }
  } else {
    for (let i = start; i >= end; i--) {
      if (i !== 0) count++
    }
  }
  return count
})

const formData = ref({
  buildingId: null,
  floorName: '',
  floorNamePrefix: '', // 名称前缀（批量模式）
  floorCode: '',
  floorNumber: 1,
  floorNumberStart: 1,  // 起始楼层号（批量模式）
  floorNumberEnd: 1,    // 结束楼层号（批量模式）
  totalArea: null,
  rentableArea: null,
  mainBusinessType: '',
  sortOrder: 0,
  status: 1,
  remark: ''
})

const formRules = computed(() => {
  if (mode.value === 'edit') {
    return {
      floorName: [
        { required: true, message: t('asset.floor.nameRequired'), trigger: 'blur' }
      ],
      floorNumber: [
        { required: true, message: t('asset.floor.floorNumberRequired'), trigger: 'blur' }
      ],
      totalArea: [
        { required: true, message: t('asset.floor.totalAreaRequired'), trigger: 'blur' }
      ],
      rentableArea: [
        { required: true, message: t('asset.floor.rentableAreaRequired'), trigger: 'blur' }
      ]
    }
  } else {
    return {
      totalArea: [
        { required: true, message: t('asset.floor.totalAreaRequired'), trigger: 'blur' }
      ],
      rentableArea: [
        { required: true, message: t('asset.floor.rentableAreaRequired'), trigger: 'blur' }
      ]
    }
  }
})

// 生成楼层号数组（从start到end，包含两端，跳过0）
function generateFloorNumbers(start, end) {
  const numbers = []
  if (start <= end) {
    for (let i = start; i <= end; i++) {
      if (i !== 0) numbers.push(i)
    }
  } else {
    for (let i = start; i >= end; i--) {
      if (i !== 0) numbers.push(i)
    }
  }
  return numbers
}

// 生成楼层名称
// 命名规则：B2F, B1F, 1F, 2F（地下楼层用B前缀，地上用数字，无0层）
function generateFloorName(prefix, floorNumber) {
  let baseName
  if (floorNumber < 0) {
    baseName = `B${Math.abs(floorNumber)}F`
  } else {
    baseName = `${floorNumber}F`
  }

  if (prefix && prefix.trim()) {
    // 有前缀时：前缀+基础名称
    return `${prefix.trim()}${baseName}`
  }
  return baseName
}

// 监听建筑面积变化，自动填充可租面积（新增模式）
watch(() => formData.value.totalArea, (newVal) => {
  if (mode.value === 'add' && newVal != null) {
    formData.value.rentableArea = newVal
  }
})

// 检查哪些楼层号已存在
async function checkExistingFloors(buildingId, floorNumbers) {
  const existing = []
  for (const num of floorNumbers) {
    try {
      // API返回true表示楼层号可用（不存在），返回false表示已存在
      const isAvailable = await checkFloorNumberExists(buildingId, num)
      if (!isAvailable) {
        existing.push(num)
      }
    } catch (e) {
      console.error('检查楼层号失败:', e)
    }
  }
  return existing
}

// 打开对话框
async function open(id, buildId) {
  floorId.value = id
  buildingId.value = buildId
  dialogVisible.value = true

  if (id) {
    // 编辑模式
    loadFloorData(id)
  } else {
    // 新增模式
    resetForm()
    formData.value.buildingId = buildId
    // 预填起始和结束楼层号
    formData.value.floorNumberStart = 1
    formData.value.floorNumberEnd = 1
  }
}

// 加载楼层数据
function loadFloorData(id) {
  getFloorById(id).then(response => {
    formData.value = response.data
    buildingId.value = response.data.buildingId
  })
}

// 重置表单
function resetForm() {
  formData.value = {
    buildingId: buildingId.value,
    floorName: '',
    floorNamePrefix: '',
    floorCode: '',
    floorNumber: 1,
    floorNumberStart: 1,
    floorNumberEnd: 1,
    totalArea: null,
    rentableArea: null,
    mainBusinessType: '',
    sortOrder: 0,
    status: 1,
    remark: ''
  }
  formRef.value?.clearValidate()
}

// 关闭对话框
function handleClose() {
  dialogVisible.value = false
  resetForm()
}

// 提交表单
async function handleSubmit() {
  try {
    await formRef.value?.validate()
    submitLoading.value = true

    if (mode.value === 'edit') {
      // 编辑单个楼层
      await updateFloor(formData.value)
      ElMessage.success(t('common.editSuccess'))
      emit('success')
      handleClose()
    } else {
      // 批量创建楼层
      const floorNumbers = generateFloorNumbers(
        formData.value.floorNumberStart,
        formData.value.floorNumberEnd
      )

      // 检查已存在的楼层号
      const existingFloors = await checkExistingFloors(buildingId.value, floorNumbers)

      if (existingFloors.length > 0) {
        // 询问用户是跳过还是终止
        const action = await ElMessageBox.confirm(
          t('asset.floor.existingFloorsConfirm', {
            floors: existingFloors.join(', '),
            count: existingFloors.length
          }),
          t('common.warning'),
          {
            confirmButtonText: t('asset.floor.skipAndContinue'),
            cancelButtonText: t('common.cancel'),
            type: 'warning'
          }
        ).catch(() => 'cancel')

        if (action === 'cancel') {
          submitLoading.value = false
          return
        }

        // 过滤掉已存在的楼层号
        const toCreate = floorNumbers.filter(n => !existingFloors.includes(n))
        if (toCreate.length === 0) {
          ElMessage.warning(t('asset.floor.allFloorsExist'))
          submitLoading.value = false
          return
        }

        // 批量创建
        let successCount = 0
        let failCount = 0
        for (const floorNum of toCreate) {
          const floorData = {
            buildingId: buildingId.value,
            floorNumber: floorNum,
            floorName: generateFloorName(formData.value.floorNamePrefix, floorNum),
            totalArea: formData.value.totalArea,
            rentableArea: formData.value.rentableArea,
            mainBusinessType: formData.value.mainBusinessType,
            sortOrder: Math.abs(floorNum) * 10,
            status: formData.value.status,
            remark: formData.value.remark
          }
          try {
            await createFloor(floorData)
            successCount++
          } catch (e) {
            failCount++
            console.error(`创建楼层 ${floorNum} 失败:`, e)
          }
        }

        if (failCount === 0) {
          ElMessage.success(t('asset.floor.batchCreateSuccess', { count: successCount }))
        } else {
          ElMessage.warning(t('asset.floor.batchCreatePartialSuccess', { success: successCount, fail: failCount }))
        }
        emit('success')
        handleClose()
      } else {
        // 没有已存在的楼层，直接批量创建
        let successCount = 0
        let failCount = 0
        for (const floorNum of floorNumbers) {
          const floorData = {
            buildingId: buildingId.value,
            floorNumber: floorNum,
            floorName: generateFloorName(formData.value.floorNamePrefix, floorNum),
            totalArea: formData.value.totalArea,
            rentableArea: formData.value.rentableArea,
            mainBusinessType: formData.value.mainBusinessType,
            sortOrder: Math.abs(floorNum) * 10,
            status: formData.value.status,
            remark: formData.value.remark
          }
          try {
            await createFloor(floorData)
            successCount++
          } catch (e) {
            failCount++
            console.error(`创建楼层 ${floorNum} 失败:`, e)
          }
        }

        if (failCount === 0) {
          ElMessage.success(t('asset.floor.batchCreateSuccess', { count: successCount }))
        } else {
          ElMessage.warning(t('asset.floor.batchCreatePartialSuccess', { success: successCount, fail: failCount }))
        }
        emit('success')
        handleClose()
      }
    }
  } catch (error) {
    if (error !== false) {
      console.error('提交失败:', error)
      ElMessage.error(error.message || t('common.operationFailed'))
    }
  } finally {
    submitLoading.value = false
  }
}

// 暴露方法
defineExpose({
  open
})
</script>

<style lang="scss" scoped>
.floor-range-inputs {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 4px;
}

.floor-range-hint {
  margin-left: 8px;
  font-size: 12px;
  color: var(--text-secondary, #909399);
}

.form-hint {
  font-size: 12px;
  color: var(--text-secondary, #909399);
  line-height: 1.4;
  margin-top: 4px;
}
</style>
