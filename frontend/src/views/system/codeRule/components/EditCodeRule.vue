<template>
  <el-dialog
    v-model="visible"
    :title="t('systemMgmt.codeRule.editRule')"
    width="640px"
    append-to-body
    destroy-on-close
    :close-on-click-modal="false"
    class="coderule-form-dialog"
    @close="handleClose"
  >
    <el-form
      ref="formRef"
      :model="formData"
      :rules="formRules"
      label-width="110px"
    >
      <!-- 基本信息 -->
      <div class="form-section">
        <div class="section-title">{{ t('systemMgmt.codeRule.basicInfo') }}</div>
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item :label="t('systemMgmt.codeRule.ruleName')" prop="ruleName">
              <el-input v-model="formData.ruleName" maxlength="100" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item :label="t('systemMgmt.codeRule.genMode')">
              <el-select v-model="formData.genMode" style="width: 100%" :teleported="false">
                <el-option :label="t('systemMgmt.codeRule.autoGen')" value="AUTO" />
                <el-option :label="t('systemMgmt.codeRule.manualGen')" value="MANUAL" />
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item :label="t('systemMgmt.codeRule.codePattern')">
              <el-select v-model="formData.codePattern" style="width: 100%" :teleported="false">
                <el-option :label="t('systemMgmt.codeRule.patternHierarchical')" value="HIERARCHICAL" />
                <el-option :label="t('systemMgmt.codeRule.patternPureSeq')" value="PURE_SEQ" />
                <el-option :label="t('systemMgmt.codeRule.patternDateSeq')" value="DATE_SEQ" />
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>
      </div>

      <!-- 编码配置 - PURE_SEQ / DATE_SEQ -->
      <div class="form-section" v-if="formData.codePattern !== 'HIERARCHICAL'">
        <div class="section-title">{{ t('systemMgmt.codeRule.codeConfig') }}</div>
        <el-row :gutter="20">
          <el-col :span="8">
            <el-form-item :label="t('systemMgmt.codeRule.prefix')" prop="prefix">
              <el-input v-model="formData.prefix" maxlength="20" :placeholder="t('systemMgmt.codeRule.prefixPlaceholder')" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item :label="t('systemMgmt.codeRule.separator')" prop="separator">
              <el-input v-model="formData.separator" maxlength="10" :placeholder="t('systemMgmt.codeRule.separatorPlaceholder')" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item :label="t('systemMgmt.codeRule.seqLength')" prop="seqLength">
              <el-input-number v-model="formData.seqLength" :min="1" :max="10" controls-position="right" style="width: 100%" />
            </el-form-item>
          </el-col>
        </el-row>

        <!-- DATE_SEQ 额外配置 -->
        <template v-if="formData.codePattern === 'DATE_SEQ'">
          <el-row :gutter="20">
            <el-col :span="12">
              <el-form-item :label="t('systemMgmt.codeRule.dateFormat')" prop="dateFormat">
                <el-select v-model="formData.dateFormat" style="width: 100%" :teleported="false">
                  <el-option label="yyyyMMdd" value="yyyyMMdd" />
                  <el-option label="yyyyMM" value="yyyyMM" />
                  <el-option label="yyMMdd" value="yyMMdd" />
                  <el-option label="yyMM" value="yyMM" />
                </el-select>
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item :label="t('systemMgmt.codeRule.resetCycle')" prop="resetCycle">
                <el-select v-model="formData.resetCycle" style="width: 100%" :teleported="false">
                  <el-option :label="t('systemMgmt.codeRule.resetDaily')" value="DAILY" />
                  <el-option :label="t('systemMgmt.codeRule.resetYearly')" value="YEARLY" />
                  <el-option :label="t('systemMgmt.codeRule.resetNever')" value="NEVER" />
                </el-select>
              </el-form-item>
            </el-col>
          </el-row>
        </template>

        <!-- 编码预览 -->
        <el-row :gutter="20">
          <el-col :span="24">
            <el-form-item :label="t('systemMgmt.codeRule.preview')">
              <code class="code-preview">{{ seqPreviewCode }}</code>
            </el-form-item>
          </el-col>
        </el-row>
      </div>

      <!-- 编码配置 - HIERARCHICAL -->
      <div class="form-section" v-if="formData.codePattern === 'HIERARCHICAL'">
        <div class="section-title">{{ t('systemMgmt.codeRule.codeConfig') }}</div>
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item :label="t('systemMgmt.codeRule.maxLevel')" prop="maxLevel">
              <el-input-number v-model="formData.maxLevel" :min="2" :max="10" controls-position="right" style="width: 100%" @change="syncLevelLengths" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item :label="t('systemMgmt.codeRule.levelLengths')">
          <div class="level-lengths-list">
            <div v-for="(len, index) in levelLengthArray" :key="index" class="level-length-item">
              <span class="level-label">{{ t('systemMgmt.codeRule.levelLabel', { n: index + 1 }) }}</span>
              <el-input-number
                v-model="levelLengthArray[index]"
                :min="1"
                :max="5"
                controls-position="right"
                size="small"
                style="width: 90px"
                @change="updateLevelLengths"
              />
              <span class="level-digits">{{ t('systemMgmt.codeRule.digits') }}</span>
            </div>
          </div>
        </el-form-item>
        <!-- 层级编码预览 -->
        <el-row :gutter="20">
          <el-col :span="24">
            <el-form-item :label="t('systemMgmt.codeRule.preview')">
              <code class="code-preview">{{ hierarchicalPreview }}</code>
            </el-form-item>
          </el-col>
        </el-row>
      </div>

      <!-- 备注 -->
      <div class="form-section">
        <div class="section-title">{{ t('systemMgmt.codeRule.otherSettings') }}</div>
        <el-row :gutter="20">
          <el-col :span="24">
            <el-form-item :label="t('common.remark')">
              <el-input
                v-model="formData.remark"
                type="textarea"
                :rows="2"
                :placeholder="t('common.remarkPlaceholder')"
                maxlength="500"
                show-word-limit
              />
            </el-form-item>
          </el-col>
        </el-row>
      </div>
    </el-form>

    <template #footer>
      <el-button @click="handleClose">{{ t('common.cancel') }}</el-button>
      <el-button type="primary" :loading="saving" @click="handleSubmit">{{ t('common.confirm') }}</el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { ref, computed, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import { ElMessage } from 'element-plus'
import { updateCodeRule } from '@/api/system/codeRule'

const props = defineProps({
  modelValue: { type: Boolean, default: false },
  rule: { type: Object, default: () => null }
})

const emit = defineEmits(['update:modelValue', 'success'])

const { t } = useI18n()

const visible = computed({
  get: () => props.modelValue,
  set: (val) => emit('update:modelValue', val)
})

const formRef = ref(null)
const saving = ref(false)
const formData = ref(getDefaultFormData())
const levelLengthArray = ref([2, 2, 2, 2, 2, 3])

const formRules = {
  ruleName: [
    { required: true, message: () => t('systemMgmt.codeRule.ruleNameRequired'), trigger: 'blur' }
  ],
  seqLength: [
    { required: true, message: () => t('systemMgmt.codeRule.seqLengthRequired'), trigger: 'blur' }
  ]
}

function getDefaultFormData() {
  return {
    id: null,
    ruleCode: '',
    ruleName: '',
    codePattern: 'PURE_SEQ',
    genMode: 'AUTO',
    prefix: '',
    separator: '',
    seqLength: 4,
    dateFormat: 'yyyyMMdd',
    resetCycle: 'NEVER',
    levelLengths: '2,2,2,2,2,3',
    maxLevel: 6,
    example: '',
    remark: '',
    isSystem: 0,
    status: 1
  }
}

// 解析 levelLengths 字符串为数组
function parseLevelLengths(str) {
  if (!str) return [2, 2, 2, 2, 2, 3]
  return str.split(',').map(s => parseInt(s.trim(), 10) || 2)
}

// 监听 rule 变化
watch(
  () => props.rule,
  (val) => {
    if (val) {
      formData.value = { ...getDefaultFormData(), ...val }
      if (val.levelLengths) {
        levelLengthArray.value = parseLevelLengths(val.levelLengths)
      }
    } else {
      formData.value = getDefaultFormData()
      levelLengthArray.value = [2, 2, 2, 2, 2, 3]
    }
  },
  { immediate: true }
)

// 同步层级位数数组长度
const syncLevelLengths = () => {
  const target = formData.value.maxLevel || 6
  while (levelLengthArray.value.length < target) {
    levelLengthArray.value.push(2)
  }
  if (levelLengthArray.value.length > target) {
    levelLengthArray.value = levelLengthArray.value.slice(0, target)
  }
  updateLevelLengths()
}

const updateLevelLengths = () => {
  formData.value.levelLengths = levelLengthArray.value.join(',')
}

// 序列编码预览
const seqPreviewCode = computed(() => {
  const prefix = formData.value.prefix || ''
  const sep = formData.value.separator || ''
  const seqLen = formData.value.seqLength || 4
  const seq = String(1).padStart(seqLen, '0')
  if (formData.value.codePattern === 'DATE_SEQ') {
    const now = new Date()
    const fmt = formData.value.dateFormat || 'yyyyMMdd'
    let datePart = fmt
      .replace('yyyy', String(now.getFullYear()))
      .replace('yy', String(now.getFullYear()).slice(-2))
      .replace('MM', String(now.getMonth() + 1).padStart(2, '0'))
      .replace('dd', String(now.getDate()).padStart(2, '0'))
    return prefix + sep + datePart + sep + seq
  }
  return prefix + sep + seq
})

// 层级编码预览
const hierarchicalPreview = computed(() => {
  const lengths = levelLengthArray.value
  if (!lengths || lengths.length === 0) return '01 → 0101 → 010101'
  const codes = []
  let code = ''
  for (let i = 0; i < Math.min(lengths.length, 3); i++) {
    code += String(1).padStart(lengths[i], '0')
    codes.push(code)
  }
  return codes.join(' → ')
})

const handleClose = () => {
  visible.value = false
  formRef.value?.resetFields()
  formData.value = getDefaultFormData()
}

const handleSubmit = async () => {
  try {
    await formRef.value?.validate()
    saving.value = true

    // 同步 levelLengths
    if (formData.value.codePattern === 'HIERARCHICAL') {
      updateLevelLengths()
    }

    // 更新 example
    if (formData.value.codePattern === 'HIERARCHICAL') {
      formData.value.example = hierarchicalPreview.value
    } else {
      formData.value.example = seqPreviewCode.value
    }

    const response = await updateCodeRule(formData.value)
    if (response.code === 200) {
      ElMessage.success(t('common.editSuccess'))
      emit('success')
      handleClose()
    } else {
      ElMessage.error(response.message || t('common.operationFailed'))
    }
  } catch (error) {
    if (error !== false) {
      console.error('Submit code rule failed:', error)
      ElMessage.error(error.message || t('common.operationFailed'))
    }
  } finally {
    saving.value = false
  }
}
</script>

<style lang="scss" scoped>
.form-section {
  margin-bottom: 20px;

  &:last-child {
    margin-bottom: 0;
  }
}

.section-title {
  font-size: 14px;
  font-weight: 600;
  color: var(--text-primary);
  padding: 8px 0;
  margin-bottom: 12px;
  border-bottom: 1px solid var(--border-light);
}

.level-lengths-list {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.level-length-item {
  display: flex;
  align-items: center;
  gap: 4px;
}

.level-label {
  font-size: 13px;
  color: var(--text-secondary);
  white-space: nowrap;
}

.level-digits {
  font-size: 12px;
  color: var(--text-secondary);
}

.code-preview {
  font-family: 'Consolas', 'Monaco', monospace;
  background: var(--el-fill-color-light);
  padding: 4px 10px;
  border-radius: 4px;
  font-size: 14px;
  color: var(--el-color-primary);
  letter-spacing: 0.5px;
}
</style>

<style lang="scss">
.coderule-form-dialog {
  .el-dialog__body {
    max-height: 65vh;
    overflow-y: auto;
    padding-top: 16px;
    padding-bottom: 8px;
  }
}
</style>
