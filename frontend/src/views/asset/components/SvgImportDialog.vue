<template>
  <el-dialog
    :title="t('asset.svgImport.title')"
    v-model="dialogVisible"
    width="1100px"
    :close-on-click-modal="false"
    @close="handleClose"
  >
    <!-- 顶部统计 -->
    <div class="svg-import-stats">
      <div class="stats-summary">
        {{ t('asset.svgImport.shapesFound', { count: shapes.length }) }}
      </div>
      <div class="stats-breakdown">
        <span
          v-for="item in typeBreakdown"
          :key="item.type"
          class="stats-tag"
          :style="{ background: item.bgColor, color: item.color, borderColor: item.color }"
        >
          {{ item.label }}: {{ item.count }}
        </span>
        <span
          v-if="unmatchedCount > 0"
          class="stats-tag stats-tag--unmatched"
        >
          {{ t('asset.svgImport.unmatched') }}: {{ unmatchedCount }}
        </span>
        <span
          v-if="ignoredCount > 0"
          class="stats-tag stats-tag--ignored"
        >
          {{ t('asset.svgImport.ignored') }}: {{ ignoredCount }}
        </span>
        <span
          v-if="totalArea > 0"
          class="stats-tag stats-tag--area"
        >
          {{ t('asset.svgImport.totalArea') }}: {{ totalArea.toFixed(2) }}㎡
        </span>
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
        ></div>
      </div>

      <!-- 右侧：形状列表 -->
      <div class="shape-list-panel">
        <div class="list-header">
          <span class="list-title">{{ t('asset.svgImport.shapeList') }}（{{ shapes.length }}）</span>
          <!-- 批量操作 -->
          <div class="batch-action">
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

        <el-scrollbar height="420px">
          <div class="shape-card-list">
            <div
              v-for="(item, idx) in shapes"
              :key="idx"
              class="shape-card"
              :class="{
                'shape-card--matched': item.selectedType && item.selectedType !== 'IGNORE',
                'shape-card--unmatched': !item.selectedType,
                'shape-card--ignored': item.selectedType === 'IGNORE',
                'shape-card--hovered': hoveredIndex === idx
              }"
              @mouseenter="hoveredIndex = idx"
              @mouseleave="hoveredIndex = -1"
            >
              <!-- 序号 -->
              <span class="shape-index">#{{ idx + 1 }}</span>

              <!-- 主信息区 -->
              <div class="shape-info">
                <!-- 第一行：ID + 匹配状态 -->
                <div class="shape-row-primary">
                  <!-- SVG元素ID -->
                  <span class="shape-id" v-if="item.id" :title="item.id">
                    {{ item.id }}
                  </span>
                  <span class="shape-id shape-id--empty" v-else>
                    {{ t('asset.svgImport.noId') }}
                  </span>

                  <!-- 匹配结果标签 -->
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

                <!-- 第二行：名称、编码、识别依据 -->
                <div class="shape-row-secondary">
                  <span v-if="item.dataName" class="shape-detail" :title="t('asset.svgImport.nameLabel') + item.dataName">
                    {{ item.dataName }}
                  </span>
                  <span v-if="item.dataCode" class="shape-detail" :title="t('asset.svgImport.codeLabel') + item.dataCode">
                    {{ item.dataCode }}
                  </span>
                  <el-input-number
                    v-model="item.actualArea"
                    :min="0"
                    :precision="2"
                    :controls="false"
                    size="small"
                    :placeholder="t('asset.svgImport.areaPlaceholder')"
                    class="area-input"
                  />
                  <span class="shape-detail shape-detail--area">㎡</span>
                  <span class="shape-detail shape-detail--source" :title="sourceLabel(item.source)">
                    via {{ sourceLabel(item.source) }}
                  </span>
                  <!-- 原始色块 -->
                  <span
                    v-if="item.fillColor && item.fillColor !== 'none'"
                    class="color-swatch"
                    :style="{ background: item.fillColor }"
                    :title="item.fillColor"
                  ></span>
                </div>
              </div>

              <!-- 类型选择 -->
              <el-select
                v-model="item.selectedType"
                :placeholder="t('asset.svgImport.selectType')"
                size="small"
                class="type-select"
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
import { ref, computed, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import { ElMessageBox } from 'element-plus'

const { t } = useI18n()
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

const emit = defineEmits(['confirm'])

// 状态
const dialogVisible = ref(false)
const shapes = ref([])
const svgContent = ref('')
const setAsBackground = ref(false)
const batchType = ref(null)
const hoveredIndex = ref(-1)
const importing = ref(false)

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

// 总面积（已匹配且有面积数据的形状）
const totalArea = computed(() => {
  return shapes.value
    .filter(s => s.selectedType && s.selectedType !== 'IGNORE' && s.actualArea)
    .reduce((sum, s) => sum + s.actualArea, 0)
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

    // 确保 viewBox 存在以便自适应缩放
    if (!svgEl.getAttribute('viewBox')) {
      const w = parseFloat(svgEl.getAttribute('width') || '800')
      const h = parseFloat(svgEl.getAttribute('height') || '600')
      svgEl.setAttribute('viewBox', `0 0 ${w} ${h}`)
    }
    // 让SVG自适应容器
    svgEl.setAttribute('width', '100%')
    svgEl.setAttribute('height', '100%')
    svgEl.setAttribute('preserveAspectRatio', 'xMidYMid meet')

    const ns = 'http://www.w3.org/2000/svg'

    // 为每个识别到的形状添加叠加标注
    shapes.value.forEach((shape, idx) => {
      const isMatched = shape.selectedType && shape.selectedType !== 'IGNORE'
      const isIgnored = shape.selectedType === 'IGNORE'
      const isHovered = hoveredIndex.value === idx

      // 颜色方案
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

      // hover时加深
      if (isHovered) {
        fillOverlay = strokeColor + '40'
      }

      const strokeWidth = isHovered ? 4 : 2.5

      // 叠加边框矩形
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
      overlay.setAttribute('pointer-events', 'none')
      svgEl.appendChild(overlay)

      // 编号标签背景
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

      // 编号文字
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
 * 打开对话框
 * @param {Array} parsedShapes 解析后的形状数组
 * @param {string} rawSvgContent 原始SVG内容
 */
function open(parsedShapes, rawSvgContent) {
  shapes.value = parsedShapes.map(s => ({
    ...s,
    selectedType: s.inferredType || null
  }))
  svgContent.value = rawSvgContent
  setAsBackground.value = false
  batchType.value = null
  hoveredIndex.value = -1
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

// 识别来源标签文字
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
  try {
    await ElMessageBox.confirm(
      t('asset.svgImport.confirmImportMsg', { count: confirmCount.value }),
      t('asset.svgImport.confirmImportTitle'),
      { type: 'warning', confirmButtonText: t('asset.svgImport.confirmImportBtn'), cancelButtonText: t('common.cancel') }
    )
  } catch {
    return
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
      area: s.actualArea != null ? s.actualArea : null
    }))

  emit('confirm', {
    shapes: result,
    setAsBackground: setAsBackground.value,
    svgContent: svgContent.value
  })
  dialogVisible.value = false
}

function handleClose() {
  dialogVisible.value = false
  shapes.value = []
  svgContent.value = ''
  importing.value = false
}

defineExpose({ open })
</script>

<style scoped lang="scss">
.svg-import-stats {
  padding: 10px 14px;
  margin-bottom: 12px;
  background: var(--bg-info-light);
  border: 1px solid #d0e8ff;
  border-radius: 6px;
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
}

.svg-import-body {
  display: flex;
  gap: 16px;
  min-height: 460px;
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
  width: 420px;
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

    .list-title {
      font-size: 13px;
      font-weight: 600;
      color: var(--text-primary);
      flex-shrink: 0;
    }

    .batch-action {
      display: flex;
      align-items: center;
      gap: 4px;

      .batch-label {
        font-size: 12px;
        color: var(--text-secondary);
        white-space: nowrap;
      }
    }
  }
}

.shape-card-list {
  padding: 6px 8px;
}

.shape-card {
  display: flex;
  align-items: center;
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
    background: var(--bg-card)df5;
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
}

.shape-index {
  font-size: 12px;
  font-weight: 700;
  color: var(--text-secondary);
  min-width: 24px;
  flex-shrink: 0;
}

.shape-info {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 3px;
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

  &--area {
    color: #e6a23c;
    font-weight: 500;
  }
}

.area-input {
  width: 70px;

  :deep(.el-input__inner) {
    text-align: right;
    font-size: 11px;
    padding: 0 4px;
    height: 22px;
    line-height: 22px;
  }

  :deep(.el-input__wrapper) {
    padding: 0 4px;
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

.type-select {
  width: 100px;
  flex-shrink: 0;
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
