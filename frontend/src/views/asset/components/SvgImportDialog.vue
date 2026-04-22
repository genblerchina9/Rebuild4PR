<template>
  <el-dialog
    :title="t('asset.svgImport.title')"
    v-model="dialogVisible"
    width="90vw"
    :close-on-click-modal="false"
    top="3vh"
    @close="handleClose"
  >
    <!-- 顶部统计 + 批量操作 -->
    <div class="svg-import-toolbar">
      <div class="toolbar-stats">
        <span class="stats-summary">
          {{ t('asset.svgImport.shapesFound', { count: shapes.length }) }}
        </span>
        <div class="stats-breakdown">
          <span
            v-for="item in typeBreakdown"
            :key="item.type"
            class="stats-tag"
            :style="{ background: item.bgColor, color: item.color, borderColor: item.color }"
          >
            {{ item.label }}: {{ item.count }}
          </span>
          <span v-if="unmatchedCount > 0" class="stats-tag stats-tag--unmatched">
            {{ t('asset.svgImport.unmatched') }}: {{ unmatchedCount }}
          </span>
          <span v-if="ignoredCount > 0" class="stats-tag stats-tag--ignored">
            {{ t('asset.svgImport.ignored') }}: {{ ignoredCount }}
          </span>
          <span v-if="totalArea > 0" class="stats-tag stats-tag--area">
            {{ t('asset.svgImport.totalArea') }}: {{ totalArea.toFixed(2) }}㎡
          </span>
        </div>
      </div>
      <div class="toolbar-batch">
        <div class="batch-group">
          <span class="batch-label">{{ t('asset.svgImport.batchDept') }}</span>
          <el-tree-select
            v-model="batchDeptId"
            :data="deptTree"
            :props="{ label: 'deptName', value: 'id', children: 'children' }"
            :placeholder="t('asset.svgImport.selectDept')"
            size="small"
            style="width: 160px"
            :teleported="false"
            check-strictly
            filterable
            clearable
          />
          <el-button size="small" type="primary" plain @click="handleBatchDept" :disabled="!batchDeptId">
            {{ t('asset.svgImport.apply') }}
          </el-button>
        </div>
        <div class="batch-group">
          <span class="batch-label">{{ t('asset.svgImport.batchArea') }}</span>
          <el-input-number
            v-model="batchArea"
            size="small"
            :min="0"
            :precision="2"
            :placeholder="t('asset.svgImport.areaPlaceholder')"
            style="width: 110px"
          />
          <span class="batch-unit">㎡</span>
          <el-button size="small" type="primary" plain @click="handleBatchArea" :disabled="!batchArea">
            {{ t('asset.svgImport.apply') }}
          </el-button>
        </div>
        <div class="batch-group">
          <span class="batch-label">{{ t('asset.svgImport.setUnmatchedTo') }}</span>
          <el-select
            v-model="batchType"
            :placeholder="t('asset.svgImport.select')"
            size="small"
            style="width: 100px"
            :teleported="false"
            @change="handleBatchSet"
          >
            <el-option
              v-for="opt in assetTypeOptions"
              :key="opt.value"
              :label="opt.label"
              :value="opt.value"
            />
            <el-option :label="t('asset.svgImport.ignore')" value="IGNORE" />
          </el-select>
        </div>
      </div>
    </div>

    <div class="svg-import-body">
      <!-- 左侧：SVG预览（带标注叠加） -->
      <div class="svg-preview-panel">
        <div class="preview-title">
          {{ t('asset.svgImport.preview') }}
          <span class="preview-hint">{{ t('asset.svgImport.previewHint') }}</span>
        </div>
        <div
          class="svg-preview-content"
          v-html="enhancedSvgContent"
          @click="handlePreviewClick"
        ></div>
      </div>

      <!-- 右侧：形状列表 -->
      <div class="shape-list-panel">
        <div class="list-header">
          <span class="list-title">{{ t('asset.svgImport.shapeList') }}（{{ shapes.length }}）</span>
        </div>

        <el-scrollbar height="calc(70vh - 80px)">
          <div class="shape-card-list">
            <div
              v-for="(item, idx) in shapes"
              :key="idx"
              :id="'shape-card-' + idx"
              class="shape-card"
              :class="{
                'shape-card--matched': item.selectedType && item.selectedType !== 'IGNORE',
                'shape-card--unmatched': !item.selectedType,
                'shape-card--ignored': item.selectedType === 'IGNORE',
                'shape-card--active': selectedIndex === idx,
                'shape-card--hovered': hoveredIndex === idx
              }"
              @mouseenter="hoveredIndex = idx"
              @mouseleave="hoveredIndex = -1"
              @click="selectShape(idx)"
            >
              <!-- 序号 -->
              <span class="shape-index">#{{ idx + 1 }}</span>

              <!-- 主信息区 -->
              <div class="shape-info">
                <!-- 第一行：ID + 匹配状态 -->
                <div class="shape-row-primary">
                  <span class="shape-id" v-if="item.id" :title="item.id">
                    {{ item.id }}
                  </span>
                  <span class="shape-id shape-id--empty" v-else>
                    {{ t('asset.svgImport.noId') }}
                  </span>

                  <span
                    v-if="item.selectedType && item.selectedType !== 'IGNORE'"
                    class="match-badge"
                    :style="{ background: getTypeColor(item.selectedType), color: '#fff' }"
                  >
                    {{ getTypeLabel(item.selectedType) }}
                  </span>
                  <span v-else-if="item.selectedType === 'IGNORE'" class="match-badge match-badge--ignored">
                    {{ t('asset.svgImport.ignore') }}
                  </span>
                  <span v-else class="match-badge match-badge--unknown">
                    {{ t('asset.svgImport.pendingConfirm') }}
                  </span>
                </div>

                <!-- 第二行：名称、编码 -->
                <div class="shape-row-secondary">
                  <span v-if="item.dataName" class="shape-detail" :title="item.dataName">
                    {{ item.dataName }}
                  </span>
                  <span v-if="item.dataCode" class="shape-detail" :title="item.dataCode">
                    {{ item.dataCode }}
                  </span>
                  <span class="shape-detail shape-detail--source" :title="sourceLabel(item.source)">
                    via {{ sourceLabel(item.source) }}
                  </span>
                  <span
                    v-if="item.fillColor && item.fillColor !== 'none'"
                    class="color-swatch"
                    :style="{ background: item.fillColor }"
                    :title="item.fillColor"
                  ></span>
                </div>

                <!-- 第三行：操作控件 -->
                <div class="shape-row-controls">
                  <!-- 类型选择 -->
                  <el-select
                    v-model="item.selectedType"
                    :placeholder="t('asset.svgImport.selectType')"
                    size="small"
                    class="control-type"
                    :teleported="false"
                  >
                    <el-option
                      v-for="opt in assetTypeOptions"
                      :key="opt.value"
                      :label="opt.label"
                      :value="opt.value"
                    >
                      <span class="type-dot" :style="{ background: opt.color }"></span>
                      {{ opt.label }}
                    </el-option>
                    <el-option :label="t('asset.svgImport.ignore')" value="IGNORE" />
                  </el-select>

                  <!-- 面积 -->
                  <el-input
                    v-model="item.actualArea"
                    size="small"
                    :placeholder="t('asset.svgImport.areaPlaceholder')"
                    class="control-area"
                  />
                  <span class="control-unit">㎡</span>

                  <!-- 部门 -->
                  <el-tree-select
                    v-model="item.deptId"
                    :data="deptTree"
                    :props="{ label: 'deptName', value: 'id', children: 'children' }"
                    :placeholder="t('asset.svgImport.selectDept')"
                    size="small"
                    class="control-dept"
                    :teleported="false"
                    check-strictly
                    filterable
                    clearable
                  />
                </div>
              </div>
            </div>
          </div>
        </el-scrollbar>
      </div>
    </div>

    <!-- 底部操作 -->
    <template #footer>
      <div class="dialog-footer">
        <el-checkbox v-model="setAsBackground" class="bg-checkbox">
          {{ t('asset.svgImport.setAsBackground') }}
        </el-checkbox>
        <div class="footer-buttons">
          <el-button @click="handleClose">{{ t('common.cancel') }}</el-button>
          <el-button type="primary" @click="handleConfirm" :loading="importing" :disabled="importing">
            {{ t('asset.svgImport.confirmImport', { count: confirmCount }) }}
          </el-button>
        </div>
      </div>
    </template>
  </el-dialog>
