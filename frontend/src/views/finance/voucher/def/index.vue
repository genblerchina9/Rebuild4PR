<template>
  <div class="voucher-def-page page-container">

    <!-- ==================== 列表视图 ==================== -->
    <template v-if="!editMode">
      <!-- Page Header -->
      <div class="page-header">
        <div class="page-header-left">
          <h1 class="page-title">凭证定义</h1>
        </div>
        <div class="page-header-right">
          <el-button type="primary" @click="handleAdd">
            <Icon name="Plus" :size="16" style="margin-right: 4px" />
            新增凭证
          </el-button>
        </div>
      </div>

      <!-- Filter Card -->
      <div class="filter-card">
        <el-form :inline="true" :model="filters" class="filter-form">
          <el-form-item label="凭证名称">
            <el-input v-model="filters.name" clearable placeholder="请输入" style="width: 180px" />
          </el-form-item>
          <el-form-item label="ERP类型">
            <el-select v-model="filters.erpType" clearable placeholder="全部" style="width: 130px">
              <el-option label="用友NC" value="NC" />
              <el-option label="金蝶" value="KINGDEE" />
              <el-option label="SAP" value="SAP" />
            </el-select>
          </el-form-item>
          <el-form-item label="状态">
            <el-select v-model="filters.status" clearable placeholder="全部" style="width: 110px">
              <el-option label="启用" :value="1" />
              <el-option label="停用" :value="0" />
            </el-select>
          </el-form-item>
          <el-form-item>
            <el-button type="primary" @click="loadData">
              <Icon name="Search" :size="16" />
              查询
            </el-button>
            <el-button @click="resetFilters">重置</el-button>
          </el-form-item>
        </el-form>
      </div>

      <!-- Data Table -->
      <div class="data-card">
        <el-table :data="records" border size="small" v-loading="loading">
          <el-table-column label="凭证名称" prop="name" min-width="160" />
          <el-table-column label="凭证类别" width="120">
            <template #default="{ row }">
              <el-tag size="small" round>
                {{ row.type === 0 ? '记帐凭证' : '付款凭证' }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column label="ERP类型" width="100">
            <template #default="{ row }">
              <el-tag :type="getErpTagType(row.erpType)" size="small" round>
                {{ getErpLabel(row.erpType) }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column label="分录数" width="80" align="center">
            <template #default="{ row }">
              <span class="entry-count">{{ row.entryCount != null ? row.entryCount : '-' }}</span>
            </template>
          </el-table-column>
          <el-table-column label="状态" width="100">
            <template #default="{ row }">
              <el-switch
                :model-value="row.status === 1"
                @change="(val) => handleStatusChange(row, val)"
                active-text="启用"
                inactive-text="停用"
                inline-prompt
                size="small"
              />
            </template>
          </el-table-column>
          <el-table-column label="分组上传字段" prop="groupField" width="140">
            <template #default="{ row }">
              {{ row.groupField || '-' }}
            </template>
          </el-table-column>
          <el-table-column label="凭证说明" prop="illustration" min-width="200" show-overflow-tooltip />
          <el-table-column label="操作" width="180" fixed="right">
            <template #default="{ row }">
              <div class="op-cell">
                <el-button type="primary" size="small" link @click="handleEdit(row)">编辑</el-button>
                <el-button type="warning" size="small" link @click="handleAuth(row)">权限</el-button>
                <el-button type="danger" size="small" link @click="handleDelete(row)">删除</el-button>
              </div>
            </template>
          </el-table-column>
        </el-table>

        <!-- Pagination -->
        <div class="pagination-wrap">
          <el-pagination
            v-model:current-page="pagination.page"
            v-model:page-size="pagination.size"
            :total="pagination.total"
            :page-sizes="[20, 50, 100]"
            layout="total, sizes, prev, pager, next"
            @size-change="loadData"
            @current-change="loadData"
          />
        </div>
      </div>
    </template>

    <!-- ==================== 全页面编辑视图 ==================== -->
    <template v-else>
      <!-- 顶部操作栏 -->
      <div class="edit-topbar">
        <div class="edit-topbar-left">
          <el-button @click="handleBack">
            <Icon name="ArrowLeft" :size="16" style="margin-right: 4px" />
            返回列表
          </el-button>
          <h2 class="edit-title">{{ isEdit ? '编辑凭证' : '新增凭证' }}</h2>
        </div>
        <div class="edit-topbar-right">
          <el-button @click="handleBack">取消</el-button>
          <el-button type="primary" :loading="submitLoading" @click="handleSubmit">
            <Icon name="Save" :size="16" style="margin-right: 4px" />
            保存
          </el-button>
        </div>
      </div>

      <!-- 编辑内容区 -->
      <div class="edit-body">
        <el-form ref="formRef" :model="form" :rules="formRules" label-width="110px">

          <!-- 基本信息 -->
          <div class="edit-section">
            <div class="section-header">
              <h4 class="section-title">基本信息</h4>
            </div>
            <div class="section-body">
              <el-row :gutter="20">
                <el-col :span="8">
                  <el-form-item label="凭证名称" prop="name">
                    <el-input v-model="form.name" placeholder="请输入凭证名称" />
                  </el-form-item>
                </el-col>
                <el-col :span="8">
                  <el-form-item label="凭证类别" prop="type">
                    <el-select v-model="form.type" :teleported="false" style="width: 100%">
                      <el-option label="记帐凭证" :value="0" />
                      <el-option label="付款凭证" :value="1" />
                    </el-select>
                  </el-form-item>
                </el-col>
                <el-col :span="8">
                  <el-form-item label="ERP类型" prop="erpType">
                    <el-select v-model="form.erpType" :teleported="false" style="width: 100%">
                      <el-option label="用友NC" value="NC" />
                      <el-option label="金蝶" value="KINGDEE" />
                      <el-option label="SAP" value="SAP" />
                    </el-select>
                  </el-form-item>
                </el-col>
              </el-row>
              <el-row :gutter="20">
                <el-col :span="8">
                  <el-form-item label="状态">
                    <el-switch
                      v-model="form.statusValue"
                      active-text="启用"
                      inactive-text="停用"
                      inline-prompt
                    />
                  </el-form-item>
                </el-col>
                <el-col :span="8">
                  <el-form-item label="自动抛转">
                    <div style="display: flex; align-items: center; gap: 8px">
                      <el-switch
                        v-model="form.autoCastValue"
                        active-text="是"
                        inactive-text="否"
                        inline-prompt
                      />
                      <template v-if="form.autoCastValue">
                        <span class="cast-label">每月</span>
                        <el-input-number v-model="form.castDay" :min="1" :max="28" controls-position="right" style="width: 80px" />
                        <span class="cast-label">日</span>
                        <el-input-number v-model="form.castHour" :min="0" :max="23" controls-position="right" style="width: 80px" />
                        <span class="cast-label">时</span>
                      </template>
                    </div>
                  </el-form-item>
                </el-col>
                <el-col :span="8">
                  <el-form-item label="分组上传字段">
                    <el-input v-model="form.groupField" placeholder="留空则普通模式" />
                  </el-form-item>
                </el-col>
              </el-row>
              <el-row :gutter="20">
                <el-col :span="16">
                  <el-form-item label="凭证说明">
                    <el-input
                      v-model="form.illustration"
                      type="textarea"
                      :rows="2"
                      placeholder="请输入凭证说明"
                    />
                  </el-form-item>
                </el-col>
              </el-row>
            </div>
          </div>

          <!-- 分录定义 -->
          <div class="edit-section">
            <div class="section-header">
              <h4 class="section-title">分录定义</h4>
              <el-button type="primary" size="small" @click="addEntry">
                <Icon name="Plus" :size="14" style="margin-right: 4px" />
                添加分录
              </el-button>
            </div>
            <div class="section-body" style="padding: 0;">
              <div v-if="form.entries.length === 0" class="entry-empty">
                <Icon name="FileText" :size="32" style="color: var(--text-quaternary)" />
                <p>暂无分录，请点击上方按钮添加</p>
              </div>

              <table v-else class="entry-table">
                <thead>
                  <tr>
                    <th style="width:40px;text-align:center"></th>
                    <th style="width:50px;text-align:center">#</th>
                    <th style="width:140px">分录名称</th>
                    <th style="width:80px;text-align:center">方向</th>
                    <th style="width:120px">科目代码</th>
                    <th style="min-width:150px">摘要</th>
                    <th style="width:90px;text-align:center">SQL类型</th>
                    <th style="width:260px">SQL语句</th>
                    <th style="width:50px;text-align:center">操作</th>
                  </tr>
                </thead>
                <tbody>
                  <template v-for="(entry, index) in form.entries" :key="entry.entryInx">
                    <!-- 数据行 -->
                    <tr
                      :class="{
                        'row-expanded': expandedEntryIndex === index,
                        'drag-over-top': dragOverIndex === index && dragPosition === 'top',
                        'drag-over-bottom': dragOverIndex === index && dragPosition === 'bottom',
                        'dragging': dragIndex === index
                      }"
                      class="entry-data-row"
                      draggable="true"
                      @dragstart="onDragStart(index, $event)"
                      @dragend="onDragEnd"
                      @dragover="onDragOver(index, $event)"
                      @dragleave="onDragLeave(index)"
                      @drop="onDrop(index, $event)"
                    >
                      <td style="text-align:center" class="drag-cell">
                        <span class="drag-handle" title="拖拽排序">
                          <Icon name="GripVertical" :size="16" />
                        </span>
                      </td>
                      <td style="text-align:center">{{ index + 1 }}</td>
                      <td>
                        <el-input v-model="entry.entryName" placeholder="分录名称" size="small" />
                      </td>
                      <td style="text-align:center">
                        <el-tag
                          :type="entry.debitCredit === 1 ? 'warning' : 'primary'"
                          size="small"
                          round
                          @click="entry.debitCredit = entry.debitCredit === 0 ? 1 : 0"
                          style="cursor: pointer"
                        >
                          {{ entry.debitCredit === 0 ? '借' : '贷' }}
                        </el-tag>
                      </td>
                      <td>
                        <el-input v-model="entry.subject" placeholder="科目代码" size="small" />
                      </td>
                      <td>
                        <el-input v-model="entry.summary" placeholder="摘要" size="small" />
                      </td>
                      <td style="text-align:center">
                        <el-tag size="small" type="primary" round @click="entry.sqlType = entry.sqlType === 'S' ? 'U' : 'S'" style="cursor: pointer">
                          {{ entry.sqlType === 'S' ? '查询' : '更新' }}
                        </el-tag>
                      </td>
                      <td>
                        <div class="sql-cell" @click="toggleExpand(index)">
                          <span v-if="entry.vcSql" class="sql-preview">{{ entry.vcSql }}</span>
                          <span v-else class="sql-empty">暂无SQL，点击编辑</span>
                          <el-button type="primary" size="small" link>
                            {{ expandedEntryIndex === index ? '收起 ▲' : '编辑SQL ▼' }}
                          </el-button>
                        </div>
                      </td>
                      <td style="text-align:center">
                        <el-button type="danger" size="small" link @click="removeEntry(index)">
                          <Icon name="Trash2" :size="14" />
                        </el-button>
                      </td>
                    </tr>
                    <!-- SQL展开行 -->
                    <tr v-if="expandedEntryIndex === index" class="sql-expand-row">
                      <td colspan="9">
                        <div class="sql-expand-area">
                          <div class="sql-expand-bar">
                            <span class="sql-expand-label">
                              分录 #{{ index + 1 }} · {{ entry.entryName || '未命名' }} · SQL编辑
                            </span>
                            <div class="sql-expand-actions">
                              <el-button size="small" @click="openSqlMaximize(index)">
                                <Icon name="Maximize2" :size="14" style="margin-right: 4px" />
                                放大编辑
                              </el-button>
                              <el-button size="small" @click="expandedEntryIndex = -1">收起</el-button>
                            </div>
                          </div>
                          <el-input
                            type="textarea"
                            v-model="entry.vcSql"
                            placeholder="请输入取值SQL语句"
                            :rows="10"
                            resize="vertical"
                            class="sql-editor-wrap"
                          />
                        </div>
                      </td>
                    </tr>
                  </template>
                </tbody>
              </table>

              <!-- 拖拽排序 - 移动上下按钮 -->
              <div v-if="form.entries.length > 1" class="drag-hint">
                <span class="drag-hint-text">
                  <Icon name="GripVertical" :size="14" style="margin-right: 4px" />
                  拖拽左侧手柄可调整分录顺序，也可使用上下移动：
                </span>
                <template v-for="(entry, idx) in form.entries" :key="'move-' + entry.entryInx">
                  <span v-if="form.entries.length > 1" class="drag-move-btns">
                    <el-button size="small" :disabled="idx === 0" @click="moveEntry(idx, -1)">
                      <Icon name="ArrowUp" :size="12" />
                    </el-button>
                    <el-button size="small" :disabled="idx === form.entries.length - 1" @click="moveEntry(idx, 1)">
                      <Icon name="ArrowDown" :size="12" />
                    </el-button>
                    <span class="drag-move-label">{{ entry.entryName || '分录#' + (idx + 1) }}</span>
                  </span>
                </template>
              </div>
            </div>
          </div>
        </el-form>
      </div>
    </template>

    <!-- SQL放大编辑弹窗 -->
    <el-dialog
      v-model="sqlMaximizeVisible"
      :title="'SQL编辑 - 分录 #' + (sqlMaximizeIndex + 1) + ' · ' + (form.entries[sqlMaximizeIndex]?.entryName || '')"
      width="90%"
      destroy-on-close
      class="sql-maximize-dialog"
      append-to-body
    >
      <el-input
        type="textarea"
        v-model="sqlMaximizeContent"
        placeholder="请输入取值SQL语句"
        class="sql-editor-lg"
        :autosize="false"
        resize="none"
      />
      <template #footer>
        <el-button @click="sqlMaximizeVisible = false">关闭</el-button>
      </template>
    </el-dialog>

    <!-- Auth Dialog (保持弹窗不变) -->
    <el-dialog
      v-model="authDialogVisible"
      title="操作权限配置"
      width="560px"
      destroy-on-close
      class="voucher-auth-dialog"
    >
      <div class="auth-tip">
        配置允许操作凭证「<strong>{{ authVoucherName }}</strong>」的用户列表
      </div>
      <div class="auth-toolbar">
        <el-button type="primary" size="small" @click="showUserSelector = true">
          <Icon name="UserPlus" :size="14" style="margin-right: 4px" />
          添加用户
        </el-button>
      </div>
      <el-table :data="authUsers" border size="small" v-loading="authLoading" max-height="400">
        <el-table-column label="用户ID" prop="userId" width="100" />
        <el-table-column label="用户名称" prop="userName" min-width="160" />
        <el-table-column label="授权时间" prop="createTime" width="170" />
        <el-table-column label="操作" width="70" align="center">
          <template #default="{ $index }">
            <el-button type="danger" size="small" link @click="removeAuthUser($index)">
              <Icon name="Trash2" :size="14" />
            </el-button>
          </template>
        </el-table-column>
      </el-table>

      <!-- User Selector Dialog (nested) -->
      <el-dialog
        v-model="showUserSelector"
        title="选择用户"
        width="480px"
        append-to-body
        destroy-on-close
      >
        <el-form :inline="true" class="filter-form">
          <el-form-item>
            <el-input v-model="userKeyword" clearable placeholder="搜索用户名/姓名" style="width: 220px" @keyup.enter="searchUsers" />
          </el-form-item>
          <el-form-item>
            <el-button type="primary" @click="searchUsers">查询</el-button>
          </el-form-item>
        </el-form>
        <el-table :data="userOptions" border size="small" max-height="300" v-loading="userSearchLoading"
          @selection-change="handleUserSelectChange" ref="userTableRef">
          <el-table-column type="selection" width="50" />
          <el-table-column label="用户名" prop="username" min-width="120" />
          <el-table-column label="姓名" prop="nickname" min-width="120" />
        </el-table>
        <template #footer>
          <el-button @click="showUserSelector = false">取消</el-button>
          <el-button type="primary" :disabled="selectedUsers.length === 0" @click="confirmAddUsers">
            确认添加 ({{ selectedUsers.length }})
          </el-button>
        </template>
      </el-dialog>

      <template #footer>
        <el-button @click="authDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="authSaveLoading" @click="saveAuth">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { voucherDefApi } from '@/api/finance/voucherDef'
import { voucherAuthApi } from '@/api/finance/voucherAuth'
import { userApi } from '@/api/system/user'

var loading = ref(false)
var submitLoading = ref(false)
var records = ref([])
var editMode = ref(false)
var isEdit = ref(false)
var formRef = ref(null)
var expandedEntryIndex = ref(-1)
var sqlMaximizeVisible = ref(false)
var sqlMaximizeIndex = ref(0)
var dragIndex = ref(-1)
var dragOverIndex = ref(-1)
var dragPosition = ref('')
var sqlMaximizeIndex = ref(0)

var filters = reactive({
  name: '',
  erpType: '',
  status: ''
})

var pagination = reactive({
  page: 1,
  size: 20,
  total: 0
})

var form = reactive({
  id: null,
  name: '',
  type: 0,
  erpType: 'NC',
  statusValue: true,
  autoCastValue: false,
  castDay: 1,
  castHour: 0,
  groupField: '',
  illustration: '',
  remark: '',
  entries: []
})

var formRules = {
  name: [{ required: true, message: '请输入凭证名称', trigger: 'blur' }],
  type: [{ required: true, message: '请选择凭证类别', trigger: 'change' }],
  erpType: [{ required: true, message: '请选择ERP类型', trigger: 'change' }]
}

onMounted(function () {
  loadData()
})

function loadData() {
  loading.value = true
  var params = {
    page: pagination.page,
    size: pagination.size,
    name: filters.name || undefined,
    erpType: filters.erpType || undefined,
    status: filters.status !== '' ? filters.status : undefined
  }
  voucherDefApi.getPage(params).then(function (res) {
    var data = res.data
    records.value = data?.records || []
    pagination.total = Number(data?.total) || 0
  }).catch(function (e) {
    console.error('Failed to load voucher defs:', e)
    ElMessage.error('获取凭证列表失败')
  }).finally(function () {
    loading.value = false
  })
}

function resetFilters() {
  filters.name = ''
  filters.erpType = ''
  filters.status = ''
  pagination.page = 1
  loadData()
}

function createEmptyEntry() {
  return {
    id: null,
    entryInx: form.entries.length + 1,
    entryName: '',
    debitCredit: 0,
    subject: '',
    summary: '',
    vcSql: '',
    sqlType: 'S'
  }
}

function addEntry() {
  form.entries.push(createEmptyEntry())
  expandedEntryIndex.value = form.entries.length - 1
}

function removeEntry(index) {
  form.entries.splice(index, 1)
  if (expandedEntryIndex.value === index) {
    expandedEntryIndex.value = -1
  } else if (expandedEntryIndex.value > index) {
    expandedEntryIndex.value--
  }
  for (var i = 0; i < form.entries.length; i++) {
    form.entries[i].entryInx = i + 1
  }
}

function moveEntry(index, direction) {
  var targetIndex = index + direction
  if (targetIndex < 0 || targetIndex >= form.entries.length) return
  var temp = form.entries[index]
  form.entries.splice(index, 1)
  form.entries.splice(targetIndex, 0, temp)
  if (expandedEntryIndex.value === index) {
    expandedEntryIndex.value = targetIndex
  } else if (expandedEntryIndex.value === targetIndex) {
    expandedEntryIndex.value = index
  }
  for (var i = 0; i < form.entries.length; i++) {
    form.entries[i].entryInx = i + 1
  }
}

// ---- Native HTML5 Drag & Drop ----

function onDragStart(index, e) {
  dragIndex.value = index
  e.dataTransfer.effectAllowed = 'move'
  e.dataTransfer.setData('text/plain', String(index))
  // 设置一个小的拖拽图像（可选）
  if (e.target && e.target.parentElement) {
    e.dataTransfer.setDragImage(e.target.parentElement, 20, 20)
  }
}

function onDragOver(index, e) {
  e.preventDefault()
  e.dataTransfer.dropEffect = 'move'
  if (dragIndex.value === index) return
  // 根据鼠标在行内的位置判断插入上方还是下方
  var rect = e.currentTarget.getBoundingClientRect()
  var midY = rect.top + rect.height / 2
  dragOverIndex.value = index
  dragPosition.value = e.clientY < midY ? 'top' : 'bottom'
}

function onDragLeave(index) {
  if (dragOverIndex.value === index) {
    dragOverIndex.value = -1
    dragPosition.value = ''
  }
}

function onDrop(index, e) {
  e.preventDefault()
  var from = dragIndex.value
  if (from < 0 || from === index) {
    resetDragState()
    return
  }
  // 计算目标位置
  var to = dragPosition.value === 'top' ? index : index + 1
  if (from < to) to--  // 移除自身后偏移
  // 执行移动
  var item = form.entries.splice(from, 1)[0]
  form.entries.splice(to, 0, item)
  // 更新展开状态
  expandedEntryIndex.value = -1
  // 更新序号
  for (var i = 0; i < form.entries.length; i++) {
    form.entries[i].entryInx = i + 1
  }
  resetDragState()
}

function onDragEnd() {
  resetDragState()
}

function resetDragState() {
  dragIndex.value = -1
  dragOverIndex.value = -1
  dragPosition.value = ''
}

function toggleExpand(index) {
  expandedEntryIndex.value = expandedEntryIndex.value === index ? -1 : index
}

function openSqlMaximize(index) {
  sqlMaximizeIndex.value = index
  sqlMaximizeVisible.value = true
}

var sqlMaximizeContent = computed({
  get: function () {
    var entry = form.entries[sqlMaximizeIndex.value]
    return entry ? entry.vcSql : ''
  },
  set: function (val) {
    var entry = form.entries[sqlMaximizeIndex.value]
    if (entry) entry.vcSql = val
  }
})

function resetForm() {
  form.id = null
  form.name = ''
  form.type = 0
  form.erpType = 'NC'
  form.statusValue = true
  form.autoCastValue = false
  form.castDay = 1
  form.castHour = 0
  form.groupField = ''
  form.illustration = ''
  form.remark = ''
  form.entries = []
  expandedEntryIndex.value = -1
}

function handleAdd() {
  isEdit.value = false
  resetForm()
  editMode.value = true
}

function handleEdit(row) {
  isEdit.value = true
  voucherDefApi.getDetail(row.id).then(function (res) {
    var d = res.data || {}
    var def = d.voucherDef || {}
    var entries = d.entryDefs || []
    form.id = def.id
    form.name = def.name || ''
    form.type = def.type ?? 0
    form.erpType = def.erpType || 'NC'
    form.statusValue = def.status === 1
    form.autoCastValue = def.autoCast === 1
    form.castDay = def.castDay ?? 1
    form.castHour = def.castHour ?? 0
    form.groupField = def.groupField || ''
    form.illustration = def.illustration || ''
    form.remark = def.remark || ''
    form.entries = entries.map(function (e, idx) {
      return {
        id: e.id,
        entryInx: idx + 1,
        entryName: e.entryName || '',
        debitCredit: e.debitCredit ?? 0,
        subject: e.subject || '',
        summary: e.summary || '',
        vcSql: e.vcSql || '',
        sqlType: e.sqlType || 'S'
      }
    })
    expandedEntryIndex.value = -1
    editMode.value = true
  }).catch(function (e) {
    console.error('Failed to get detail:', e)
    ElMessage.error('获取详情失败')
  })
}

function handleBack() {
  editMode.value = false
  loadData()
}

function handleSubmit() {
  formRef.value?.validate().then(function () {
    submitLoading.value = true
    var payload = {
      name: form.name,
      type: form.type,
      erpType: form.erpType,
      status: form.statusValue ? 1 : 0,
      autoCast: form.autoCastValue ? 1 : 0,
      castDay: form.autoCastValue ? form.castDay : null,
      castHour: form.autoCastValue ? form.castHour : null,
      hSql: '',
      groupField: form.groupField || null,
      illustration: form.illustration || null,
      remark: form.remark || null,
      entries: form.entries.map(function (e, idx) {
        return {
          id: e.id,
          entryInx: idx + 1,
          entryName: e.entryName,
          debitCredit: e.debitCredit,
          subject: e.subject,
          summary: e.summary,
          vcSql: e.vcSql,
          sqlType: e.sqlType
        }
      })
    }
    var promise
    if (isEdit.value) {
      payload.id = form.id
      promise = voucherDefApi.update(payload)
    } else {
      promise = voucherDefApi.create(payload)
    }
    promise.then(function () {
      ElMessage.success(isEdit.value ? '修改成功' : '创建成功')
      editMode.value = false
      loadData()
    }).catch(function (e) {
      console.error('Failed to submit:', e)
    }).finally(function () {
      submitLoading.value = false
    })
  }).catch(function () {
    // validation failed
  })
}

function handleStatusChange(row, val) {
  voucherDefApi.getDetail(row.id).then(function (res) {
    var d = res.data || {}
    var def = d.voucherDef || {}
    var entries = d.entryDefs || []
    var payload = {
      id: row.id,
      name: def.name || row.name,
      type: def.type != null ? def.type : row.type,
      erpType: def.erpType || row.erpType,
      status: val ? 1 : 0,
      autoCast: def.autoCast != null ? def.autoCast : 0,
      castDay: def.castDay || null,
      castHour: def.castHour || null,
      hSql: def.hSql || '',
      groupField: def.groupField || null,
      illustration: def.illustration || null,
      remark: def.remark || null,
      entries: entries.map(function (e, idx) {
        return {
          id: e.id,
          entryInx: idx + 1,
          entryName: e.entryName || '',
          debitCredit: e.debitCredit != null ? e.debitCredit : 0,
          subject: e.subject || '',
          summary: e.summary || '',
          vcSql: e.vcSql || '',
          sqlType: e.sqlType || 'S'
        }
      })
    }
    return voucherDefApi.update(payload)
  }).then(function () {
    ElMessage.success(val ? '已启用' : '已停用')
    loadData()
  }).catch(function (e) {
    console.error('Failed to change status:', e)
  })
}

function handleDelete(row) {
  ElMessageBox.confirm(
    '确定要删除凭证定义"' + row.name + '"吗？',
    '删除确认',
    { type: 'warning' }
  ).then(function () {
    return voucherDefApi.delete(row.id)
  }).then(function () {
    ElMessage.success('删除成功')
    loadData()
  }).catch(function () {
    // cancelled or error
  })
}

// -- Helpers --

function getErpLabel(type) {
  var map = { NC: '用友NC', KINGDEE: '金蝶', SAP: 'SAP' }
  return map[type] || type || '-'
}

function getErpTagType(type) {
  var map = { NC: '', KINGDEE: 'warning', SAP: 'success' }
  return map[type] || 'info'
}

// =========== Auth Management ===========

var authDialogVisible = ref(false)
var authVoucherId = ref(null)
var authVoucherName = ref('')
var authUsers = ref([])
var authLoading = ref(false)
var authSaveLoading = ref(false)

var showUserSelector = ref(false)
var userKeyword = ref('')
var userOptions = ref([])
var userSearchLoading = ref(false)
var selectedUsers = ref([])
var userTableRef = ref(null)

function handleAuth(row) {
  authVoucherId.value = row.id
  authVoucherName.value = row.name
  authUsers.value = []
  authDialogVisible.value = true
  authLoading.value = true
  voucherAuthApi.listByVoucherId(row.id).then(function (res) {
    authUsers.value = (res.data || []).map(function (u) {
      return { userId: String(u.userId), userName: u.userName, createTime: u.createTime }
    })
  }).catch(function (e) {
    console.error('Failed to load auth:', e)
    ElMessage.error('获取权限列表失败')
  }).finally(function () {
    authLoading.value = false
  })
}

function removeAuthUser(index) {
  authUsers.value.splice(index, 1)
}

function searchUsers() {
  userSearchLoading.value = true
  var params = { page: 1, size: 50 }
  if (userKeyword.value) {
    params.keyword = userKeyword.value
  }
  userApi.getUserList(params).then(function (res) {
    var list = res.data?.records || res.data || []
    var existIds = {}
    for (var i = 0; i < authUsers.value.length; i++) {
      existIds[String(authUsers.value[i].userId)] = true
    }
    userOptions.value = list.filter(function (u) {
      return !existIds[String(u.id)]
    })
  }).catch(function (e) {
    console.error('Failed to search users:', e)
    ElMessage.error('查询用户失败')
  }).finally(function () {
    userSearchLoading.value = false
  })
}

function handleUserSelectChange(selection) {
  selectedUsers.value = selection
}

function confirmAddUsers() {
  for (var i = 0; i < selectedUsers.value.length; i++) {
    var u = selectedUsers.value[i]
    authUsers.value.push({
      userId: String(u.id),
      userName: u.nickname || u.username || ''
    })
  }
  showUserSelector.value = false
  selectedUsers.value = []
}

function saveAuth() {
  authSaveLoading.value = true
  var data = {
    voucherId: authVoucherId.value,
    authList: authUsers.value.map(function (u) {
      return { userId: u.userId, userName: u.userName }
    })
  }
  voucherAuthApi.batchSave(data).then(function () {
    ElMessage.success('权限保存成功')
    authDialogVisible.value = false
  }).catch(function (e) {
    console.error('Failed to save auth:', e)
    ElMessage.error('保存权限失败')
  }).finally(function () {
    authSaveLoading.value = false
  })
}
</script>

<style lang="scss" scoped>
.voucher-def-page {
  padding: 20px;
}

/* ---- 列表视图 ---- */
.page-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 16px;
}

