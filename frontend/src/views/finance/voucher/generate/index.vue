<template>
  <div class="voucher-generate-page page-container">
    <!-- Page Header -->
    <div class="page-header">
      <div class="page-header-left">
        <h1 class="page-title">凭证生成</h1>
        <span class="page-subtitle">预览并生成凭证，上传至ERP</span>
      </div>
    </div>

    <!-- Main Content: Left + Right -->
    <div class="generate-layout">
      <!-- Left Panel: Template & Parameters -->
      <div class="left-panel">
        <div class="panel-card">
          <h3 class="panel-title">参数设置</h3>
          <el-form label-width="90px" class="param-form">
            <el-form-item label="凭证模板">
              <el-select
                v-model="voucherDefId"
                :teleported="false"
                filterable
                clearable
                placeholder="请选择凭证模板"
                style="width: 100%"
                @change="handleTemplateChange"
              >
                <el-option
                  v-for="item in templateOptions"
                  :key="item.id"
                  :label="item.name"
                  :value="item.id"
                >
                  <span>{{ item.name }}</span>
                  <el-tag :type="getErpTagType(item.erpType)" size="small" round style="margin-left: 8px">
                    {{ getErpLabel(item.erpType) }}
                  </el-tag>
                </el-option>
              </el-select>
            </el-form-item>
            <el-form-item label="凭证日期">
              <el-date-picker
                v-model="voucherDate"
                type="date"
                value-format="YYYY-MM-DD"
                placeholder="请选择凭证日期"
                style="width: 100%"
              />
            </el-form-item>
          </el-form>

          <!-- Action Buttons -->
          <div class="action-bar" style="display:grid;grid-template-columns:1fr;gap:10px">
            <el-button type="primary" :loading="previewLoading" @click="handlePreview">
              <Icon name="Eye" :size="16" style="margin-right: 4px" />
              预览
            </el-button>
            <el-button type="success" :loading="generateLoading" @click="handleGenerate(false)">
              <Icon name="FileText" :size="16" style="margin-right: 4px" />
              生成凭证
            </el-button>
            <el-button type="warning" :loading="generateLoading" @click="handleGenerate(true)">
              <Icon name="Upload" :size="16" style="margin-right: 4px" />
              生成并上传
            </el-button>
            <el-button
              :disabled="!lastRecordId"
              :loading="uploadLoading"
              @click="handleUploadToErp"
            >
              <Icon name="Upload" :size="16" style="margin-right: 4px" />
              上传至ERP
            </el-button>
            <el-button :disabled="!voucherData" @click="handleDownloadXml">
              <Icon name="Download" :size="16" style="margin-right: 4px" />
              下载XML
            </el-button>
          </div>
        </div>
      </div>

      <!-- Right Panel: Preview Result -->
      <div class="right-panel">
        <div class="panel-card">
          <div class="panel-header">
            <h3 class="panel-title">预览结果</h3>
            <div v-if="voucherData && voucherData.entries && voucherData.entries.length" class="summary-info">
              <span class="summary-item">
                借方合计：<span class="mono text-danger">{{ formatMoney(totalDebit) }}</span>
              </span>
              <span class="summary-item">
                贷方合计：<span class="mono text-success">{{ formatMoney(totalCredit) }}</span>
              </span>
            </div>
          </div>

          <!-- Header Info -->
          <div v-if="voucherData && voucherData.header" class="header-info">
            <el-descriptions :column="3" border size="small">
              <el-descriptions-item label="凭证日期">{{ voucherData.header.voucherDate || '-' }}</el-descriptions-item>
              <el-descriptions-item label="公司">{{ voucherData.header.companyName || voucherData.header.companyCode || '-' }}</el-descriptions-item>
              <el-descriptions-item label="制单人">{{ voucherData.header.maker || '-' }}</el-descriptions-item>
            </el-descriptions>
          </div>

          <el-table
            v-if="voucherData && voucherData.entries && voucherData.entries.length"
            :data="voucherData.entries"
            border
            size="small"
            class="preview-table"
          >
            <el-table-column label="序号" prop="detailIndex" width="60" align="center" />
            <el-table-column label="科目编码" prop="subjectCode" width="120" />
            <el-table-column label="科目名称" prop="subjectName" min-width="140" />
            <el-table-column label="摘要" prop="summary" min-width="160" show-overflow-tooltip />
            <el-table-column label="借方金额" width="130" align="right">
              <template #default="scope">
                <span v-if="scope.row.debitAmount && Number(scope.row.debitAmount) > 0" class="mono text-danger">
                  {{ formatMoney(scope.row.debitAmount) }}
                </span>
                <span v-else class="mono">-</span>
              </template>
            </el-table-column>
            <el-table-column label="贷方金额" width="130" align="right">
              <template #default="scope">
                <span v-if="scope.row.creditAmount && Number(scope.row.creditAmount) > 0" class="mono text-success">
                  {{ formatMoney(scope.row.creditAmount) }}
                </span>
                <span v-else class="mono">-</span>
              </template>
            </el-table-column>
          </el-table>

          <el-empty v-else description="请选择凭证模板和日期后点击预览" />
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { voucherDefApi } from '@/api/finance/voucherDef'
import { voucherGenerateApi } from '@/api/finance/voucherGenerate'
import { voucherRecordApi } from '@/api/finance/voucherRecord'