</template>

<script setup name="SvgImportDialog">
import { ref, computed, onMounted } from 'vue'
import { useI18n } from 'vue-i18n'
import { ElMessageBox } from 'element-plus'
import request from '@/utils/request'
import { useUserStore } from '@/stores/user'

const { t } = useI18n()
const userStore = useUserStore()
import { ASSET_TYPES } from '@/config/assetTypes'

const props = defineProps({
  floorId: {
    type: [String, Number],
    default: null
  },
  buildingId: {
    type: [String, Number],
    default: null
  }
})

const emit = defineEmits(['confirm', 'closed'])

// 状态
const dialogVisible = ref(false)
const shapes = ref([])
const svgContent = ref('')
const cleanSvgContent = ref('') // 去除资产元素后的干净底图
const setAsBackground = ref(false)
const batchType = ref(null)
const batchDeptId = ref(null)
const batchArea = ref(null)
const hoveredIndex = ref(-1)
const selectedIndex = ref(-1) // 点击选中的shape索引
const importing = ref(false)
const deptTree = ref([])
let wasConfirmed = false

// 加载当前组织的部门树
async function loadDeptTree() {
  try {
    const params = {}
    const orgId = userStore.orgId
    if (orgId) params.orgId = orgId
    const res = await request({ url: '/dept/tree', method: 'get', params })
    if (res.code === 200 && res.data) {
      deptTree.value = res.data
    }
  } catch (e) {
    console.warn('加载部门树失败:', e)
  }
}