.page-title {
  font-size: var(--font-size-page-title);
  font-weight: var(--font-weight-bold);
  color: var(--text-primary);
}

.filter-card {
  background: var(--bg-card);
  border: 1px solid var(--border-base);
  border-radius: var(--radius-lg);
  padding: 16px;
  margin-bottom: 16px;
}

.filter-form {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.data-card {
  background: var(--bg-card);
  border: 1px solid var(--border-base);
  border-radius: var(--radius-lg);
  padding: 16px;
}

.pagination-wrap {
  display: flex;
  justify-content: flex-end;
  margin-top: 16px;
}

.op-cell {
  display: inline-flex;
  align-items: center;
  gap: 4px;
}

.entry-count {
  color: var(--primary);
  font-weight: 600;
}

/* ---- 全页面编辑视图 ---- */
.voucher-def-page:has(.edit-topbar) {
  display: flex;
  flex-direction: column;
  min-height: 100%;
}

.edit-topbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding-bottom: 16px;
  margin-bottom: 20px;
  border-bottom: 1px solid var(--border-base);
}

.edit-topbar-left {
  display: flex;
  align-items: center;
  gap: 16px;
}

.edit-title {
  font-size: 18px;
  font-weight: 600;
  color: var(--text-primary);
  margin: 0;
}

