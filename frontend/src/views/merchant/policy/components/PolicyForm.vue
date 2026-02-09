<template>
  <el-dialog
    :title="isEdit ? '修改招商政策' : '新增招商政策'"
    v-model="visible"
    width="1000px"
    top="4vh"
    append-to-body
    @close="handleClose"
    class="policy-dialog"
  >
    <el-scrollbar max-height="78vh">
      <el-form ref="formRef" :model="form" label-width="90px" :disabled="loading" class="compact-form">
        <!-- 核心信息 -->
        <div class="section-block">
          <div class="section-title">核心信息</div>
          <el-row :gutter="16">
            <el-col :span="8">
              <el-form-item label="所属项目" prop="orgId" :rules="[{ required: true, message: '请选择所属项目', trigger: 'change' }]">
                <el-select v-model="form.orgId" placeholder="请选择项目" filterable :teleported="false" style="width: 100%">
                  <el-option v-for="org in orgList" :key="org.id" :label="org.orgName" :value="org.id" />
                </el-select>
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item label="年度" prop="year" :rules="[{ required: true, message: '请选择年度', trigger: 'change' }]">
                <el-date-picker v-model="yearProxy" type="year" placeholder="请选择年度" value-format="YYYY" :teleported="false" style="width: 100%" />
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item label="政策名称" prop="policyName" :rules="[{ required: true, message: '请输入政策名称', trigger: 'blur' }]">
                <el-input v-model="form.policyName" placeholder="如：餐饮铺位V202601" clearable />
              </el-form-item>
            </el-col>
          </el-row>
          <el-row :gutter="16">
            <el-col :span="8">
              <el-form-item label="政策类型" prop="policyType">
                <el-select v-model="form.policyType" placeholder="请选择" :teleported="false" style="width: 100%">
                  <el-option label="租金策略" value="RENT" />
                  <el-option label="促销策略" value="PROMOTION" />
                  <el-option label="其他" value="OTHER" />
                </el-select>
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item label="生效日期" prop="effectiveDate">
                <el-date-picker v-model="form.effectiveDate" type="date" value-format="YYYY-MM-DD" placeholder="请选择" :teleported="false" style="width: 100%" />
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item label="失效日期" prop="expiryDate">
                <el-date-picker v-model="form.expiryDate" type="date" value-format="YYYY-MM-DD" placeholder="请选择" :teleported="false" style="width: 100%" />
              </el-form-item>
            </el-col>
          </el-row>
          <el-row :gutter="16">
            <el-col :span="8">
              <el-form-item label="状态" prop="status">
                <el-select v-model="form.status" :teleported="false" style="width: 100%">
                  <el-option label="启用" :value="1" />
                  <el-option label="停用" :value="0" />
                </el-select>
              </el-form-item>
            </el-col>
            <el-col :span="16">
              <el-form-item label="备注" prop="remark">
                <el-input v-model="form.remark" placeholder="请输入备注" clearable />
              </el-form-item>
            </el-col>
          </el-row>
        </div>

        <!-- 租金策略 -->
        <div class="section-block">
          <div class="section-title">租金策略</div>
          <el-row :gutter="16">
            <el-col :span="8">
              <el-form-item label="计租方式" prop="rentCalculation">
                <el-select v-model="form.rentCalculation" placeholder="请选择" clearable :teleported="false" style="width: 100%">
                  <el-option label="固定租金" value="FIXED" />
                  <el-option label="扣点" value="COMMISSION" />
                  <el-option label="保底取高" value="GUARANTEED_HIGHER" />
                  <el-option label="固定+超额" value="FIXED_PLUS_EXCESS" />
                </el-select>
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item label="标准租金" prop="standardRent">
                <el-input-number v-model="form.standardRent" :min="0" :precision="2" :controls="false" placeholder="0.00" style="width: 100%" />
                <span class="field-unit">元/㎡/月</span>
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item label="物业费" prop="managementFee">
                <el-input-number v-model="form.managementFee" :min="0" :precision="2" :controls="false" placeholder="0.00" style="width: 100%" />
                <span class="field-unit">元/㎡/月</span>
              </el-form-item>
            </el-col>
          </el-row>
          <el-row :gutter="16">
            <el-col :span="8">
              <el-form-item label="最低租金" prop="minRent">
                <el-input-number v-model="form.minRent" :min="0" :precision="2" :controls="false" placeholder="0.00" style="width: 100%" />
                <span class="field-unit">元/㎡/月</span>
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item label="最高租金" prop="maxRent">
                <el-input-number v-model="form.maxRent" :min="0" :precision="2" :controls="false" placeholder="0.00" style="width: 100%" />
                <span class="field-unit">元/㎡/月</span>
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item label="推广基金" prop="promotionFund">
                <el-input-number v-model="form.promotionFund" :min="0" :precision="2" :controls="false" placeholder="0.00" style="width: 100%" />
                <span class="field-unit">元/月</span>
              </el-form-item>
            </el-col>
          </el-row>
          <el-row :gutter="16">
            <el-col :span="8">
              <el-form-item label="扣点比例" prop="commissionRate">
                <el-input-number v-model="form.commissionRate" :min="0" :max="100" :precision="2" :controls="false" placeholder="0.00" style="width: 100%" />
                <span class="field-unit">%</span>
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item label="保底金额" prop="guaranteedAmount">
                <el-input-number v-model="form.guaranteedAmount" :min="0" :precision="2" :controls="false" placeholder="0.00" style="width: 100%" />
                <span class="field-unit">元/月</span>
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item label="超额起算" prop="excessThreshold">
                <el-input-number v-model="form.excessThreshold" :min="0" :precision="2" :controls="false" placeholder="0.00" style="width: 100%" />
                <span class="field-unit">元/月</span>
              </el-form-item>
            </el-col>
          </el-row>
        </div>

        <!-- 合同与优惠 -->
        <div class="section-block">
          <div class="section-title">合同与优惠</div>
          <el-row :gutter="16">
            <el-col :span="8">
              <el-form-item label="最短年限" prop="minLeaseYears">
                <el-input-number v-model="form.minLeaseYears" :min="1" :controls="false" placeholder="1" style="width: 100%" />
                <span class="field-unit">年</span>
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item label="最长年限" prop="maxLeaseYears">
                <el-input-number v-model="form.maxLeaseYears" :min="1" :controls="false" placeholder="10" style="width: 100%" />
                <span class="field-unit">年</span>
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item label="付款方式" prop="paymentMethod">
                <el-select v-model="form.paymentMethod" placeholder="请选择" clearable :teleported="false" style="width: 100%">
                  <el-option label="月付" value="MONTHLY" />
                  <el-option label="季付" value="QUARTERLY" />
                  <el-option label="半年付" value="SEMI_ANNUAL" />
                  <el-option label="年付" value="YEARLY" />
                </el-select>
              </el-form-item>
            </el-col>
          </el-row>
          <el-row :gutter="16">
            <el-col :span="8">
              <el-form-item label="保证金" prop="depositMonths">
                <el-input-number v-model="form.depositMonths" :min="0" :controls="false" placeholder="3" style="width: 100%" />
                <span class="field-unit">月</span>
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item label="装修免租" prop="rentFreePeriod">
                <el-input-number v-model="form.rentFreePeriod" :min="0" :controls="false" placeholder="0" style="width: 100%" />
                <span class="field-unit">月</span>
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item label="经营免租" prop="operationFreePeriod">
                <el-input-number v-model="form.operationFreePeriod" :min="0" :controls="false" placeholder="0" style="width: 100%" />
                <span class="field-unit">月</span>
              </el-form-item>
            </el-col>
          </el-row>
          <el-row :gutter="16">
            <el-col :span="8">
              <el-form-item label="装修期" prop="decorationPeriod">
                <el-input-number v-model="form.decorationPeriod" :min="0" :controls="false" placeholder="0" style="width: 100%" />
                <span class="field-unit">月</span>
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item label="装修补贴" prop="decorationSubsidy">
                <el-input-number v-model="form.decorationSubsidy" :min="0" :precision="2" :controls="false" placeholder="0.00" style="width: 100%" />
                <span class="field-unit">元</span>
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item label="年递增率" prop="annualIncreaseRate">
                <el-input-number v-model="form.annualIncreaseRate" :min="0" :max="100" :precision="2" :controls="false" placeholder="0.00" style="width: 100%" />
                <span class="field-unit">%</span>
              </el-form-item>
            </el-col>
          </el-row>
          <el-row :gutter="16">
            <el-col :span="8">
              <el-form-item label="递增周期" prop="increaseCycle">
                <el-input-number v-model="form.increaseCycle" :min="1" :controls="false" placeholder="1" style="width: 100%" />
                <span class="field-unit">年</span>
              </el-form-item>
            </el-col>
          </el-row>
        </div>

        <!-- 专项配置 -->
        <div class="section-block">
          <div class="section-title">
            专项配置
            <span class="section-tip">选择资源类型后展开专项字段</span>
          </div>
          <el-row :gutter="16">
            <el-col :span="8">
              <el-form-item label="资源类型" prop="assetTypeId">
                <el-select
                  v-model="form.assetTypeId"
                  placeholder="请选择（可选）"
                  clearable
                  :teleported="false"
                  style="width: 100%"
                  @change="handleAssetTypeChange"
                >
                  <el-option v-for="item in assetTypeList" :key="item.id" :label="item.typeName" :value="item.id" />
                </el-select>
              </el-form-item>
            </el-col>
          </el-row>
        </div>

        <!-- 动态字段组 -->
        <DynamicFieldGroup
          v-for="group in activeFieldGroups"
          :key="group.key"
          :group="group"
          :formModel="form"
        />
      </el-form>
    </el-scrollbar>

    <template #footer>
      <div class="dialog-footer">
        <el-button @click="handleClose">取 消</el-button>
        <el-button type="primary" :loading="submitting" @click="handleSubmit">保 存</el-button>
      </div>
    </template>
  </el-dialog>