onMounted(() => {
  loadDeptTree()
})

// 资产类型选项
const assetTypeOptions = computed(() => {
  return Object.values(ASSET_TYPES).map(item => ({
    value: item.type,
    label: t(item.label),
    color: item.color
  }))
})

// 已匹配数量
const matchedCount = computed(() => {
  return shapes.value.filter(s => s.selectedType && s.selectedType !== 'IGNORE').length
})

// 未匹配数量
const unmatchedCount = computed(() => {
  return shapes.value.filter(s => !s.selectedType).length
})

// 已忽略数量
const ignoredCount = computed(() => {
  return shapes.value.filter(s => s.selectedType === 'IGNORE').length
})

// 确认导入数量
const confirmCount = computed(() => {
  return shapes.value.filter(s => s.selectedType && s.selectedType !== 'IGNORE').length
})

// 总面积
const totalArea = computed(() => {
  return shapes.value
    .filter(s => s.selectedType && s.selectedType !== 'IGNORE' && s.actualArea)
    .reduce((sum, s) => sum + (parseFloat(s.actualArea) || 0), 0)
})

// 按类型分组统计
const typeBreakdown = computed(() => {
  const counts = {}
  shapes.value.forEach(s => {
    if (s.selectedType && s.selectedType !== 'IGNORE' && ASSET_TYPES[s.selectedType]) {
      counts[s.selectedType] = (counts[s.selectedType] || 0) + 1
    }
  })
  return Object.entries(counts).map(([type, count]) => ({
    type,
    label: t(ASSET_TYPES[type].label),
    color: ASSET_TYPES[type].color,
    bgColor: ASSET_TYPES[type].color + '18',
    count
  }))
})

// 安全处理SVG内容
const sanitizedSvgContent = computed(() => {
  if (!svgContent.value) return ''
  let safe = svgContent.value
    .replace(/<script[\s\S]*?<\/script>/gi, '')
    .replace(/\son\w+="[^"]*"/gi, '')
    .replace(/\son\w+='[^']*'/gi, '')
  return safe
})

