<template>
  <div class="page-container">
    <!-- 页面标题 -->
    <div class="page-header">
      <div>
        <h1 class="page-title">{{ t('systemMgmt.sysConfig.title') }}</h1>
        <p class="page-subtitle">{{ t('systemMgmt.sysConfig.subtitle') }}</p>
      </div>
      <el-button type="primary" :loading="saving" @click="handleSave">
        <Icon name="Save" :size="16" />
        <span style="margin-left: 6px;">{{ t('common.save') }}</span>
      </el-button>
    </div>

    <el-card class="config-card">
      <!-- 分组 Tab -->
      <el-tabs v-model="activeGroup" @tab-change="handleGroupChange" v-loading="loading">
        <el-tab-pane
          v-for="group in groups"
          :key="group"
          :label="getGroupLabel(group)"
          :name="group"
        />

        <!-- 配置表单 -->
        <el-form v-if="configList.length > 0" label-position="top" class="config-form">
          <div v-for="item in configList" :key="item.configKey" class="config-item">
            <!-- switch 类型 -->
            <el-form-item v-if="item.inputType === 'switch'" :label="item.configLabel">
              <el-switch
                v-model="item.configValue"
                active-value="true"
                inactive-value="false"
                :disabled="item.isReadonly === 1"
              />
            </el-form-item>

            <!-- number 类型 -->
            <el-form-item v-else-if="item.inputType === 'number'" :label="item.configLabel">
              <el-input-number
                v-model="item._numberValue"
                :disabled="item.isReadonly === 1"
                controls-position="right"
                @change="(val) => item.configValue = String(val)"
              />
            </el-form-item>

            <!-- textarea 类型 -->
            <el-form-item v-else-if="item.inputType === 'textarea'" :label="item.configLabel">
              <el-input
                type="textarea"
                v-model="item.configValue"
                :rows="3"
                :disabled="item.isReadonly === 1"
              />
            </el-form-item>

            <!-- select 类型 -->
            <el-form-item v-else-if="item.inputType === 'select'" :label="item.configLabel">
              <el-select v-model="item.configValue" :disabled="item.isReadonly === 1" :teleported="false">
                <el-option
                  v-for="opt in parseOptions(item.options)"
                  :key="opt.value"
                  :label="opt.label"
                  :value="opt.value"
                />
              </el-select>
            </el-form-item>

            <!-- input 类型（默认） -->
            <el-form-item v-else :label="item.configLabel">
              <el-input v-model="item.configValue" :disabled="item.isReadonly === 1" />
            </el-form-item>

            <!-- 配置说明 -->
            <div v-if="item.configDesc" class="config-desc">{{ item.configDesc }}</div>
          </div>
        </el-form>

        <!-- 空状态 -->
        <el-empty v-else-if="!loading" :description="t('systemMgmt.sysConfig.noData')" />
      </el-tabs>
    </el-card>
  </div>
</template>

<script setup>
import { ref, onMounted, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import { ElMessage } from 'element-plus'
import Icon from '@/components/Icon/index.vue'
import { getConfigList, getConfigGroups, batchUpdateConfig } from '@/api/system/config'

const { t } = useI18n()

const groups = ref([])
const activeGroup = ref('')
const configList = ref([])
const loading = ref(false)
const saving = ref(false)

// 分组名称映射
function getGroupLabel(group) {
  const labels = {
    watermark: t('systemMgmt.sysConfig.groupWatermark'),
    security: t('systemMgmt.sysConfig.groupSecurity'),
    notification: t('systemMgmt.sysConfig.groupNotification'),
  }
  return labels[group] || group
}

// 解析 select 类型的 options JSON
function parseOptions(optionsStr) {
  if (!optionsStr) return []
  try {
    return JSON.parse(optionsStr)
  } catch {
    return []
  }
}

// 加载分组列表
async function loadGroups() {
  try {
    const res = await getConfigGroups()
    groups.value = res.data || res || []
    if (groups.value.length > 0 && !activeGroup.value) {
      activeGroup.value = groups.value[0]
    }
  } catch (e) {
    console.error('[SysConfig] 加载分组失败:', e)
  }
}

// 加载配置列表
async function loadConfig() {
  if (!activeGroup.value) return
  loading.value = true
  try {
    const res = await getConfigList(activeGroup.value)
    const list = res.data || res || []
    // 处理 number 类型的值转换
    list.forEach(item => {
      if (item.inputType === 'number') {
        item._numberValue = parseFloat(item.configValue) || 0
      }
    })
    configList.value = list
  } catch (e) {
    console.error('[SysConfig] 加载配置失败:', e)
    ElMessage.error(t('common.loadFailed'))
  } finally {
    loading.value = false
  }
}

// 切换分组
function handleGroupChange() {
  loadConfig()
}

// 保存
async function handleSave() {
  saving.value = true
  try {
    const items = configList.value.map(item => ({
      configKey: item.configKey,
      configValue: item.configValue
    }))
    await batchUpdateConfig(items)
    ElMessage.success(t('common.saveSuccess'))
  } catch (e) {
    console.error('[SysConfig] 保存失败:', e)
    ElMessage.error(t('common.saveFailed'))
  } finally {
    saving.value = false
  }
}

onMounted(() => {
  loadGroups().then(() => {
    if (activeGroup.value) loadConfig()
  })
})
</script>

<script>
export default { name: 'SystemConfig' }
</script>

<style lang="scss" scoped>
.page-container {
  padding: 0;
}

.page-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 20px;
}

.page-title {
  font-size: 20px;
  font-weight: 600;
  color: var(--text-primary, #303133);
  margin: 0;
}

.page-subtitle {
  font-size: 13px;
  color: var(--text-secondary, #909399);
  margin: 4px 0 0;
}

.config-card {
  :deep(.el-tabs__header) {
    margin-bottom: 20px;
  }
}

.config-form {
  max-width: 600px;
}

.config-item {
  margin-bottom: 8px;
  padding-bottom: 16px;
  border-bottom: 1px solid var(--border-lighter, #f0f0f0);

  &:last-child {
    border-bottom: none;
  }
}

.config-desc {
  font-size: 12px;
  color: var(--text-placeholder, #c0c4cc);
  margin-top: -12px;
  margin-bottom: 16px;
  line-height: 1.5;
}
</style>