</template>

<script setup>
import { ref, computed, watch, nextTick } from 'vue'
import { ElMessage } from 'element-plus'
import DynamicFieldGroup from './DynamicFieldGroup.vue'
import { getFieldGroupsByKeys, getExtAttrFields } from '../config/fieldGroups.js'
import { getAssetTypeList } from '@/api/base/assetType'
import { getOrgsForSelect } from '@/api/organization'
import { createPolicy, updatePolicy, getPolicyById } from '@/api/merchant/policy'

const props = defineProps({
  modelValue: { type: Boolean, default: false },
  policyId: { type: [Number, String], default: null }
})

const emit = defineEmits(['update:modelValue', 'success'])

const visible = computed({
  get: () => props.modelValue,
  set: (val) => emit('update:modelValue', val)
})

const isEdit = computed(() => !!props.policyId)

const formRef = ref(null)
const loading = ref(false)
const submitting = ref(false)
const assetTypeList = ref([])
const orgList = ref([])
const currentAssetType = ref(null)

// 年度代理：el-date-picker 绑定字符串，form.year 存整数
const yearProxy = computed({
  get: () => form.value.year ? String(form.value.year) : null,
  set: (val) => { form.value.year = val ? parseInt(val) : null }
})

// 表单数据
const form = ref(createEmptyForm())

