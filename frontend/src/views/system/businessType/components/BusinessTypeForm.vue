<template>
  <el-dialog
    v-model="visible"
    :title="dialogTitle"
    width="700px"
    append-to-body
    destroy-on-close
    :close-on-click-modal="false"
    class="bustype-form-dialog"
    @close="handleClose"
  >
    <el-form
      ref="formRef"
      :model="formData"
      :rules="formRules"
      label-width="120px"
      @submit.prevent="handleSubmit"
    >
      <el-form-item :label="t('systemMgmt.businessType.editType')" prop="parentId">
        <el-tree-select
          v-model="formData.parentId"
          :data="parentTreeData"
          :props="{ label: 'typeName', value: 'id', children: 'children' }"
          :placeholder="t('systemMgmt.businessType.parentPlaceholder')"
          clearable
          check-strictly
          :render-after-expand="false"
          style="width: 100%"
          :teleported="false"
        />
      </el-form-item>

      <el-form-item :label="t('systemMgmt.businessType.typeName')" prop="typeName">
        <el-input
          v-model="formData.typeName"
          :placeholder="t('systemMgmt.businessType.typeNamePlaceholder')"
          maxlength="100"
        />
      </el-form-item>

      <el-form-item :label="t('systemMgmt.businessType.typeCode')" prop="typeCode">
        <el-input
          v-model="formData.typeCode"
          :placeholder="t('systemMgmt.businessType.typeCodePlaceholder')"
          maxlength="50"
        >
          <template #append>
            <el-button @click="generateCode" :disabled="!formData.typeName">{{ t('systemMgmt.businessType.autoGenerate') }}</el-button>
          </template>
        </el-input>
      </el-form-item>

      <el-form-item :label="t('systemMgmt.businessType.icon')" prop="icon">
        <el-input
          v-model="formData.icon"
          :placeholder="t('systemMgmt.businessType.iconPlaceholder')"
          maxlength="100"
        >
          <template #prepend>
            <Icon v-if="formData.icon" :name="formData.icon" :size="16" />
            <Icon v-else name="Image" :size="16" />
          </template>
        </el-input>
      </el-form-item>

      <el-form-item :label="t('systemMgmt.businessType.color')" prop="color">
        <div class="color-picker-wrapper">
          <el-color-picker v-model="formData.color" :predefine="predefineColors" />
          <el-input
            v-model="formData.color"
            placeholder="#409EFF"
            maxlength="20"
            style="width: 120px; margin-left: 8px;"
          />
        </div>
      </el-form-item>

      <el-form-item :label="t('systemMgmt.businessType.sortOrder')" prop="sortOrder">
        <el-input-number
          v-model="formData.sortOrder"
          :min="0"
          :max="999"
          controls-position="right"
        />
      </el-form-item>

      <el-form-item :label="t('common.status')" prop="status">
        <el-radio-group v-model="formData.status">
          <el-radio :value="1">{{ t('systemMgmt.common.statusNormal') }}</el-radio>
          <el-radio :value="0">{{ t('systemMgmt.common.statusStopped') }}</el-radio>
        </el-radio-group>
      </el-form-item>

      <el-form-item :label="t('systemMgmt.businessType.description')" prop="description">
        <el-input
          v-model="formData.description"
          type="textarea"
          :rows="2"
          :placeholder="t('systemMgmt.businessType.descPlaceholder')"
          maxlength="500"
        />
      </el-form-item>

      <el-form-item :label="t('common.remark')" prop="remark">
        <el-input
          v-model="formData.remark"
          type="textarea"
          :rows="2"
          :placeholder="t('systemMgmt.businessType.remarkPlaceholder')"
          maxlength="500"
        />
      </el-form-item>
    </el-form>

    <template #footer>
      <el-button @click="handleClose">{{ t('common.cancel') }}</el-button>
      <el-button type="primary" @click="handleSubmit" :loading="submitting">
        {{ t('common.confirm') }}
      </el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { ref, computed, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import { ElMessage } from 'element-plus'
import Icon from '@/components/Icon/index.vue'
import { businessTypeApi } from '@/api/system/businessType'

const { t } = useI18n()

const props = defineProps({
  modelValue: {
    type: Boolean,
    default: false
  },
  businessType: {
    type: Object,
    default: null
  },
  parentList: {
    type: Array,
    default: () => []
  },
  mode: {
    type: String,
    default: 'add'
  }
})

const emit = defineEmits(['update:modelValue', 'success'])

const visible = computed({
  get: () => props.modelValue,
  set: (val) => emit('update:modelValue', val)
})

const dialogTitle = computed(() => {
  switch (props.mode) {
    case 'add':
      return t('systemMgmt.businessType.addTopLevel')
    case 'addChild':
      return t('systemMgmt.businessType.addChild')
    case 'edit':
      return t('systemMgmt.businessType.editType')
    default:
      return t('systemMgmt.businessType.title')
  }
})

const formRef = ref(null)
const submitting = ref(false)

const formData = ref({
  id: null,
  parentId: 0,
  typeName: '',
  typeCode: '',
  icon: '',
  color: '#409EFF',
  description: '',
  sortOrder: 0,
  status: 1,
  remark: ''
})

const formRules = computed(() => ({
  typeName: [
    { required: true, message: t('systemMgmt.businessType.typeNameRequired'), trigger: 'blur' },
    { min: 1, max: 100, message: t('systemMgmt.businessType.typeNameLength'), trigger: 'blur' }
  ],
  typeCode: [
    { required: true, message: t('systemMgmt.businessType.typeCodeRequired'), trigger: 'blur' },
    { pattern: /^[A-Z][A-Z0-9_]*$/, message: t('systemMgmt.businessType.typeCodePattern'), trigger: 'blur' }
  ]
}))

const predefineColors = [
  '#409EFF',
  '#67C23A',
  '#E6A23C',
  '#F56C6C',
  '#9B59B6',
  '#909399',
  '#FFD700',
  '#00CED1'
]

const parentTreeData = computed(() => {
  return [
    { id: 0, typeName: t('systemMgmt.businessType.topCategory'), children: null },
    ...props.parentList
  ]
})

watch(() => props.businessType, (val) => {
  if (val && visible.value) {
    formData.value = {
      id: val.id || null,
      parentId: val.parentId || 0,
      typeName: val.typeName || '',
      typeCode: val.typeCode || '',
      icon: val.icon || '',
      color: val.color || '#409EFF',
      description: val.description || '',
      sortOrder: val.sortOrder || 0,
      status: val.status ?? 1,
      remark: val.remark || ''
    }
  }
}, { immediate: true, deep: true })

watch(visible, (val) => {
  if (val) {
    if (props.businessType) {
      formData.value = {
        id: props.businessType.id || null,
        parentId: props.businessType.parentId || 0,
        typeName: props.businessType.typeName || '',
        typeCode: props.businessType.typeCode || '',
        icon: props.businessType.icon || '',
        color: props.businessType.color || '#409EFF',
        description: props.businessType.description || '',
        sortOrder: props.businessType.sortOrder || 0,
        status: props.businessType.status ?? 1,
        remark: props.businessType.remark || ''
      }
    } else {
      resetForm()
    }
  }
})

const generateCode = () => {
  if (formData.value.typeName) {
    const pinyinMap = {
      '零售': 'RETAIL',
      '餐饮': 'FOOD',
      '娱乐': 'ENTERTAINMENT',
      '服务': 'SERVICE',
      '配套': 'SUPPORT',
      '服装': 'CLOTHING',
      '化妆品': 'COSMETICS',
      '珠宝': 'JEWELRY',
      '数码': 'DIGITAL',
      '家居': 'HOME',
      '超市': 'SUPERMARKET',
      '中餐': 'CHINESE',
      '西餐': 'WESTERN',
      '日韩': 'ASIAN',
      '快餐': 'FASTFOOD',
      '甜点': 'DESSERT',
      '影院': 'CINEMA',
      '健身': 'SPORTS',
      '美容': 'BEAUTY',
      '教育': 'EDUCATION',
      '医疗': 'HEALTH',
      '银行': 'BANK',
      '停车': 'PARKING'
    }

    const name = formData.value.typeName
    let code = pinyinMap[name]

    if (!code) {
      for (const [key, value] of Object.entries(pinyinMap)) {
        if (name.includes(key)) {
          code = value + '_' + Date.now().toString(36).toUpperCase()
          break
        }
      }
    }

    if (!code) {
      code = name.toUpperCase().replace(/[^A-Z]/g, '').substring(0, 10) || 'TYPE_' + Date.now().toString(36).toUpperCase()
    }

    formData.value.typeCode = code
  }
}

const resetForm = () => {
  formData.value = {
    id: null,
    parentId: props.mode === 'addChild' ? (props.businessType?.parentId || 0) : 0,
    typeName: '',
    typeCode: '',
    icon: '',
    color: '#409EFF',
    description: '',
    sortOrder: 0,
    status: 1,
    remark: ''
  }
  formRef.value?.resetFields()
}

const handleClose = () => {
  visible.value = false
  resetForm()
}

const handleSubmit = async () => {
  try {
    await formRef.value.validate()
  } catch {
    return
  }

  try {
    const checkRes = await businessTypeApi.checkTypeCodeExists(
      formData.value.typeCode,
      formData.value.id
    )
    if (checkRes.code === 200 && !checkRes.data) {
      ElMessage.error(t('systemMgmt.businessType.typeCodeExists'))
      return
    }
  } catch (error) {
    console.error('Failed to check code:', error)
  }

  submitting.value = true

  try {
    const api = props.mode === 'edit'
      ? businessTypeApi.updateBusinessType
      : businessTypeApi.createBusinessType

    const response = await api(formData.value)

    if (response.code === 200) {
      ElMessage.success(props.mode === 'edit' ? t('systemMgmt.businessType.updateSuccess') : t('systemMgmt.businessType.createSuccess'))
      emit('success')
      handleClose()
    } else {
      ElMessage.error(response.message || t('common.operationFailed'))
    }
  } catch (error) {
    console.error('Failed to submit:', error)
    ElMessage.error(error.message || t('common.operationFailed'))
  } finally {
    submitting.value = false
  }
}
</script>

<style lang="scss" scoped>
.color-picker-wrapper {
  display: flex;
  align-items: center;
}
</style>

<style lang="scss">
.bustype-form-dialog {
  .el-dialog__body {
    max-height: 65vh;
    overflow-y: auto;
    padding-top: 16px;
    padding-bottom: 8px;
  }
}
</style>