.edit-topbar-right {
  display: flex;
  align-items: center;
  gap: 8px;
}

.edit-body {
  width: 100%;
  flex: 1;
  display: flex;
  flex-direction: column;
}

.edit-body :deep(.el-form) {
  flex: 1;
  display: flex;
  flex-direction: column;
}

/* 最后一个 edit-section 撑满剩余高度 */
.edit-body :deep(.el-form > .edit-section:last-child) {
  flex: 1;
  display: flex;
  flex-direction: column;
}

.edit-body :deep(.el-form > .edit-section:last-child > .section-body) {
  flex: 1;
  overflow-y: auto;
}

/* ---- 编辑区段 ---- */
.edit-section {
  background: var(--bg-card);
  border: 1px solid var(--border-base);
  border-radius: var(--radius-lg);
  margin-bottom: 20px;
}

.edit-section > .section-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 14px 20px;
  border-bottom: 1px solid var(--border-base);
}

.edit-section > .section-body {
  padding: 20px;
}

.section-title {
  font-size: 14px;
  font-weight: 600;
  color: var(--text-primary);
  padding-left: 8px;
  border-left: 3px solid var(--primary);
  margin: 0;
}

.cast-label {
  font-size: 13px;
  color: var(--text-secondary);
  white-space: nowrap;
}