// 当前激活的字段组（去掉 basic，核心信息已在上方手动排列）
const activeFieldGroups = computed(() => {
  if (!currentAssetType.value || !currentAssetType.value.policyFieldGroups) return []
  try {
    const keys = typeof currentAssetType.value.policyFieldGroups === 'string'
      ? JSON.parse(currentAssetType.value.policyFieldGroups)
      : currentAssetType.value.policyFieldGroups
    // 排除已在表单中手动展示的字段组
    const manualGroups = ['basic', 'rent', 'rent_simple', 'management', 'lease_term', 'lease_term_simple', 'incentive', 'incentive_simple', 'increment']
    return getFieldGroupsByKeys(keys).filter(g => !manualGroups.includes(g.key))
  } catch {
    return []
  }
})

function createEmptyForm() {
  return {
    id: null,
    orgId: null,
    year: null,
    policyName: null,
    assetTypeId: null,
    policyType: 'RENT',
    businessTypeId: null,
    effectiveDate: null,
    expiryDate: null,
    status: 1,
    sortOrder: 0,
    remark: null,
    // 租金
    rentCalculation: null,
    standardRent: null,
    minRent: null,
    maxRent: null,
    commissionRate: null,
    guaranteedAmount: null,
    excessThreshold: null,
    // 管理
    managementFee: null,
    promotionFund: null,
    // 期限
    minLeaseYears: null,
    maxLeaseYears: null,
    paymentMethod: null,
    depositMonths: null,
    // 优惠
    rentFreePeriod: null,
    operationFreePeriod: null,
    decorationPeriod: null,
    decorationSubsidy: null,
    // 递增
    annualIncreaseRate: null,
    increaseCycle: null,
    // 系数
    floorCoefficient: null,
    positionCoefficient: null,
    rentAreaType: null,
    // 品牌
    brandLevelRequirement: null,
    preferredBrands: null,
    alternativeBrands: null,
    // 经营
    minTurnover: null,
    minEfficiency: null,
    exclusivityClause: null,
    operationHours: null,
    // 布局
    layoutRequirements: null,
    otherConditions: null,
    // 计费
    billingCycle: null,
    minRentalPeriod: null,
    maxRentalPeriod: null,
    // 扩展属性
    extAttributes: null,
    industryRestriction: null,
    priorityRules: null,
    allowedCategories: null,
    safetyRequirements: null,
    usagePermission: null,
    restrictions: null
  }
}