// 增强版SVG：添加识别状态叠加层和编号标注
const enhancedSvgContent = computed(() => {
  if (!sanitizedSvgContent.value || shapes.value.length === 0) return sanitizedSvgContent.value

  try {
    const parser = new DOMParser()
    const doc = parser.parseFromString(sanitizedSvgContent.value, 'image/svg+xml')
    const svgEl = doc.querySelector('svg')
    if (!svgEl) return sanitizedSvgContent.value

    if (!svgEl.getAttribute('viewBox')) {
      const w = parseFloat(svgEl.getAttribute('width') || '800')
      const h = parseFloat(svgEl.getAttribute('height') || '600')
      svgEl.setAttribute('viewBox', `0 0 ${w} ${h}`)
    }
    svgEl.setAttribute('width', '100%')
    svgEl.setAttribute('height', '100%')
    svgEl.setAttribute('preserveAspectRatio', 'xMidYMid meet')

    const ns = 'http://www.w3.org/2000/svg'

    shapes.value.forEach((shape, idx) => {
      const isMatched = shape.selectedType && shape.selectedType !== 'IGNORE'
      const isIgnored = shape.selectedType === 'IGNORE'
      const isHovered = hoveredIndex.value === idx
      const isSelected = selectedIndex.value === idx

      let strokeColor, fillOverlay, labelBg
      if (isMatched) {
        const typeColor = ASSET_TYPES[shape.selectedType]?.color || '#4CAF50'
        strokeColor = typeColor
        fillOverlay = typeColor + '20'
        labelBg = typeColor
      } else if (isIgnored) {
        strokeColor = '#9E9E9E'
        fillOverlay = '#9E9E9E10'
        labelBg = '#9E9E9E'
      } else {
        strokeColor = '#FF9800'
        fillOverlay = '#FF980020'
        labelBg = '#FF9800'
      }

      if (isSelected) {
        fillOverlay = strokeColor + '50'
      } else if (isHovered) {
        fillOverlay = strokeColor + '40'
      }

      const strokeWidth = isSelected ? 4.5 : (isHovered ? 4 : 2.5)

      const overlay = doc.createElementNS(ns, 'rect')
      overlay.setAttribute('x', String(shape.x))
      overlay.setAttribute('y', String(shape.y))
      overlay.setAttribute('width', String(shape.width))
      overlay.setAttribute('height', String(shape.height))
      overlay.setAttribute('fill', fillOverlay)
      overlay.setAttribute('stroke', strokeColor)
      overlay.setAttribute('stroke-width', String(strokeWidth))
      if (!isMatched && !isIgnored) {
        overlay.setAttribute('stroke-dasharray', '6,3')
      }
      overlay.setAttribute('rx', '3')
      overlay.setAttribute('ry', '3')
      overlay.setAttribute('pointer-events', 'all')
      overlay.setAttribute('data-shape-idx', String(idx))
      overlay.setAttribute('style', 'cursor:pointer')
      svgEl.appendChild(overlay)

      const baseW = idx >= 9 ? 28 : 22
      const labelW = shape.actualArea ? baseW + String(shape.actualArea).length * 6 + 16 : baseW
      const labelH = 18
      const labelX = shape.x
      const labelY = shape.y - labelH - 2

      const labelRect = doc.createElementNS(ns, 'rect')
      labelRect.setAttribute('x', String(labelX))
      labelRect.setAttribute('y', String(labelY))
      labelRect.setAttribute('width', String(labelW))
      labelRect.setAttribute('height', String(labelH))
      labelRect.setAttribute('fill', labelBg)
      labelRect.setAttribute('rx', '3')
      labelRect.setAttribute('ry', '3')
      labelRect.setAttribute('pointer-events', 'none')
      svgEl.appendChild(labelRect)

      const labelText = doc.createElementNS(ns, 'text')
      labelText.setAttribute('x', String(labelX + labelW / 2))
      labelText.setAttribute('y', String(labelY + 13))
      labelText.setAttribute('font-size', '11')
      labelText.setAttribute('font-weight', 'bold')
      labelText.setAttribute('fill', '#ffffff')
      labelText.setAttribute('text-anchor', 'middle')
      labelText.setAttribute('pointer-events', 'none')
      const areaText = shape.actualArea ? ` ${shape.actualArea}㎡` : ''
      labelText.textContent = `#${idx + 1}${areaText}`
      svgEl.appendChild(labelText)
    })

    return new XMLSerializer().serializeToString(doc)
  } catch {
    return sanitizedSvgContent.value
  }
})