/* ---- 分录表格 ---- */
.entry-empty {
  display: flex;
  flex-direction: column;
  align-items: center;
  padding: 40px 0;
  color: var(--text-quaternary);
  font-size: 13px;
  gap: 8px;
}

.entry-table {
  width: 100%;
  border-collapse: collapse;
  font-size: 13px;
  background: transparent;

  th {
    background: var(--bg-page);
    color: var(--text-secondary);
    font-weight: 600;
    padding: 10px 12px;
    text-align: left;
    border-bottom: 1px solid var(--border-base);
    white-space: nowrap;
  }

  td {
    padding: 8px 10px;
    border-bottom: 1px solid var(--border-lighter);
    vertical-align: middle;
    background: transparent;
    color: var(--text-primary);
  }

  tr:hover > td {
    background: var(--fill-color-light);
  }

  tr.row-expanded > td {
    background: var(--fill-color-light);
    border-bottom-color: transparent;
  }
}

/* el-input 表格内紧凑模式 */
.entry-table :deep(.el-input__wrapper) {
  box-shadow: none !important;
  background: transparent;
  padding: 1px 8px;

  &:hover {
    box-shadow: 0 0 0 1px var(--border-base) inset !important;
  }

  &.is-focus {
    box-shadow: 0 0 0 1px var(--primary) inset !important;
  }
}