var voucherDefId = ref(null)
var voucherDate = ref('')
var templateOptions = ref([])
var voucherData = ref(null)
var previewLoading = ref(false)
var generateLoading = ref(false)
var uploadLoading = ref(false)
var lastRecordId = ref(null)

onMounted(function () {
  loadTemplates()
})

function loadTemplates() {
  voucherDefApi.getPage({ page: 1, size: 200, status: 1 }).then(function (res) {
    templateOptions.value = res.data?.records || []
  }).catch(function (e) {
    console.error('Failed to load templates:', e)
  })
}

function handleTemplateChange() {
  voucherData.value = null
  lastRecordId.value = null
}

var totalDebit = computed(function () {
  if (!voucherData.value || !voucherData.value.entries) return 0
  return voucherData.value.entries.reduce(function (sum, e) { return sum + (Number(e.debitAmount) || 0) }, 0)
})

var totalCredit = computed(function () {
  if (!voucherData.value || !voucherData.value.entries) return 0
  return voucherData.value.entries.reduce(function (sum, e) { return sum + (Number(e.creditAmount) || 0) }, 0)
})

function handlePreview() {
  if (!voucherDefId.value) {
    ElMessage.warning('请先选择凭证模板')
    return
  }
  if (!voucherDate.value) {
    ElMessage.warning('请先选择凭证日期')
    return
  }

  // Check duplicate
  var proceed = true
  voucherRecordApi.checkDuplicate(voucherDefId.value, voucherDate.value).then(function (dupRes) {
    if (dupRes.data === true) {
      return ElMessageBox.confirm(
        '该凭证在所选日期已有结转记录，是否继续？',
        '提示',
        { type: 'warning' }
      )
    }
  }).then(function () {
    // confirmed or no duplicate
  }).catch(function () {
    proceed = false
  }).finally(function () {
    if (!proceed) return
    previewLoading.value = true
    voucherGenerateApi.preview({
      voucherDefId: voucherDefId.value,
      voucherDate: voucherDate.value
    }).then(function (res) {
      voucherData.value = res.data || null
      if (voucherData.value && voucherData.value.entries && voucherData.value.entries.length > 0) {
        ElMessage.success('预览成功')
      } else {
        ElMessage.info('预览结果为空，请检查凭证SQL配置')
      }
    }).catch(function (e) {
      console.error('Preview failed:', e)
    }).finally(function () {
      previewLoading.value = false
    })
  })
}

function handleGenerate(upload) {
  if (!voucherDefId.value) {
    ElMessage.warning('请先选择凭证模板')
    return
  }
  if (!voucherDate.value) {
    ElMessage.warning('请先选择凭证日期')
    return
  }

  var confirmPromise = Promise.resolve()
  if (upload) {
    confirmPromise = ElMessageBox.confirm(
      '即将生成并上传凭证至ERP系统，借方合计：' + formatMoney(totalDebit.value) + '，贷方合计：' + formatMoney(totalCredit.value) + '，是否确认？',
      '确认上传至ERP',
      { type: 'info' }
    )
  }

  confirmPromise.then(function () {
    generateLoading.value = true
    return voucherGenerateApi.generate({
      voucherDefId: voucherDefId.value,
      voucherDate: voucherDate.value,
      upload: upload
    })
  }).then(function (res) {
    ElMessage.success(upload ? '生成并上传成功' : '凭证生成成功')
    if (res.data) {
      // If response contains voucherData, update preview
      if (res.data.entries) {
        voucherData.value = res.data
      }
      // Track record ID for upload-to-ERP button
      if (res.data.recordId) {
        lastRecordId.value = res.data.recordId
      }
    }
  }).catch(function (e) {
    if (e !== 'cancel') {
      console.error('Generate failed:', e)
    }
  }).finally(function () {
    generateLoading.value = false
  })
}

function handleUploadToErp() {
  if (!lastRecordId.value) {
    ElMessage.warning('请先生成凭证')
    return
  }
  ElMessageBox.confirm(
    '即将上传凭证至ERP系统，借方合计：' + formatMoney(totalDebit.value) + '，贷方合计：' + formatMoney(totalCredit.value) + '，是否确认？',
    '确认上传至ERP',
    { type: 'info' }
  ).then(function () {
    uploadLoading.value = true
    return voucherGenerateApi.upload(lastRecordId.value)
  }).then(function () {
    ElMessage.success('上传成功')
  }).catch(function (e) {
    if (e !== 'cancel') {
      console.error('Upload failed:', e)
    }
  }).finally(function () {
    uploadLoading.value = false
  })
}