function getTypeLabel(type) {
  const config = ASSET_TYPES[type]
  return config ? t(config.label) : type
}

function getTypeColor(type) {
  return ASSET_TYPES[type]?.color || '#909399'
}

/**
 * 根据最终选择的类型，从原始SVG中移除被选为资产的元素，生成干净底图
 */
function generateCleanBackground() {
  if (!svgContent.value) return ''
  try {
    const parser = new DOMParser()
    const doc = parser.parseFromString(svgContent.value, 'image/svg+xml')
    const svgEl = doc.querySelector('svg')
    if (!svgEl) return svgContent.value

    const shapeSelectors = 'rect, circle, ellipse, polygon, path'
    const elements = svgEl.querySelectorAll(shapeSelectors)

    // 收集需要移除的元素index（最终被选为资产且非忽略的）
    const indexesToRemove = new Set()
    shapes.value.forEach((shape) => {
      if (shape.selectedType && shape.selectedType !== 'IGNORE') {
        if (shape.index != null) {
          indexesToRemove.add(shape.index)
        }
      }
    })

    // 按index从后往前移除（避免index偏移）
    const elArray = Array.from(elements)
    for (let i = elArray.length - 1; i >= 0; i--) {
      if (indexesToRemove.has(i)) {
        elArray[i].remove()
      }
    }

    return new XMLSerializer().serializeToString(doc)
  } catch {
    return svgContent.value
  }
}

function open(parsedShapes, rawSvgContent, rawCleanSvgContent) {
  shapes.value = parsedShapes.map(s => ({
    ...s,
    selectedType: s.inferredType || null,
    deptId: null
  }))
  svgContent.value = rawSvgContent
  cleanSvgContent.value = rawCleanSvgContent || rawSvgContent
  setAsBackground.value = false
  batchType.value = null
  batchDeptId.value = null
  batchArea.value = null
  hoveredIndex.value = -1
  selectedIndex.value = -1
  importing.value = false
  dialogVisible.value = true
}

// 批量设置未识别的形状类型
function handleBatchSet(val) {
  if (!val) return
  shapes.value.forEach(item => {
    if (!item.selectedType || item.selectedType === null) {
      item.selectedType = val
    }
  })
}

// 批量设置部门（应用到所有已匹配且非忽略的形状）
function handleBatchDept() {
  if (!batchDeptId.value) return
  shapes.value.forEach(item => {
    if (item.selectedType && item.selectedType !== 'IGNORE') {
      item.deptId = batchDeptId.value
    }
  })
}

// 批量设置面积（应用到所有已匹配且非忽略、且面积为空的形状）
function handleBatchArea() {
  if (batchArea.value == null) return
  shapes.value.forEach(item => {
    if (item.selectedType && item.selectedType !== 'IGNORE' && !item.actualArea) {
      item.actualArea = String(batchArea.value)
    }
  })
}

// 点击SVG预览中的shape → 选中并滚动到右侧对应行
function handlePreviewClick(e) {
  const target = e.target
  const idx = target.getAttribute?.('data-shape-idx')
  if (idx != null) {
    selectShape(Number(idx))
  }
}

// 选中某个shape：高亮SVG + 滚动右侧列表到对应行
function selectShape(idx) {
  selectedIndex.value = idx
  hoveredIndex.value = idx
  const el = document.getElementById('shape-card-' + idx)
  if (el) {
    el.scrollIntoView({ behavior: 'smooth', block: 'nearest' })
  }
}

function sourceLabel(source) {
  const map = {
    'data-type': t('asset.svgImport.sourceDataType'),
    'id': t('asset.svgImport.sourceId'),
    'class': t('asset.svgImport.sourceClass'),
    'color': t('asset.svgImport.sourceColor'),
    'unknown': t('asset.svgImport.sourceUnknown')
  }
  return map[source] || t('asset.svgImport.sourceUnknown')
}