/* SQL单元格 */
.sql-cell {
  display: flex;
  align-items: center;
  gap: 8px;
  cursor: pointer;
  min-height: 28px;
}

.sql-preview {
  flex: 1;
  font-family: Consolas, Monaco, 'Courier New', monospace;
  font-size: 12px;
  color: var(--text-primary);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.sql-empty {
  flex: 1;
  font-size: 12px;
  color: var(--text-quaternary, #c0c4cc);
  font-style: italic;
}

/* 行内操作 */
.row-ops {
  display: inline-flex;
  align-items: center;
  gap: 0;
}

/* SQL展开行 */
.sql-expand-row > td {
  padding: 0 !important;
  background: var(--fill-color-light) !important;
  border-bottom: 1px solid var(--border-base);
}

.sql-expand-area {
  padding: 12px 20px 16px;
}

.sql-expand-bar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 10px;
}

.sql-expand-label {
  font-size: 13px;
  font-weight: 500;
  color: var(--primary);
}

.sql-expand-actions {
  display: flex;
  gap: 8px;
}

/* SQL编辑器 - el-input textarea 模式 */
.sql-editor-wrap :deep(.el-textarea__inner) {
  font-family: Consolas, Monaco, 'Courier New', monospace;
  font-size: 13px;
  line-height: 1.7;
}

/* ---- 拖拽排序 ---- */
.drag-handle {
  cursor: grab;
  color: var(--text-quaternary);
  display: inline-flex;
  align-items: center;
  transition: color .2s;

  &:hover {
    color: var(--primary);
  }

  &:active {
    cursor: grabbing;
  }
}

.drag-cell {
  user-select: none;
}

.entry-data-row {
  transition: opacity .15s;
}

.entry-data-row.dragging {
  opacity: 0.35;
}

.entry-data-row.drag-over-top > td {
  border-top: 2px solid var(--primary) !important;
}

.entry-data-row.drag-over-bottom > td {
  border-bottom: 2px solid var(--primary) !important;
}

.drag-hint {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 12px;
  padding: 10px 16px;
  margin-top: 12px;
  background: var(--bg-card);
  border: 1px solid var(--border-base);
  border-radius: var(--radius-lg);
}

.drag-hint-text {
  font-size: 12px;
  color: var(--text-quaternary);
  display: inline-flex;
  align-items: center;
  margin-right: 8px;
}

.drag-move-btns {
  display: inline-flex;
  align-items: center;
  gap: 2px;

  .el-button {
    padding: 4px 6px;
  }
}

.drag-move-label {
  font-size: 12px;
  color: var(--text-secondary);
  margin-left: 4px;
  max-width: 100px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
</style>

<style lang="scss">
/* SQL放大弹窗 - 非scoped */
.sql-maximize-dialog {
  .el-dialog__body {
    height: calc(90vh - 120px);
    padding: 16px 20px;
    overflow: hidden;
  }

  .sql-editor-lg {
    height: 100%;

    :deep(.el-textarea__inner) {
      height: 100% !important;
      padding: 16px;
      font-family: Consolas, Monaco, 'Courier New', monospace;
      font-size: 14px;
      line-height: 1.7;
      resize: none;
      border-radius: 6px;
    }
  }
}

.voucher-auth-dialog {
  .auth-tip {
    margin-bottom: 12px;
    font-size: 13px;
    color: var(--text-secondary);
  }
  .auth-toolbar {
    margin-bottom: 12px;
  }
}
</style>
