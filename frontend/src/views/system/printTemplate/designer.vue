<template>
  <div class="template-designer-page">
    <!-- Top toolbar -->
    <div class="designer-toolbar">
      <div class="toolbar-left">
        <el-button @click="handleBack">
          <ChevronLeft :size="16" style="margin-right: 2px" />
          {{ t('common.back') }}
        </el-button>
        <span class="template-name">{{ templateName || t('systemMgmt.printTemplate.designerTitle') }}</span>
      </div>
      <div class="toolbar-right">
        <el-button @click="handleClear">
          <Trash2 :size="14" style="margin-right: 4px" />
          {{ t('systemMgmt.printTemplate.clearCanvas') }}
        </el-button>
        <el-button type="primary" :loading="saving" @click="handleSave">
          <Save :size="14" style="margin-right: 4px" />
          {{ t('systemMgmt.printTemplate.saveDesign') }}
        </el-button>
      </div>
    </div>

    <!-- Three-column designer layout -->
    <div class="hiprint-designer" v-loading="initLoading">
      <!-- Left: draggable field panel -->
      <div class="designer-left">
        <div class="panel-section">
          <div class="panel-title">{{ t('systemMgmt.printTemplate.basicElements') }}</div>
          <div id="hiprint-default-panel" class="rect-printElement-types"></div>
        </div>
        <div class="panel-section">
          <div class="panel-title">{{ t('systemMgmt.printTemplate.fieldPanel') }}</div>
          <div id="hiprint-provider-panel" class="small-printElement-types"></div>
        </div>
      </div>

      <!-- Center: canvas -->
      <div class="designer-center">
        <div id="hiprint-design-canvas"></div>
      </div>

      <!-- Right: property panel -->
      <div class="designer-right">
        <div class="panel-title">{{ t('systemMgmt.printTemplate.propertyPanel') }}</div>
        <div id="hiprint-property-panel"></div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted, onBeforeUnmount } from 'vue'

// hiprint 核心样式（纸张尺寸、元素渲染、表格边框等）
import 'vue-plugin-hiprint/dist/print-lock.css'
import { useI18n } from 'vue-i18n'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getTemplateDetail, updateTemplate, createTemplate } from '@/api/system/printTemplate'
import { registerProvider, resetProviderRegistration } from '@/components/PrintPreview/providers'

const { t } = useI18n()
const route = useRoute()
const router = useRouter()

const templateId = ref(route.query.id || null)
const templateKey = ref(route.query.templateKey || 'CONTRACT')
const templateName = ref('')
const templateData = ref(null)
const saving = ref(false)
const initLoading = ref(true)

let hiprintTemplate = null

// templateKey → provider panel key mapping
var PROVIDER_KEY_MAP = {
  CONTRACT: 'contractFields',
  BILL: 'billFields',
  MONTHLY_FEE: 'monthlyFeeFields',
  RENOVATION_NOTICE: 'renovationFields',
  COLLECTION_NOTICE: 'collectionFields',
}

// Paper size mapping (mm)
var PAPER_SIZES = {
  A4: { width: 210, height: 297 },
  A5: { width: 148, height: 210 },
  CUSTOM: { width: 210, height: 297 },
}