function handleDownloadXml() {
  if (!voucherData.value) return
  // Build a simple XML from voucherData
  var lines = []
  lines.push('<?xml version="1.0" encoding="UTF-8"?>')
  lines.push('<voucher>')
  if (voucherData.value.header) {
    lines.push('  <header>')
    var h = voucherData.value.header
    if (h.voucherDate) lines.push('    <voucherDate>' + h.voucherDate + '</voucherDate>')
    if (h.companyCode) lines.push('    <companyCode>' + h.companyCode + '</companyCode>')
    if (h.companyName) lines.push('    <companyName>' + h.companyName + '</companyName>')
    if (h.maker) lines.push('    <maker>' + h.maker + '</maker>')
    if (h.voucherKind) lines.push('    <voucherKind>' + h.voucherKind + '</voucherKind>')
    lines.push('  </header>')
  }
  if (voucherData.value.entries && voucherData.value.entries.length) {
    lines.push('  <entries>')
    voucherData.value.entries.forEach(function (entry) {
      lines.push('    <entry>')
      lines.push('      <detailIndex>' + entry.detailIndex + '</detailIndex>')
      if (entry.subjectCode) lines.push('      <subjectCode>' + entry.subjectCode + '</subjectCode>')
      if (entry.subjectName) lines.push('      <subjectName>' + entry.subjectName + '</subjectName>')
      if (entry.summary) lines.push('      <summary>' + escapeXml(entry.summary) + '</summary>')
      lines.push('      <debitAmount>' + (entry.debitAmount || 0) + '</debitAmount>')
      lines.push('      <creditAmount>' + (entry.creditAmount || 0) + '</creditAmount>')
      lines.push('    </entry>')
    })
    lines.push('  </entries>')
  }
  lines.push('</voucher>')

  var blob = new Blob([lines.join('\n')], { type: 'application/xml;charset=utf-8' })
  var url = URL.createObjectURL(blob)
  var a = document.createElement('a')
  a.href = url
  a.download = 'voucher_' + (voucherDate.value || 'preview') + '.xml'
  a.click()
  URL.revokeObjectURL(url)
}

function escapeXml(str) {
  return String(str || '')
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;')
}

// -- Helpers --

function formatMoney(val) {
  var n = Number(val) || 0
  return '\u00A5' + n.toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
}

function getErpLabel(type) {
  var map = { NC: '用友NC', KINGDEE: '金蝶', SAP: 'SAP' }
  return map[type] || type || '-'
}

function getErpTagType(type) {
  var map = { NC: '', KINGDEE: 'warning', SAP: 'success' }
  return map[type] || 'info'
}
</script>

<style lang="scss" scoped>
.voucher-generate-page {
  padding: 20px;
}

.page-header {
  display: flex;
  align-items: baseline;
  gap: 12px;
  margin-bottom: 16px;
}

.page-title {
  font-size: var(--font-size-page-title);
  font-weight: var(--font-weight-bold);
  color: var(--text-primary);
  margin: 0;
}

.page-subtitle {
  font-size: 13px;
  color: var(--text-secondary);
}

.generate-layout {
  display: flex;
  gap: 16px;
  min-height: calc(100vh - 160px);
}

.left-panel {
  width: 340px;
  flex-shrink: 0;
}

.right-panel {
  flex: 1;
  min-width: 0;
}

.panel-card {
  background: var(--bg-card);
  border: 1px solid var(--border-base);
  border-radius: var(--radius-lg);
  padding: 16px;
  height: 100%;
}

.panel-title {
  font-size: 15px;
  font-weight: 600;
  color: var(--text-primary);
  margin: 0 0 16px 0;
}

.panel-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 16px;
}

.panel-header .panel-title {
  margin-bottom: 0;
}

.param-form {
  margin-bottom: 20px;
}

.action-bar {
  display: grid;
  grid-template-columns: 1fr;
  gap: 10px;
}

.summary-info {
  display: flex;
  gap: 20px;
  font-size: 13px;
}

.summary-item {
  color: var(--text-secondary);
}

.header-info {
  margin-bottom: 16px;
}

.mono {
  font-family: var(--font-family-number);
}

.text-danger { color: var(--danger); }
.text-success { color: var(--success); }
</style>

<style lang="scss">
.voucher-generate-page .action-bar {
  display: grid !important;
  grid-template-columns: 1fr !important;
  gap: 10px !important;
}
.voucher-generate-page .action-bar .el-button {
  width: 100% !important;
  margin-left: 0 !important;
}
.voucher-generate-page .action-bar .el-button + .el-button {
  margin-left: 0 !important;
}
</style>