// 确认导入
async function handleConfirm() {
  if (importing.value) return

  // 如果勾选了"只导入底图"，跳过确认弹窗直接处理
  if (!setAsBackground.value) {
    try {
      await ElMessageBox.confirm(
        t('asset.svgImport.confirmImportMsg', { count: confirmCount.value }),
        t('asset.svgImport.confirmImportTitle'),
        { type: 'warning', confirmButtonText: t('asset.svgImport.confirmImportBtn'), cancelButtonText: t('common.cancel') }
      )
    } catch {
      return
    }
  }

  importing.value = true

  const result = shapes.value
    .filter(s => s.selectedType && s.selectedType !== 'IGNORE')
    .map(s => ({
      assetType: s.selectedType,
      position: {
        x: s.x,
        y: s.y,
        width: s.width,
        height: s.height,
        shape: s.shape === 'polygon' || s.shape === 'path' ? 'rect' : s.shape
      },
      name: s.dataName || s.id || null,
      code: s.dataCode || null,
      area: s.actualArea != null && s.actualArea !== '' ? parseFloat(s.actualArea) : null,
      deptId: s.deptId || null
    }))

  emit('confirm', {
    shapes: result,
    setAsBackground: setAsBackground.value,
    svgContent: setAsBackground.value ? svgContent.value : generateCleanBackground()
  })
  wasConfirmed = true
  dialogVisible.value = false
}

function handleClose() {
  emit('closed', wasConfirmed)
  wasConfirmed = false
  dialogVisible.value = false
  shapes.value = []
  svgContent.value = ''
  importing.value = false
}

defineExpose({ open })
</script>

<style scoped lang="scss">
.svg-import-toolbar {
  padding: 10px 14px;
  margin-bottom: 12px;
  background: var(--bg-info-light);
  border: 1px solid var(--border-base);
  border-radius: 6px;
  display: flex;
  flex-direction: column;
  gap: 10px;

  .toolbar-stats {
    display: flex;
    align-items: center;
    gap: 16px;
    flex-wrap: wrap;

    .stats-summary {
      font-size: 13px;
      color: var(--text-regular);
      flex-shrink: 0;

      strong {
        color: var(--primary);
        font-size: 16px;
      }
    }

    .stats-breakdown {
      display: flex;
      align-items: center;
      gap: 6px;
      flex-wrap: wrap;
    }
  }

  .toolbar-batch {
    display: flex;
    align-items: center;
    gap: 16px;
    flex-wrap: wrap;
    padding-top: 8px;
    border-top: 1px solid var(--border-light);

    .batch-group {
      display: flex;
      align-items: center;
      gap: 4px;

      .batch-label {
        font-size: 12px;
        color: var(--text-secondary);
        white-space: nowrap;
      }

      .batch-unit {
        font-size: 12px;
        color: var(--text-secondary);
      }
    }
  }
}

.stats-tag {
  display: inline-flex;
  align-items: center;
  padding: 2px 8px;
  border-radius: 4px;
  font-size: 12px;
  font-weight: 500;
  border: 1px solid;

  &--unmatched {
    background: var(--bg-warning-light) !important;
    color: #E65100 !important;
    border-color: #FF9800 !important;
  }

  &--ignored {
    background: var(--bg-section) !important;
    color: var(--text-secondary) !important;
    border-color: var(--border-base) !important;
  }

  &--area {
    background: var(--bg-warning-light);
    color: #e6a23c;
    border-color: #e6a23c;
  }
}

.svg-import-body {
  display: flex;
  gap: 16px;
  height: calc(70vh - 20px);
}

.svg-preview-panel {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  border: 1px solid var(--border-base);
  border-radius: 6px;
  overflow: hidden;

  .preview-title {
    padding: 8px 12px;
    font-size: 13px;
    font-weight: 600;
    color: var(--text-primary);
    background: var(--bg-muted);
    border-bottom: 1px solid var(--border-base);
    display: flex;
    align-items: center;
    gap: 8px;
    flex-shrink: 0;

    .preview-hint {
      font-size: 11px;
      font-weight: 400;
      color: var(--text-secondary);
    }
  }

  .svg-preview-content {
    flex: 1;
    padding: 12px;
    overflow: auto;
    background: var(--bg-muted);

    :deep(svg) {
      display: block;
      width: 100%;
      height: auto;
      max-height: 100%;
    }
  }
}