async function initDesigner() {
  initLoading.value = true
  try {
    // jQuery is required by hiprint — inject only if not present
    var jQuery = (await import('jquery')).default
    if (!window.jQuery) {
      window.jQuery = window.$ = jQuery
    }

    // Import hiprint
    var hiprintModule = await import('vue-plugin-hiprint')
    var hiprint = hiprintModule.hiprint

    // Reset and register providers (default elements + business fields)
    resetProviderRegistration()
    registerProvider(hiprintModule, templateKey.value)

    // Load existing template data if editing
    var existingJson = null
    if (templateId.value) {
      try {
        var res = await getTemplateDetail(templateId.value)
        templateData.value = res.data
        templateName.value = res.data.templateName || ''
        templateKey.value = res.data.templateKey || templateKey.value
        if (res.data.templateJson) {
          existingJson = JSON.parse(res.data.templateJson)
        }
      } catch (e) {
        ElMessage.error('加载模板失败: ' + (e.message || ''))
      }
    }

    // Determine paper size
    var paperType = templateData.value ? templateData.value.paperType : 'A4'
    var orientation = templateData.value ? templateData.value.orientation : 'PORTRAIT'
    var paperSize = PAPER_SIZES[paperType] || PAPER_SIZES.A4
    var width = orientation === 'LANDSCAPE' ? paperSize.height : paperSize.width
    var height = orientation === 'LANDSCAPE' ? paperSize.width : paperSize.height

    // Create hiprint template
    hiprintTemplate = new hiprint.PrintTemplate({
      template: existingJson || {},
      settingContainer: '#hiprint-property-panel',
      ppiContainer: '#hiprint-design-canvas',
    })

    // Build provider panel for dragging
    hiprintTemplate.design('#hiprint-design-canvas', { grid: true })

    // Render default elements panel (text, image, line, barcode, QR code, etc.)
    var defaultPanel = document.getElementById('hiprint-default-panel')
    if (defaultPanel) {
      hiprint.PrintElementTypeManager.build(defaultPanel, 'defaultModule')
    }

    // Render business fields panel
    var providerPanelKey = PROVIDER_KEY_MAP[templateKey.value] || (templateKey.value.toLowerCase() + 'Fields')
    hiprint.PrintElementTypeManager.build(
      document.getElementById('hiprint-provider-panel'),
      providerPanelKey
    )

    // Set paper size if creating new template
    if (!existingJson) {
      hiprintTemplate.setPaper(width, height)
    }
  } catch (e) {
    console.error('Designer init error:', e)
    ElMessage.error('设计器初始化失败: ' + (e.message || ''))
  } finally {
    initLoading.value = false
  }
}

async function handleSave() {
  if (!hiprintTemplate) return
  saving.value = true
  try {
    var json = hiprintTemplate.getJson()
    var jsonStr = JSON.stringify(json)

    if (templateId.value && templateData.value) {
      // Update existing
      await updateTemplate({
        id: templateId.value,
        templateJson: jsonStr,
      })
      ElMessage.success(t('systemMgmt.printTemplate.saveDesignSuccess'))
    } else {
      // Should not normally reach here — user creates template first from list page
      // But handle gracefully
      var res = await createTemplate({
        templateName: templateName.value || '未命名模板',
        templateKey: templateKey.value,
        templateJson: jsonStr,
        paperType: 'A4',
        orientation: 'PORTRAIT',
        status: 1,
      })
      templateId.value = res.data ? res.data.id : null
      ElMessage.success(t('systemMgmt.printTemplate.createSuccess'))
    }
  } catch (e) {
    ElMessage.error(e.message || '保存失败')
  } finally {
    saving.value = false
  }
}

function handleClear() {
  ElMessageBox.confirm(
    t('systemMgmt.printTemplate.clearConfirm'),
    t('common.deleteTitle'),
    { type: 'warning' }
  ).then(function () {
    if (hiprintTemplate) {
      hiprintTemplate.clear()
    }
  }).catch(function () {
    // cancelled
  })
}

function handleBack() {
  router.back()
}

onMounted(function () {
  initDesigner()
})

onBeforeUnmount(function () {
  hiprintTemplate = null
})
</script>

<style lang="scss">
@import '@/components/PrintPreview/styles/designer.scss';
@import '@/components/PrintPreview/styles/element-icons.scss';

.template-designer-page {
  height: 100vh;
  display: flex;
  flex-direction: column;
  background: var(--bg-page);

  .designer-toolbar {
    display: flex;
    justify-content: space-between;
    align-items: center;
    padding: 8px 16px;
    background: var(--bg-card);
    border-bottom: 1px solid var(--border-light);
    flex-shrink: 0;

    .toolbar-left {
      display: flex;
      align-items: center;
      gap: 12px;

      .template-name {
        font-size: 15px;
        font-weight: 500;
        color: var(--text-primary);
      }
    }

    .toolbar-right {
      display: flex;
      gap: 8px;
    }
  }

  .hiprint-designer {
    flex: 1;
    margin: 0;
    border: none;
    border-radius: 0;
    height: auto;
  }
}
</style>