// 监听弹窗打开
watch(() => props.modelValue, async (val) => {
  if (val) {
    await Promise.all([loadAssetTypes(), loadOrgs()])
    if (props.policyId) {
      await loadPolicyData(props.policyId)
    } else {
      form.value = createEmptyForm()
    }
  }
}, { immediate: true })

async function loadOrgs() {
  try {
    const res = await getOrgsForSelect()
    orgList.value = (res.data || []).filter(org => org.orgLevel === 2)
    // 如果只有一个项目，自动选中
    if (!form.value.orgId && orgList.value.length === 1) {
      form.value.orgId = orgList.value[0].id
    }
  } catch (e) {
    console.error('加载项目列表失败', e)
  }
}

async function loadAssetTypes() {
  try {
    const res = await getAssetTypeList()
    assetTypeList.value = res.data || []
  } catch (e) {
    console.error('加载资源类型失败', e)
  }
}

async function loadPolicyData(id) {
  loading.value = true
  try {
    const res = await getPolicyById(id)
    const data = res.data
    // 展平 extAttributes
    if (data.extAttributes) {
      try {
        const ext = typeof data.extAttributes === 'string' ? JSON.parse(data.extAttributes) : data.extAttributes
        Object.assign(data, ext)
      } catch { /* ignore */ }
    }
    form.value = { ...createEmptyForm(), ...data }
    // 找到对应的资源类型
    if (data.assetTypeId) {
      currentAssetType.value = assetTypeList.value.find(t => t.id === data.assetTypeId) || null
    }
  } catch (e) {
    ElMessage.error('加载政策详情失败')
    console.error(e)
  } finally {
    loading.value = false
  }
}

function handleAssetTypeChange(assetTypeId) {
  currentAssetType.value = assetTypeId
    ? assetTypeList.value.find(t => t.id === assetTypeId) || null
    : null
}

async function handleSubmit() {
  if (!formRef.value) {
    ElMessage.warning('表单未就绪，请稍后重试')
    return
  }

  try {
    await formRef.value.validate()
  } catch (err) {
    console.warn('表单验证失败', err)
    ElMessage.warning('请检查表单必填项')
    return
  }

  submitting.value = true
  try {
    const submitData = { ...form.value }

    // 收集 extAttr 字段到 extAttributes JSON
    const extAttrFields = getExtAttrFields(activeFieldGroups.value)
    if (extAttrFields.length > 0) {
      const extObj = {}
      for (const key of extAttrFields) {
        if (submitData[key] != null && submitData[key] !== '') {
          extObj[key] = submitData[key]
        }
        delete submitData[key]
      }
      submitData.extAttributes = Object.keys(extObj).length > 0 ? JSON.stringify(extObj) : null
    }

    // 清理非 extAttr 的展平字段
    const allExtKeys = ['industryRestriction', 'priorityRules', 'allowedCategories', 'safetyRequirements', 'usagePermission', 'restrictions']
    for (const key of allExtKeys) {
      if (!extAttrFields.includes(key)) {
        delete submitData[key]
      }
    }

    if (isEdit.value) {
      await updatePolicy(submitData)
      ElMessage.success('修改成功')
    } else {
      await createPolicy(submitData)
      ElMessage.success('新增成功')
    }
    emit('success')
    handleClose()
  } catch (e) {
    ElMessage.error(isEdit.value ? '修改失败' : '新增失败')
    console.error(e)
  } finally {
    submitting.value = false
  }
}

function handleClose() {
  visible.value = false
  form.value = createEmptyForm()
  currentAssetType.value = null
  nextTick(() => {
    formRef.value?.clearValidate()
  })
}
</script>

<style scoped>
/* 弹窗内部减少 padding */
.policy-dialog :deep(.el-dialog__body) {
  padding: 12px 20px;
}

/* 紧凑表单 */
.compact-form :deep(.el-form-item) {
  margin-bottom: 14px;
}
.compact-form :deep(.el-form-item__label) {
  font-size: 13px;
  padding-right: 8px;
}

/* 分区块 —— 用轻量 div 替代 el-card 减少嵌套 padding */
.section-block {
  margin-bottom: 8px;
  padding: 12px 16px 2px;
  background: #fff;
  border: 1px solid #ebeef5;
  border-radius: 4px;
}
.section-title {
  font-size: 14px;
  font-weight: 600;
  color: #303133;
  margin-bottom: 12px;
  padding-bottom: 8px;
  border-bottom: 1px solid #f0f0f0;
  display: flex;
  align-items: center;
  gap: 10px;
}
.section-tip {
  font-size: 12px;
  color: #909399;
  font-weight: normal;
}

.field-unit {
  font-size: 12px;
  color: #909399;
  margin-left: 4px;
  white-space: nowrap;
}
.dialog-footer {
  text-align: right;
}
</style>