.shape-list-panel {
  width: 520px;
  flex-shrink: 0;
  display: flex;
  flex-direction: column;
  border: 1px solid var(--border-base);
  border-radius: 6px;
  overflow: hidden;

  .list-header {
    padding: 8px 12px;
    background: var(--bg-muted);
    border-bottom: 1px solid var(--border-base);
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 8px;
    flex-shrink: 0;

    .list-title {
      font-size: 13px;
      font-weight: 600;
      color: var(--text-primary);
      flex-shrink: 0;
    }
  }
}

.shape-card-list {
  padding: 6px 8px;
}

.shape-card {
  display: flex;
  align-items: flex-start;
  gap: 8px;
  padding: 8px 10px;
  margin-bottom: 4px;
  border-radius: 6px;
  background: var(--bg-card);
  transition: all 0.15s;
  border-left: 3px solid transparent;
  border: 1px solid var(--border-light);

  &:last-child {
    margin-bottom: 0;
  }

  &--matched {
    border-left: 3px solid #4CAF50;
    background: var(--bg-success-light);
  }

  &--unmatched {
    border-left: 3px solid #FF9800;
    background: var(--bg-card);
  }

  &--ignored {
    border-left: 3px solid #BDBDBD;
    background: var(--bg-muted);
    opacity: 0.6;
  }

  &--hovered {
    background: var(--bg-info-light) !important;
    box-shadow: 0 1px 4px rgba(64, 158, 255, 0.2);
  }

  &--active {
    background: var(--el-color-primary-light-9) !important;
    box-shadow: 0 0 0 2px var(--el-color-primary), 0 2px 8px rgba(64, 158, 255, 0.3);
  }
}

.shape-index {
  font-size: 12px;
  font-weight: 700;
  color: var(--text-secondary);
  min-width: 24px;
  flex-shrink: 0;
  line-height: 28px;
}

.shape-info {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.shape-row-primary {
  display: flex;
  align-items: center;
  gap: 6px;
}

.shape-id {
  font-size: 12px;
  font-weight: 600;
  color: var(--text-primary);
  max-width: 120px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;

  &--empty {
    color: var(--text-placeholder);
    font-weight: 400;
    font-style: italic;
  }
}

.match-badge {
  display: inline-flex;
  align-items: center;
  padding: 1px 6px;
  border-radius: 3px;
  font-size: 11px;
  font-weight: 500;
  flex-shrink: 0;

  &--unknown {
    background: var(--bg-warning-light);
    color: #E65100;
  }

  &--ignored {
    background: var(--bg-section);
    color: var(--text-secondary);
  }
}

.shape-row-secondary {
  display: flex;
  align-items: center;
  gap: 6px;
}

.shape-detail {
  font-size: 11px;
  color: var(--text-regular);
  max-width: 80px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;

  &--source {
    color: var(--text-placeholder);
    font-style: italic;
    max-width: none;
  }
}

.color-swatch {
  display: inline-block;
  width: 12px;
  height: 12px;
  border-radius: 2px;
  flex-shrink: 0;
  border: 1px solid rgba(0, 0, 0, 0.1);
}

.shape-row-controls {
  display: flex;
  align-items: center;
  gap: 6px;
  flex-wrap: wrap;

  .control-type {
    width: 100px;
    flex-shrink: 0;
  }

  .control-area {
    width: 70px;

    :deep(.el-input__inner) {
      text-align: right;
      font-size: 11px;
      padding: 0 4px;
      height: 24px;
      line-height: 24px;
    }

    :deep(.el-input__wrapper) {
      padding: 0 4px;
    }
  }

  .control-unit {
    font-size: 11px;
    color: var(--text-secondary);
    flex-shrink: 0;
  }

  .control-dept {
    width: 140px;
    flex-shrink: 0;

    :deep(.el-input__inner) {
      font-size: 11px;
      height: 24px;
      line-height: 24px;
    }
  }
}

.type-dot {
  display: inline-block;
  width: 8px;
  height: 8px;
  border-radius: 2px;
  margin-right: 4px;
}

.dialog-footer {
  display: flex;
  align-items: center;
  justify-content: space-between;
  width: 100%;

  .bg-checkbox {
    margin-right: auto;
  }

  .footer-buttons {
    display: flex;
    gap: 8px;
  }
}
</style>
