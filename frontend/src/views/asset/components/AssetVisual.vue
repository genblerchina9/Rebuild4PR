<template>
  <div class="asset-visual-container">
    <!-- 工具栏 -->
    <div class="visual-toolbar">
      <div class="toolbar-left">
        <!-- 编辑功能按钮组（只读模式下隐藏） -->
        <el-button-group v-if="!readOnly">
          <el-button
            :type="editMode ? 'primary' : ''"
            icon="Edit"
            @click="toggleEditMode"
          >
            {{ editMode ? t('asset.visual.exitEdit') : t('asset.visual.editMode') }}
          </el-button>
          <el-dropdown v-if="editMode" @command="handleDrawCommand">
            <el-button icon="Plus">
              {{ t('asset.visual.drawAsset') }} <el-icon class="el-icon--right"><ArrowDown /></el-icon>
            </el-button>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item
                  v-for="type in assetTypeOptions"
                  :key="type.value"
                  :command="type.value"
                >
                  <span class="type-dot" :style="{ background: type.color }"></span>
                  {{ type.label }}
                </el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
          <el-select
            v-if="editMode"
            v-model="currentShape"
            :placeholder="t('asset.visual.selectShape')"
            style="width: 140px"
          >
            <template #prefix>
              <span style="margin-left: 4px">{{ t('asset.visual.shapePrefix') }}</span>
            </template>
            <el-option
              v-for="shape in shapeOptions"
              :key="shape.value"
              :label="shape.label"
              :value="shape.value"
            >
              <span style="margin-right: 8px">{{ shape.icon }}</span>
              {{ shape.label }}
            </el-option>
          </el-select>
          <el-button
            icon="Delete"
            :disabled="!selectedAsset || !editMode"
            :loading="isDeleting"
            @click="deleteSelected"
          >
            {{ t('common.delete') }}
          </el-button>
        </el-button-group>
      </div>
      <div class="toolbar-center">
        <el-button-group>
          <el-button icon="ZoomOut" @click="zoomOut" />
          <el-button @click="resetView">{{ Math.round(zoomLevel * 100) }}%</el-button>
          <el-button icon="ZoomIn" @click="zoomIn" />
        </el-button-group>
      </div>
      <div class="toolbar-right">
        <!-- 网格和吸附功能（只读模式下隐藏） -->
        <template v-if="!readOnly">
          <el-switch
            v-model="showGrid"
            :active-text="t('asset.visual.grid')"
          />
          <el-switch
            v-model="snapToGridEnabled"
            :active-text="t('asset.visual.gridSnap')"
            :disabled="!editMode"
          />
          <el-button
            icon="Upload"
            @click="importBackground"
            v-if="editMode"
            :disabled="isClearing"
          >
            {{ t('asset.visual.importBgSvg') }}
          </el-button>
          <el-button
            icon="Trash2"
            @click="handleClearFloor"
            v-if="editMode"
            :loading="isClearing"
            :disabled="isClearing"
          >
            {{ t('asset.visual.clearFloor') }}
          </el-button>
        </template>
        <el-button
          v-if="!readOnly"
          :icon="isFullscreen ? 'Close' : 'FullScreen'"
          @click="toggleFullscreen"
        >
          {{ isFullscreen ? t('asset.visual.exitFullscreen') : t('asset.visual.fullscreen') }}
        </el-button>
      </div>
    </div>

    <!-- Canvas 容器 -->
    <div class="canvas-wrapper" ref="canvasWrapper" @contextmenu.prevent>
      <canvas ref="fabricCanvas"></canvas>
      <!-- 绘制提示 -->
      <div v-if="drawMode" class="draw-hint">
        {{ t('asset.visual.drawHint', { type: currentDrawType ? getAssetTypeLabel(currentDrawType) : '' }) }}
      </div>
      <!-- 画线拆分模式工具栏 -->
      <div v-if="splitMode" class="split-mode-toolbar">
        <span class="split-mode-label">
          {{ t('asset.splitMerge.actions.split') }}模式
        </span>
        <span class="split-mode-hint">在资产上拖拽画线分割 | Shift约束水平/垂直</span>
        <div class="split-mode-actions">
          <el-button size="small" @click="undoSplitLine" :disabled="splitLines.length === 0">
            撤销
          </el-button>
          <el-button size="small" type="primary" @click="confirmSplit" :disabled="splitLines.length === 0">
            确认拆分
          </el-button>
          <el-button size="small" @click="exitSplitMode">
            取消
          </el-button>
        </div>
      </div>
      <!-- 操作提示 -->
      <div v-if="!drawMode && !splitMode" class="operation-hint">
        滚轮缩放 | Alt+拖拽平移 | 右键拆分/合并/溯源 | Shift+点击多选 | 框选多个资产
      </div>
      <!-- 资产Tooltip -->
      <div
        v-if="tooltipVisible"
        class="asset-tooltip"
        :style="tooltipStyle"
      >
        {{ tooltipContent }}
      </div>
    </div>

    <!-- 右键菜单 -->
    <ContextMenu
      :visible="contextMenuVisible"
      :position="contextMenuPosition"
      :items="contextMenuItems"
      @select="handleContextMenuSelect"
      @close="closeContextMenu"
    />

    <!-- 资产类型筛选器（可通过props控制显示） -->
    <div class="type-filter-panel" v-if="showTypeFilter">
      <div class="filter-title">{{ t('asset.visual.typeFilter') }}</div>
      <div class="filter-items">
        <el-checkbox-group v-model="selectedTypes" @change="handleTypeFilterChange">
          <el-checkbox
            v-for="type in assetTypeOptions"
            :key="type.value"
            :value="type.value"
          >
            <span class="type-dot" :style="{ background: type.color }"></span>
            {{ type.label }}
          </el-checkbox>
        </el-checkbox-group>
      </div>
    </div>

    <!-- 图例面板（可通过props控制显示） -->
    <div class="legend-panel" v-if="showLegend">
      <div class="legend-title">{{ t('asset.visual.statusLegend') }}</div>
      <div class="legend-items">
        <div class="legend-item" v-for="item in statusLegend" :key="item.status">
          <span class="legend-color" :style="{ background: item.color }"></span>
          <span class="legend-label">{{ item.label }}</span>
          <span class="legend-count">({{ item.count }})</span>
        </div>
      </div>
    </div>

    <!-- 属性信息面板 - 始终在选中时显示（只读模式下为纯展示） -->
    <div class="properties-panel" v-if="selectedAsset && !readOnly">
      <div class="panel-header">
        <h4>{{ getAssetTypeLabel(selectedAsset.assetType) }}{{ editMode ? t('asset.visual.properties') : t('asset.visual.info') }}</h4>
        <el-button link icon="Close" @click="clearSelection" />
      </div>
      <el-form :model="selectedAsset" label-width="80px" size="small" @submit.prevent>
        <el-form-item :label="t('asset.table.columnCode')">
          <el-input v-model="selectedAsset.code" disabled />
        </el-form-item>
        <el-form-item :label="t('asset.table.columnName')">
          <el-input
            v-model="selectedAsset.name"
            :disabled="!editMode"
            @change="updateSelectedAsset"
          />
        </el-form-item>
        <el-form-item :label="t('asset.table.columnStatus')">
          <el-select
            v-model="selectedAsset.status"
            :disabled="!editMode"
            @change="updateSelectedAsset"
          >
            <el-option
              v-for="status in statusOptions"
              :key="status.value"
              :label="status.label"
              :value="status.value"
            />
          </el-select>
        </el-form-item>
        <el-form-item :label="t('asset.table.columnArea')">
          <el-input v-model="selectedAsset.area" disabled />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" size="small" @click="handleEditAsset">
            {{ editMode ? t('asset.visual.editDetail') : t('asset.visual.viewDetail') }}
          </el-button>
          <el-button v-if="editMode" type="success" size="small" @click="handleCopyAsset">
            {{ t('asset.visual.copy') }}
          </el-button>
        </el-form-item>
      </el-form>
    </div>

    <!-- 隐藏的文件上传 -->
    <input
      ref="fileInput"
      type="file"
      accept="image/*,.svg"
      style="display: none"
      @change="handleFileChange"
    />
  </div>
</template>

<script setup name="AssetVisual">
import { ref, computed, onMounted, onBeforeUnmount, watch, nextTick } from 'vue'
import { useI18n } from 'vue-i18n'
import { ElMessage, ElMessageBox } from 'element-plus'
import { ArrowDown } from '@element-plus/icons-vue'
import ContextMenu from './ContextMenu.vue'

const { t } = useI18n()
import * as fabric from 'fabric'
import { ASSET_TYPES, ASSET_STATUS, getStatusColor, getAssetTypeColor } from '@/config/assetTypes'
import { batchUpdatePositions, clearFloorAssets } from '@/api/asset/visualization'

const props = defineProps({
  floorId: {
    type: [String, Number],
    default: null
  },
  assets: {
    type: Array,
    default: () => []
  },
  /**
   * 只读模式：隐藏所有编辑功能（工具栏编辑按钮、网格、吸附等）
   * 用于招商工作台等纯展示场景
   */
  readOnly: {
    type: Boolean,
    default: false
  },
  /**
   * 是否显示内置图例面板
   * 招商工作台有自己的图例面板，可设为false隐藏内置的
   */
  showLegend: {
    type: Boolean,
    default: true
  },
  /**
   * 是否显示类型筛选面板
   */
  showTypeFilter: {
    type: Boolean,
    default: true
  },
  /**
   * 外部选中的资产ID，用于联动画布高亮
   */
  selectedAssetId: {
    type: [String, Number],
    default: null
  }
})

const emit = defineEmits(['asset-select', 'asset-edit', 'asset-delete', 'asset-create', 'refresh', 'svg-parsed', 'asset-split', 'asset-merge', 'asset-lineage'])

// 状态
const canvasWrapper = ref(null)
const fabricCanvas = ref(null)
const fileInput = ref(null)
const editMode = ref(false)
const drawMode = ref(false)
const currentDrawType = ref(null)
const currentShape = ref('rect') // 当前选中的形状类型
const showGrid = ref(false)
const snapToGridEnabled = ref(false) // 网格吸附开关
const gridSize = ref(50) // 网格大小
const snapThreshold = ref(10) // 吸附阈值（像素）
const selectedAsset = ref(null)
const isDeleting = ref(false) // 防止重复删除
const isClearing = ref(false) // 清除楼层操作中
const zoomLevel = ref(1)
const canvasObjects = ref(new Map()) // key: `${assetType}_${id}` -> fabric object
const selectedTypes = ref(Object.keys(ASSET_TYPES))
const isFullscreen = ref(false)
let canvas = null
let previousSelectedObject = null
let highlightRect = null  // 独立的高亮边框对象

// 右键菜单状态
const contextMenuVisible = ref(false)
const contextMenuPosition = ref({ x: 0, y: 0 })
const contextMenuItems = ref([])
const contextMenuAssets = ref([])    // 缓存右键时的资产列表
const contextMenuFabricObjs = ref([]) // 缓存右键时的fabric对象
const SPLITABLE_TYPES = ['SHOP', 'SHARED_SPACE', 'WAREHOUSE']

// 形状选项
const shapeOptions = computed(() => [
  { value: 'rect', label: t('asset.shape.rect'), icon: '▭' },
  { value: 'circle', label: t('asset.shape.circle'), icon: '●' },
  { value: 'ellipse', label: t('asset.shape.ellipse'), icon: '⬭' },
  { value: 'triangle', label: t('asset.shape.triangle'), icon: '▲' },
  { value: 'diamond', label: t('asset.shape.diamond'), icon: '◆' }
])

// 资产类型选项
const assetTypeOptions = computed(() => {
  return Object.values(ASSET_TYPES).map(item => ({
    value: item.type,
    label: t(item.label),
    color: item.color,
    shape: item.shape
  }))
})

// 状态选项
const statusOptions = computed(() => {
  return Object.values(ASSET_STATUS).map(item => ({
    value: item.value,
    label: t(item.label)
  }))
})

// 过滤后的资产
const filteredAssets = computed(() => {
  if (selectedTypes.value.length === 0) {
    return props.assets
  }
  return props.assets.filter(asset => selectedTypes.value.includes(asset.assetType))
})

// 状态图例数据
const statusLegend = computed(() => {
  const counts = {}
  Object.keys(ASSET_STATUS).forEach(key => {
    counts[key] = 0
  })

  filteredAssets.value.forEach(asset => {
    if (counts[asset.status] !== undefined) {
      counts[asset.status]++
    }
  })

  return Object.entries(ASSET_STATUS).map(([key, config]) => ({
    status: key,
    label: t(config.label),
    color: config.color,
    count: counts[key] || 0
  }))
})

// 获取画布描边颜色（适配暗色模式）
function getCanvasStroke() {
  return getComputedStyle(document.documentElement).getPropertyValue('--text-secondary').trim() || '#333'
}

// 初始化 Fabric.js 画布
function initCanvas() {
  if (!canvasWrapper.value) return

  const wrapper = canvasWrapper.value
  const width = wrapper.clientWidth
  const height = wrapper.clientHeight

  canvas = new fabric.Canvas(fabricCanvas.value, {
    width,
    height,
    backgroundColor: getComputedStyle(document.documentElement).getPropertyValue('--bg-section').trim(),
    selection: true,
    preserveObjectStacking: true,
    renderOnAddRemove: true,
    enableRetinaScaling: false
  })

  // Fabric.js v7 禁用全局对象缓存
  fabric.Object.prototype.objectCaching = false

  setupCanvasEvents()
  window.addEventListener('resize', handleResize)
}

// 设置画布事件
function setupCanvasEvents() {
  if (!canvas) return

  // 滚轮缩放
  canvas.on('mouse:wheel', (opt) => {
    const delta = opt.e.deltaY
    let zoom = canvas.getZoom()
    zoom *= 0.999 ** delta
    zoom = Math.max(0.1, Math.min(5, zoom))
    canvas.zoomToPoint({ x: opt.e.offsetX, y: opt.e.offsetY }, zoom)
    zoomLevel.value = zoom

    opt.e.preventDefault()
    opt.e.stopPropagation()
  })

  canvas.on('mouse:down', (options) => {
    const evt = options.e

    // 右键 → 上下文菜单
    if (evt.button === 2) {
      handleContextMenu(evt, options)
      return
    }

    // 画线拆分模式
    if (splitMode.value) {
      splitMouseDown(options)
      return
    }

    // Alt + 左键 或 中键 开始平移
    if ((evt.altKey || evt.button === 1) && !drawMode.value) {
      isPanning.value = true
      lastPanPosition.value = { x: evt.clientX, y: evt.clientY }
      canvas.selection = false
      canvas.setCursor('grabbing')
      evt.preventDefault()
      return
    }

    // 绘制模式 - 无论点击哪里都开始绘制
    if (drawMode.value && editMode.value) {
      startDrawing(options)
      return
    }

    // 点击空白区域 - 清除选中
    if (!options.target) {
      // 让 Fabric.js 原生处理框选/多选，不手动干预
      // selection:created / selection:updated / selection:cleared 会处理后续
    }
  })

  canvas.on('mouse:move', (options) => {
    // 画线拆分中
    if (splitMode.value && splitDrawing.value) {
      splitMouseMove(options)
      return
    }

    // 平移处理
    if (isPanning.value) {
      const evt = options.e
      const deltaX = evt.clientX - lastPanPosition.value.x
      const deltaY = evt.clientY - lastPanPosition.value.y
      canvas.relativePan({ x: deltaX, y: deltaY })
      lastPanPosition.value = { x: evt.clientX, y: evt.clientY }
      return
    }

    // 绘制中
    if (drawMode.value && isDrawing.value) {
      drawShape(options)
    }
  })

  canvas.on('mouse:up', (options) => {
    // 画线拆分结束
    if (splitMode.value && splitDrawing.value) {
      splitMouseUp(options)
      return
    }

    // 结束平移
    if (isPanning.value) {
      isPanning.value = false
      canvas.selection = true  // 始终允许框选多选
      canvas.setCursor('default')
      return
    }

    // 绘制结束
    if (drawMode.value && isDrawing.value) {
      finishDrawing()
    }
  })

  canvas.on('object:moving', (options) => {
    if (options.target && options.target.assetData && editMode.value) {
      const obj = options.target

      // 网格吸附
      if (snapToGridEnabled.value) {
        const originalLeft = obj.left
        const originalTop = obj.top
        const snappedLeft = snapToGrid(obj.left, gridSize.value, snapThreshold.value)
        const snappedTop = snapToGrid(obj.top, gridSize.value, snapThreshold.value)

        const wasSnapped = {
          x: snappedLeft !== originalLeft,
          y: snappedTop !== originalTop
        }

        obj.set({
          left: snappedLeft,
          top: snappedTop
        })

        // 显示对齐辅助线
        if (wasSnapped.x || wasSnapped.y) {
          showAlignmentLines(snappedLeft, snappedTop, wasSnapped)
        }
      }

      markPositionChanged(obj)
      // 强制重新渲染，解决拖拽时的视觉问题
      obj.setCoords()

      // 同步高亮边框位置
      if (highlightRect && previousSelectedObject === obj) {
        highlightRect.set({ left: obj.left, top: obj.top })
        highlightRect.setCoords()
      }

      canvas.requestRenderAll()
    }
  })

  canvas.on('object:scaling', (options) => {
    if (options.target && options.target.assetData && editMode.value) {
      const obj = options.target

      // 缩放时不进行网格吸附，避免干扰自由调整
      // 网格吸附只在移动(object:moving)时生效

      markPositionChanged(obj)
      obj.setCoords()

      // 同步高亮边框尺寸和位置
      if (highlightRect && previousSelectedObject === obj) {
        const bound = obj.getBoundingRect()
        const zoom = canvas.getZoom()
        highlightRect.set({
          left: obj.left, top: obj.top,
          width: bound.width / zoom, height: bound.height / zoom
        })
        highlightRect.setCoords()
      }

      canvas.requestRenderAll()
    }
  })

  canvas.on('object:modified', () => {
    if (editMode.value) {
      // 不在这里保存，只标记已修改，等待退出编辑模式时统一保存
      canvas.requestRenderAll()
    }
  })

  canvas.on('selection:created', (options) => {
    if (options.selected && options.selected.length > 0 && options.selected[0].assetData) {
      selectAssetObject(options.selected[0])
    }
  })

  canvas.on('selection:updated', (options) => {
    if (options.selected && options.selected.length > 0 && options.selected[0].assetData) {
      selectAssetObject(options.selected[0])
    }
  })

  canvas.on('selection:cleared', () => {
    clearSelectionHighlight()
    selectedAsset.value = null
  })

  // 鼠标悬浮显示Tooltip
  canvas.on('mouse:over', (options) => {
    if (options.target && options.target.assetData) {
      const asset = options.target.assetData
      // 优先使用后端生成的tooltip，否则生成默认提示
      tooltipContent.value = asset.tooltip || generateTooltipContent(asset)
      tooltipVisible.value = true
    }
  })

  canvas.on('mouse:out', (options) => {
    if (options.target && options.target.assetData) {
      tooltipVisible.value = false
    }
  })

  // 鼠标移动更新Tooltip位置
  canvas.on('mouse:move', (options) => {
    if (tooltipVisible.value) {
      const evt = options.e
      tooltipStyle.value = {
        left: `${evt.offsetX + 15}px`,
        top: `${evt.offsetY + 15}px`
      }
    }
  })

  document.addEventListener('keydown', handleKeyDown)
}

// 右键菜单处理
function handleContextMenu(evt, options) {
  evt.preventDefault()
  evt.stopPropagation()

  // 获取当前选中对象
  let activeObjects = canvas.getActiveObjects()
  let selectedAssets = activeObjects
    .filter(obj => obj.assetData)
    .map(obj => obj.assetData)
    .filter(a => SPLITABLE_TYPES.includes(a.assetType))

  // 如果没有已选中对象，检查右键点击的对象
  if (selectedAssets.length === 0 && options.target?.assetData) {
    const clickedAsset = options.target.assetData
    if (SPLITABLE_TYPES.includes(clickedAsset.assetType)) {
      activeObjects = [options.target]
      selectedAssets = [clickedAsset]
    }
  }

  const items = []

  if (selectedAssets.length === 1) {
    // 单选：可拆分 + 可溯源
    items.push({
      key: 'split',
      label: t('asset.splitMerge.contextMenu.split'),
      icon: 'Scissors'
    })
    items.push({
      key: 'lineage',
      label: t('asset.splitMerge.contextMenu.lineage'),
      icon: 'GitBranch'
    })
  } else if (selectedAssets.length >= 2) {
    // 多选：可合并 + 可溯源
    items.push({
      key: 'merge',
      label: t('asset.splitMerge.contextMenu.merge'),
      icon: 'Merge'
    })
    items.push({
      key: 'lineage',
      label: t('asset.splitMerge.contextMenu.lineage'),
      icon: 'GitBranch'
    })
  }

  if (items.length === 0) return

  // 缓存右键时的选中对象，供 handleContextMenuSelect 使用
  contextMenuAssets.value = selectedAssets
  contextMenuFabricObjs.value = activeObjects
  contextMenuPosition.value = { x: evt.clientX, y: evt.clientY }
  contextMenuItems.value = items
  contextMenuVisible.value = true
}

function handleContextMenuSelect(key) {
  const selectedAssets = contextMenuAssets.value
  const activeObjects = contextMenuFabricObjs.value

  if (key === 'split' && selectedAssets.length === 1) {
    const fabricObj = activeObjects.find(obj => obj.assetData && SPLITABLE_TYPES.includes(obj.assetData.assetType))
    enterSplitMode(fabricObj)
  } else if (key === 'merge' && selectedAssets.length >= 2) {
    const objects = activeObjects.filter(obj => obj.assetData && SPLITABLE_TYPES.includes(obj.assetData.assetType))
    const adjacent = checkAdjacent(objects)
    showMergePreview(selectedAssets, objects, adjacent)
    setTimeout(() => {
      emit('asset-merge', { assets: selectedAssets, isAdjacent: adjacent })
    }, 800)
  } else if (key === 'lineage' && selectedAssets.length > 0) {
    const asset = selectedAssets[0]
    emit('asset-lineage', { assetType: asset.assetType, assetId: asset.id })
  }
  contextMenuVisible.value = false
}

// 相邻检测
function checkAdjacent(objects, threshold = 10) {
  if (objects.length < 2) return false
  for (let i = 0; i < objects.length; i++) {
    let foundNeighbor = false
    for (let j = 0; j < objects.length; j++) {
      if (i === j) continue
      const a = objects[i].getBoundingRect()
      const b = objects[j].getBoundingRect()
      const overlapY = a.top < b.top + b.height && a.top + a.height > b.top
      const overlapX = a.left < b.left + b.width && a.left + a.width > b.left
      if ((overlapY && (Math.abs(a.left + a.width - b.left) <= threshold || Math.abs(b.left + b.width - a.left) <= threshold)) ||
          (overlapX && (Math.abs(a.top + a.height - b.top) <= threshold || Math.abs(b.top + b.height - a.top) <= threshold))) {
        foundNeighbor = true
        break
      }
    }
    if (!foundNeighbor) return false
  }
  return true
}

function closeContextMenu() {
  contextMenuVisible.value = false
}

// ==================== 画线拆分模式 ====================
const splitMode = ref(false)
const splitTarget = ref(null)       // 被拆分的 fabric 对象
const splitTargetAsset = ref(null)  // 被拆分的资产数据
const splitLines = ref([])          // 已画的分割线 fabric 对象
const splitDrawing = ref(false)     // 正在画一条线
const splitStartPoint = ref(null)
const splitCurrentLine = ref(null)  // 正在画的临时线
const splitPreviewRects = ref([])   // 预览子区域矩形

function enterSplitMode(fabricObj) {
  if (!canvas || !fabricObj?.assetData) return
  const asset = fabricObj.assetData
  if (!SPLITABLE_TYPES.includes(asset.assetType)) return

  splitMode.value = true
  splitTarget.value = fabricObj
  splitTargetAsset.value = asset

  // 取消当前选中（清除选中高亮框）
  canvas.discardActiveObject()

  // 锁定画布框选和其他对象，但保留目标可接收事件
  canvas.selection = false
  canvas.forEachObject(obj => {
    if (obj !== fabricObj) {
      obj.set({ selectable: false, evented: false })
    }
  })
  fabricObj.set({ selectable: false, evented: true })

  // 高亮目标
  fabricObj.set({ opacity: 0.7 })
  canvas.requestRenderAll()
}

function exitSplitMode() {
  if (!canvas) return

  // 清除分割线和预览
  splitLines.value.forEach(line => canvas.remove(line))
  splitPreviewRects.value.forEach(rect => canvas.remove(rect))
  splitLines.value = []
  splitPreviewRects.value = []
  if (splitCurrentLine.value) {
    canvas.remove(splitCurrentLine.value)
    splitCurrentLine.value = null
  }

  // 恢复所有对象交互（始终 selectable + evented，锁移动/缩放取决于 editMode）
  canvas.forEachObject(obj => {
    if (obj.assetData) {
      obj.set({
        selectable: true,
        evented: true,
        opacity: 1,
        lockMovementX: !editMode.value,
        lockMovementY: !editMode.value,
        lockScalingX: !editMode.value,
        lockScalingY: !editMode.value,
        hasControls: editMode.value,
        hoverCursor: editMode.value ? 'move' : 'pointer'
      })
    }
  })
  canvas.selection = true

  splitMode.value = false
  splitTarget.value = null
  splitTargetAsset.value = null
  splitDrawing.value = false
  splitStartPoint.value = null

  canvas.requestRenderAll()
}

// 拆分模式下鼠标事件
function splitMouseDown(options) {
  if (!splitMode.value || !splitTarget.value) return false
  const evt = options.e
  if (evt.button !== 0) return true // 不处理右键

  const pointer = canvas.getScenePoint(evt)
  const target = splitTarget.value

  // Group 用 originX/originY: center，所以 left/top 是中心点
  const halfW = target.width / 2
  const halfH = target.height / 2
  const left = target.left - halfW
  const top = target.top - halfH
  const right = target.left + halfW
  const bottom = target.top + halfH

  // 检查是否在目标对象范围内
  if (pointer.x < left || pointer.x > right ||
      pointer.y < top || pointer.y > bottom) {
    return true // 点击在目标外部，不做处理
  }

  splitDrawing.value = true
  splitStartPoint.value = { x: pointer.x, y: pointer.y }
  return true
}

function splitMouseMove(options) {
  if (!splitMode.value || !splitDrawing.value) return false
  const pointer = canvas.getScenePoint(options.e)

  // Shift 吸附：约束为水平或垂直
  let endX = pointer.x
  let endY = pointer.y
  if (options.e.shiftKey) {
    const dx = Math.abs(endX - splitStartPoint.value.x)
    const dy = Math.abs(endY - splitStartPoint.value.y)
    if (dx > dy) {
      endY = splitStartPoint.value.y // 水平线
    } else {
      endX = splitStartPoint.value.x // 垂直线
    }
  }

  // 约束到目标对象范围内（Group originX:center，left 是中心点）
  const target = splitTarget.value
  const halfW = target.width / 2
  const halfH = target.height / 2
  const left = target.left - halfW
  const top = target.top - halfH
  const right = target.left + halfW
  const bottom = target.top + halfH
  endX = Math.max(left, Math.min(right, endX))
  endY = Math.max(top, Math.min(bottom, endY))

  if (splitCurrentLine.value) {
    splitCurrentLine.value.set({ x2: endX, y2: endY })
  } else {
    splitCurrentLine.value = new fabric.Line(
      [splitStartPoint.value.x, splitStartPoint.value.y, endX, endY],
      {
        stroke: '#f56c6c',
        strokeWidth: 2,
        strokeDashArray: [6, 3],
        selectable: false,
        evented: false
      }
    )
    canvas.add(splitCurrentLine.value)
  }
  canvas.requestRenderAll()
  return true
}

function splitMouseUp(options) {
  if (!splitMode.value || !splitDrawing.value) return false
  splitDrawing.value = false

  if (splitCurrentLine.value) {
    const dx = Math.abs(splitCurrentLine.value.x2 - splitCurrentLine.value.x1)
    const dy = Math.abs(splitCurrentLine.value.y2 - splitCurrentLine.value.y1)
    // 线段太短则丢弃
    if (dx < 5 && dy < 5) {
      canvas.remove(splitCurrentLine.value)
    } else {
      // 固化线条
      splitCurrentLine.value.set({
        stroke: '#e6a23c',
        strokeWidth: 2,
        strokeDashArray: [],
        selectable: false,
        evented: false
      })
      splitLines.value.push(splitCurrentLine.value)
      updateSplitPreview()
    }
    splitCurrentLine.value = null
  }
  canvas.requestRenderAll()
  return true
}

// 根据已有分割线更新预览子区域
function updateSplitPreview() {
  // 清除旧预览
  splitPreviewRects.value.forEach(r => canvas.remove(r))
  splitPreviewRects.value = []

  const target = splitTarget.value
  if (!target || splitLines.value.length === 0) return

  // Group originX:center → left 是中心点，转为左上角坐标
  const halfW = target.width / 2
  const halfH = target.height / 2
  const x = target.left - halfW
  const y = target.top - halfH
  const w = target.width
  const h = target.height

  // 收集所有分割线，按方向分类
  const hLines = [] // 水平线 → 垂直分割
  const vLines = [] // 垂直线 → 水平分割

  splitLines.value.forEach(line => {
    const dx = Math.abs(line.x2 - line.x1)
    const dy = Math.abs(line.y2 - line.y1)
    if (dx > dy) {
      // 水平线 → 记录Y位置（相对于目标左上角）
      const relY = ((line.y1 + line.y2) / 2) - y
      hLines.push(Math.max(0, Math.min(h, relY)))
    } else {
      // 垂直线 → 记录X位置
      const relX = ((line.x1 + line.x2) / 2) - x
      vLines.push(Math.max(0, Math.min(w, relX)))
    }
  })

  // 生成子区域
  const regions = computeSplitRegions(w, h, hLines, vLines)
  const colors = ['rgba(64,158,255,0.15)', 'rgba(103,194,58,0.15)', 'rgba(230,162,60,0.15)', 'rgba(245,108,108,0.15)',
                   'rgba(144,147,153,0.15)', 'rgba(156,39,176,0.15)']

  regions.forEach((region, idx) => {
    const rect = new fabric.Rect({
      left: x + region.x,
      top: y + region.y,
      width: region.w,
      height: region.h,
      fill: colors[idx % colors.length],
      stroke: '#409EFF',
      strokeWidth: 1,
      strokeDashArray: [4, 2],
      selectable: false,
      evented: false,
      splitIndex: idx
    })
    canvas.add(rect)
    splitPreviewRects.value.push(rect)
  })

  canvas.requestRenderAll()
}

// 计算分割后的子区域
function computeSplitRegions(totalW, totalH, hLines, vLines) {
  // 简化处理：仅支持全部水平分割或全部垂直分割
  const regions = []

  if (hLines.length > 0 && vLines.length === 0) {
    // 水平分割线 → 左右分块
    const sorted = [...hLines].sort((a, b) => a - b)
    const cuts = [0, ...sorted, totalH]
    for (let i = 0; i < cuts.length - 1; i++) {
      regions.push({ x: 0, y: cuts[i], w: totalW, h: cuts[i + 1] - cuts[i] })
    }
  } else if (vLines.length > 0 && hLines.length === 0) {
    // 垂直分割线 → 上下分块
    const sorted = [...vLines].sort((a, b) => a - b)
    const cuts = [0, ...sorted, totalW]
    for (let i = 0; i < cuts.length - 1; i++) {
      regions.push({ x: cuts[i], y: 0, w: cuts[i + 1] - cuts[i], h: totalH })
    }
  } else if (vLines.length > 0 && hLines.length > 0) {
    // 混合分割 → 网格
    const sortedV = [0, ...vLines.sort((a, b) => a - b), totalW]
    const sortedH = [0, ...hLines.sort((a, b) => a - b), totalH]
    for (let i = 0; i < sortedH.length - 1; i++) {
      for (let j = 0; j < sortedV.length - 1; j++) {
        regions.push({
          x: sortedV[j], y: sortedH[i],
          w: sortedV[j + 1] - sortedV[j],
          h: sortedH[i + 1] - sortedH[i]
        })
      }
    }
  }

  return regions
}

// 确认拆分 → 生成子资产数据并emit
function confirmSplit() {
  const target = splitTarget.value
  const asset = splitTargetAsset.value
  if (!target || !asset) return

  // Group originX:center → 转为左上角坐标
  const halfW = target.width / 2
  const halfH = target.height / 2
  const x = target.left - halfW
  const y = target.top - halfH
  const w = target.width
  const h = target.height
  const totalArea = asset.area || 0

  // 收集分割线
  const hLines = []
  const vLines = []
  splitLines.value.forEach(line => {
    const dx = Math.abs(line.x2 - line.x1)
    const dy = Math.abs(line.y2 - line.y1)
    if (dx > dy) {
      hLines.push(((line.y1 + line.y2) / 2) - y)
    } else {
      vLines.push(((line.x1 + line.x2) / 2) - x)
    }
  })

  const regions = computeSplitRegions(w, h, hLines, vLines)
  if (regions.length < 2) {
    ElMessage.warning(t('asset.splitMerge.splitCount'))
    return
  }

  // 按面积比例分配
  const totalPixelArea = regions.reduce((s, r) => s + r.w * r.h, 0)
  const items = regions.map((region, idx) => ({
    newCode: (asset.code || '') + '-' + (idx + 1),
    newName: (asset.name || '') + '-' + (idx + 1),
    newArea: Math.round(totalArea * (region.w * region.h) / totalPixelArea * 100) / 100,
    newPosition: {
      x: Math.round((x + region.x) * 100) / 100,
      y: Math.round((y + region.y) * 100) / 100,
      width: Math.round(region.w * 100) / 100,
      height: Math.round(region.h * 100) / 100
    }
  }))

  // 修正面积合计误差
  const sumArea = items.reduce((s, i) => s + i.newArea, 0)
  if (totalArea > 0 && Math.abs(sumArea - totalArea) > 0.01) {
    items[0].newArea = Math.round((items[0].newArea + totalArea - sumArea) * 100) / 100
  }

  emit('asset-split', { ...asset, _splitItems: items, _splitMethod: 'CANVAS' })
  exitSplitMode()
  ElMessage.success('已生成 ' + items.length + ' 个子资产，请在弹出的表单中确认')
}

// 撤销最后一条分割线
function undoSplitLine() {
  if (splitLines.value.length === 0) return
  const line = splitLines.value.pop()
  canvas.remove(line)
  updateSplitPreview()
}

// ==================== 合并预览模式 ====================
const mergePreviewActive = ref(false)
const mergePreviewAssets = ref([])
const mergePreviewRects = ref([])
const mergePreviewLines = ref([])

function showMergePreview(assetDataList, fabricObjects, adjacent) {
  if (!canvas || fabricObjects.length < 2) return
  mergePreviewActive.value = true
  mergePreviewAssets.value = assetDataList

  clearMergePreview()

  if (adjacent) {
    // 相邻 → 绘制外接矩形
    let minX = Infinity, minY = Infinity, maxX = -Infinity, maxY = -Infinity
    fabricObjects.forEach(obj => {
      const rect = obj.getBoundingRect()
      minX = Math.min(minX, rect.left)
      minY = Math.min(minY, rect.top)
      maxX = Math.max(maxX, rect.left + rect.width)
      maxY = Math.max(maxY, rect.top + rect.height)
    })

    const outline = new fabric.Rect({
      left: minX, top: minY,
      width: maxX - minX, height: maxY - minY,
      fill: 'rgba(103,194,58,0.08)',
      stroke: '#67c23a',
      strokeWidth: 2,
      strokeDashArray: [8, 4],
      selectable: false,
      evented: false
    })
    canvas.add(outline)
    mergePreviewRects.value.push(outline)
  } else {
    // 非相邻 → 虚线连接
    for (let i = 0; i < fabricObjects.length - 1; i++) {
      const a = fabricObjects[i]
      const b = fabricObjects[i + 1]
      const aRect = a.getBoundingRect()
      const bRect = b.getBoundingRect()
      const line = new fabric.Line(
        [
          aRect.left + aRect.width / 2,
          aRect.top + aRect.height / 2,
          bRect.left + bRect.width / 2,
          bRect.top + bRect.height / 2
        ],
        {
          stroke: '#e6a23c',
          strokeWidth: 2,
          strokeDashArray: [6, 4],
          selectable: false,
          evented: false
        }
      )
      canvas.add(line)
      mergePreviewLines.value.push(line)
    }

    // 外接矩形（虚线）
    let minX = Infinity, minY = Infinity, maxX = -Infinity, maxY = -Infinity
    fabricObjects.forEach(obj => {
      const rect = obj.getBoundingRect()
      minX = Math.min(minX, rect.left)
      minY = Math.min(minY, rect.top)
      maxX = Math.max(maxX, rect.left + rect.width)
      maxY = Math.max(maxY, rect.top + rect.height)
    })
    const outline = new fabric.Rect({
      left: minX, top: minY,
      width: maxX - minX, height: maxY - minY,
      fill: 'rgba(230,162,60,0.05)',
      stroke: '#e6a23c',
      strokeWidth: 1.5,
      strokeDashArray: [8, 4],
      selectable: false,
      evented: false
    })
    canvas.add(outline)
    mergePreviewRects.value.push(outline)
  }

  // 高亮所有选中资产
  fabricObjects.forEach(obj => {
    obj.set({ opacity: 0.6 })
  })

  canvas.requestRenderAll()
}

function clearMergePreview() {
  mergePreviewRects.value.forEach(r => canvas.remove(r))
  mergePreviewLines.value.forEach(l => canvas.remove(l))
  mergePreviewRects.value = []
  mergePreviewLines.value = []

  // 恢复透明度
  if (mergePreviewAssets.value.length > 0) {
    canvas.forEachObject(obj => {
      if (obj.assetData) {
        obj.set({ opacity: 1 })
      }
    })
  }

  mergePreviewActive.value = false
  mergePreviewAssets.value = []
  canvas.requestRenderAll()
}

// 生成Tooltip内容
function generateTooltipContent(asset) {
  const parts = []
  if (asset.name || asset.code) {
    parts.push(asset.name || asset.code)
  }
  if (asset.area) {
    parts.push(`${asset.area}㎡`)
  }
  if (asset.status) {
    const statusMap = {
      RENTED: t('asset.visual.statusRented'),
      AVAILABLE: t('asset.visual.statusAvailable'),
      RESERVED: t('asset.visual.statusReserved'),
      MAINTENANCE: t('asset.visual.statusMaintenance')
    }
    parts.push(statusMap[asset.status] || asset.status)
  }
  if (asset.businessTypeName) {
    parts.push(asset.businessTypeName)
  }
  return parts.join(' | ') || t('asset.visual.assetInfo')
}

// 绘制相关状态
const isDrawing = ref(false)
const startPoint = ref(null)
const drawingRect = ref(null)
const positionChanges = ref(new Map())

// 平移相关状态
const isPanning = ref(false)
const lastPanPosition = ref({ x: 0, y: 0 })

// 底图状态
const hasBackground = ref(false)
const pendingClearBgFloorId = ref(null)  // 记录待清除底图的楼层ID（延迟到退出编辑时持久化）
// SVG背景原始尺寸（用于资产位置换算）
const bgSvgInfo = ref({ width: 0, height: 0 })
// 加载背景时的canvas尺寸（用于与bgSvgInfo比例换算，避免resize后比例失调）
const bgCanvasSize = ref({ width: 0, height: 0 })

// Tooltip相关状态
const tooltipVisible = ref(false)
const tooltipContent = ref('')
const tooltipStyle = ref({
  left: '0px',
  top: '0px'
})

// 网格吸附算法
function snapToGrid(value, gridSize, threshold) {
  const nearestGrid = Math.round(value / gridSize) * gridSize
  const distance = Math.abs(value - nearestGrid)
  return distance <= threshold ? nearestGrid : value
}

function startDrawing(options) {
  if (!canvas || !currentDrawType.value) return

  isDrawing.value = true
  // Fabric.js v6+ 使用 getScenePoint 替代 getPointer
  const pointer = canvas.getScenePoint(options.e)
  startPoint.value = { x: pointer.x, y: pointer.y }

  const typeConfig = ASSET_TYPES[currentDrawType.value]
  const color = typeConfig ? typeConfig.color : '#409EFF'

  // 根据当前选中的形状类型创建绘制对象
  drawingRect.value = createDrawingShape(currentShape.value, color)

  canvas.add(drawingRect.value)
}

// 形状绘制器工厂方法
function createDrawingShape(shapeType, color) {
  const baseConfig = {
    left: startPoint.value.x,
    top: startPoint.value.y,
    fill: `${color}40`,
    stroke: color,
    strokeWidth: 2,
    selectable: false
  }

  switch (shapeType) {
    case 'circle':
      return new fabric.Circle({
        ...baseConfig,
        radius: 0,
        originX: 'center',
        originY: 'center'
      })
    case 'ellipse':
      return new fabric.Ellipse({
        ...baseConfig,
        rx: 0,
        ry: 0,
        originX: 'center',
        originY: 'center'
      })
    case 'triangle':
      return new fabric.Triangle({
        ...baseConfig,
        width: 0,
        height: 0
      })
    case 'diamond':
      // 菱形使用 Polygon
      return new fabric.Polygon([
        { x: 0, y: 0 },
        { x: 0, y: 0 },
        { x: 0, y: 0 },
        { x: 0, y: 0 }
      ], {
        ...baseConfig
      })
    case 'rect':
    default:
      return new fabric.Rect({
        ...baseConfig,
        width: 0,
        height: 0
      })
  }
}

function drawShape(options) {
  if (!canvas || !drawingRect.value) return

  // Fabric.js v6+ 使用 getScenePoint 替代 getPointer
  const pointer = canvas.getScenePoint(options.e)
  const point = { x: pointer.x, y: pointer.y }

  updateDrawingShape(drawingRect.value, currentShape.value, startPoint.value, point)
  canvas.renderAll()
}

// 更新绘制中的形状
function updateDrawingShape(shape, shapeType, start, current) {
  const width = Math.abs(current.x - start.x)
  const height = Math.abs(current.y - start.y)
  const left = Math.min(current.x, start.x)
  const top = Math.min(current.y, start.y)
  const centerX = (start.x + current.x) / 2
  const centerY = (start.y + current.y) / 2

  switch (shapeType) {
    case 'circle':
      // 圆形：使用宽高中的较小值作为直径
      const radius = Math.min(width, height) / 2
      shape.set({
        radius: radius,
        left: centerX,
        top: centerY
      })
      break
    case 'ellipse':
      // 椭圆：使用宽高的一半作为半径
      shape.set({
        rx: width / 2,
        ry: height / 2,
        left: centerX,
        top: centerY
      })
      break
    case 'triangle':
      // 三角形：拖拽矩形边界框
      shape.set({
        width: width,
        height: height,
        left: left,
        top: top
      })
      break
    case 'diamond':
      // 菱形：四个顶点在矩形边界框的中点
      const points = [
        { x: centerX, y: top },           // 上顶点
        { x: left + width, y: centerY },  // 右顶点
        { x: centerX, y: top + height },  // 下顶点
        { x: left, y: centerY }           // 左顶点
      ]
      shape.set({ points: points })
      break
    case 'rect':
    default:
      // 矩形
      shape.set({
        width: width,
        height: height,
        left: left,
        top: top
      })
      break
  }
}

function finishDrawing() {
  isDrawing.value = false

  if (!drawingRect.value) {
    exitDrawMode()
    return
  }

  // 检查尺寸（根据形状类型判断）
  const shape = drawingRect.value
  let isValidSize = false

  switch (currentShape.value) {
    case 'circle':
      isValidSize = shape.radius >= 10
      break
    case 'ellipse':
      isValidSize = shape.rx >= 10 && shape.ry >= 10
      break
    default:
      isValidSize = shape.width >= 20 && shape.height >= 20
      break
  }

  if (!isValidSize) {
    canvas.remove(drawingRect.value)
    drawingRect.value = null
    exitDrawMode()
    return
  }

  // 生成 position 数据
  const position = generatePositionData(shape, currentShape.value)

  const newAsset = {
    assetType: currentDrawType.value,
    position: position
  }

  canvas.remove(drawingRect.value)
  drawingRect.value = null
  exitDrawMode()

  emit('asset-create', newAsset)
}

// 从 Fabric.js 形状生成 position 数据
function generatePositionData(shape, shapeType) {
  const position = { shape: shapeType }

  switch (shapeType) {
    case 'circle':
      // 圆形：边界框 = 直径
      const diameter = shape.radius * 2
      position.x = shape.left - shape.radius
      position.y = shape.top - shape.radius
      position.width = diameter
      position.height = diameter
      position.shapeParams = { radius: shape.radius }
      break
    case 'ellipse':
      // 椭圆：边界框 = 长轴和短轴
      position.x = shape.left - shape.rx
      position.y = shape.top - shape.ry
      position.width = shape.rx * 2
      position.height = shape.ry * 2
      position.shapeParams = { rx: shape.rx, ry: shape.ry }
      break
    case 'triangle':
    case 'diamond':
      // 三角形和菱形：使用边界框
      position.x = shape.left
      position.y = shape.top
      position.width = shape.width || shape.getScaledWidth()
      position.height = shape.height || shape.getScaledHeight()
      break
    case 'rect':
    default:
      // 矩形：直接使用边界框
      position.x = shape.left
      position.y = shape.top
      position.width = shape.width
      position.height = shape.height
      break
  }

  return position
}

// 退出绘制模式，恢复对象可选状态
function exitDrawMode() {
  drawMode.value = false
  currentDrawType.value = null

  if (canvas) {
    canvas.selection = true  // 始终允许框选多选
    canvas.defaultCursor = 'default'
    canvasObjects.value.forEach(obj => {
      obj.set({
        selectable: true,
        evented: true,
        lockMovementX: !editMode.value,
        lockMovementY: !editMode.value,
        lockScalingX: !editMode.value,
        lockScalingY: !editMode.value,
        hasControls: editMode.value,
        hoverCursor: editMode.value ? 'move' : 'pointer'
      })
    })
    canvas.renderAll()
  }
}

function clearSelectionHighlight() {
  // 移除独立高亮矩形
  if (highlightRect && canvas) {
    canvas.remove(highlightRect)
    highlightRect = null
  }
  previousSelectedObject = null
  canvas?.requestRenderAll()
}

function selectAssetObject(fabricObject) {
  if (!fabricObject || !fabricObject.assetData) return

  // 同一对象重复选中时跳过
  if (previousSelectedObject === fabricObject) {
    selectedAsset.value = { ...fabricObject.assetData }
    emit('asset-select', selectedAsset.value)
    return
  }

  // 清除上一个高亮
  clearSelectionHighlight()

  // 创建独立的高亮边框矩形，叠加在选中对象上方
  // 不修改 Group 内部子对象，避免 Fabric.js v7 Group 缓存刷新问题
  // 直接使用 Group 的 width/height（不含 getBoundingRect 的 stroke 外扩）
  const w = fabricObject.width * fabricObject.scaleX
  const h = fabricObject.height * fabricObject.scaleY

  highlightRect = new fabric.Rect({
    left: fabricObject.left,
    top: fabricObject.top,
    width: w,
    height: h,
    originX: 'center',
    originY: 'center',
    fill: 'transparent',
    stroke: '#FF4081',
    strokeWidth: 3,
    strokeDashArray: [8, 4],
    rx: 6,
    ry: 6,
    selectable: false,
    evented: false,
    excludeFromExport: true,
    objectCaching: false,
    shadow: new fabric.Shadow({ color: 'rgba(255, 64, 129, 0.5)', blur: 12 })
  })

  canvas.add(highlightRect)
  canvas.bringObjectToFront(fabricObject)
  canvas.bringObjectToFront(highlightRect)
  canvas.requestRenderAll()

  previousSelectedObject = fabricObject
  selectedAsset.value = { ...fabricObject.assetData }
  emit('asset-select', selectedAsset.value)
}

function markPositionChanged(fabricObject) {
  if (!fabricObject || !fabricObject.assetData) return

  const key = `${fabricObject.assetData.assetType}_${fabricObject.assetData.id}`
  // Group 使用中心点作为原点，需要转换为左上角坐标
  const width = Math.round(fabricObject.getScaledWidth())
  const height = Math.round(fabricObject.getScaledHeight())
  const x = Math.round(fabricObject.left - width / 2)
  const y = Math.round(fabricObject.top - height / 2)
  // ID 作为字符串发送，避免 JavaScript 精度丢失
  const id = String(fabricObject.assetData.id)

  console.log('位置变化:', { id, x, y, width, height })

  positionChanges.value.set(key, {
    id,
    assetType: fabricObject.assetData.assetType,
    position: { x, y, width, height }
  })
}

async function savePositionChanges() {
  if (positionChanges.value.size === 0) {
    console.log('没有位置变化需要保存')
    return
  }

  try {
    const positions = Array.from(positionChanges.value.values())
    console.log('保存位置变化:', positions)
    const res = await batchUpdatePositions(positions)
    console.log('保存位置结果:', res)
    if (res.code === 200) {
      positionChanges.value.clear()
      // 移除 emit('refresh')，避免触发页面刷新
      // 位置已在内存中更新，无需刷新整个页面
    } else {
      console.error('保存位置失败:', res.message)
    }
  } catch (error) {
    console.error('保存位置失败', error)
  }
}

function updateSelectedAsset() {
  if (!selectedAsset.value || !selectedAsset.value.id) return

  const key = `${selectedAsset.value.assetType}_${selectedAsset.value.id}`
  const fabricObject = canvasObjects.value.get(key)

  if (fabricObject) {
    // 更新 Group 内部的 Rect 填充色和 Text 文字
    const objects = fabricObject.getObjects()
    if (objects && objects.length >= 2) {
      const rect = objects[0]  // 第一个是 Rect
      const text = objects[1]  // 第二个是 Text
      rect.set('fill', getStatusColor(selectedAsset.value.status))
      text.set('text', selectedAsset.value.name || selectedAsset.value.code)
    }
    fabricObject.assetData = { ...selectedAsset.value }
    canvas?.renderAll()
  }

  emit('asset-edit', selectedAsset.value)
}

// 创建资产形状对象（用于渲染）
function createAssetShape(shapeType, options) {
  const baseConfig = {
    left: 0,
    top: 0,
    fill: options.fill,
    stroke: options.stroke,
    strokeWidth: options.strokeWidth,
    originX: 'center',
    originY: 'center',
    selectable: false,
    evented: false,
    objectCaching: false
  }

  switch (shapeType) {
    case 'circle':
      // 圆形：使用 shapeParams.radius 或根据宽高计算
      const radius = options.shapeParams?.radius || Math.min(options.width, options.height) / 2
      return new fabric.Circle({
        ...baseConfig,
        radius: radius
      })
    case 'ellipse':
      // 椭圆：使用 shapeParams 或根据宽高计算
      const rx = options.shapeParams?.rx || options.width / 2
      const ry = options.shapeParams?.ry || options.height / 2
      return new fabric.Ellipse({
        ...baseConfig,
        rx: rx,
        ry: ry
      })
    case 'triangle':
      // 三角形
      return new fabric.Triangle({
        ...baseConfig,
        width: options.width,
        height: options.height
      })
    case 'diamond':
      // 菱形：使用 Polygon
      const w = options.width
      const h = options.height
      const points = [
        { x: 0, y: -h / 2 },      // 上顶点
        { x: w / 2, y: 0 },       // 右顶点
        { x: 0, y: h / 2 },       // 下顶点
        { x: -w / 2, y: 0 }       // 左顶点
      ]
      return new fabric.Polygon(points, {
        ...baseConfig
      })
    case 'rect':
    default:
      // 矩形
      return new fabric.Rect({
        ...baseConfig,
        width: options.width,
        height: options.height,
        rx: 4,
        ry: 4
      })
  }
}

function renderAssets() {
  if (!canvas) return

  // 保存当前视口状态（缩放/平移），重绘后恢复
  const savedTransform = canvas.viewportTransform ? [...canvas.viewportTransform] : null

  // 清除对齐辅助线
  clearAlignmentLines()

  // 重置高亮状态（对象即将被销毁）
  clearSelectionHighlight()
  previousSelectedObject = null

  // 记录刷新前已有的资源key，用于识别新增资源
  const previousKeys = new Set(canvasObjects.value.keys())

  // 清除所有资产对象（包括可能不在 Map 中的对象）
  const allObjects = canvas.getObjects()
  allObjects.forEach((obj) => {
    // 只移除有 assetData 的对象（资产对象），保留网格线等
    if (obj.assetData) {
      canvas.remove(obj)
    }
  })
  canvasObjects.value.clear()

  filteredAssets.value.forEach(asset => {
    // 优先使用未保存的本地位置变化，避免刷新时资源跳回旧位置
    const posKey = `${asset.assetType}_${asset.id}`
    const pendingChange = positionChanges.value.get(posKey)
    const position = pendingChange
      ? { ...asset.position, ...pendingChange.position }
      : (asset.position || { x: 100, y: 100, width: 80, height: 60 })
    const typeConfig = ASSET_TYPES[asset.assetType]
    // 优先使用传入的fill颜色（图层颜色），如果没有则使用状态颜色
    const fillColor = asset.fill || getStatusColor(asset.status)
    const rectWidth = position.width || 80
    const rectHeight = position.height || 60
    const codePart = asset.code || ''
    const namePart = asset.name || ''
    const displayText = codePart && namePart ? `${codePart}\n${namePart}` : (codePart || namePart || '-')

    // 获取形状类型（向后兼容，默认为矩形）
    const shapeType = position.shape || 'rect'

    // 如果有SVG背景，按背景图比例换算位置坐标（SVG像素 → canvas像素）
    let renderX = position.x || 100
    let renderY = position.y || 100
    let renderW = rectWidth
    let renderH = rectHeight
    if (bgSvgInfo.value.width > 0 && bgCanvasSize.value.width > 0) {
      const scaleX = bgCanvasSize.value.width / bgSvgInfo.value.width
      const scaleY = bgCanvasSize.value.height / bgSvgInfo.value.height
      renderX = (position.x || 0) * scaleX
      renderY = (position.y || 0) * scaleY
      renderW = rectWidth * scaleX
      renderH = rectHeight * scaleY
    }

    // 创建形状对象（相对于Group中心的坐标，所以是0,0）
    const shape = createAssetShape(shapeType, {
      width: renderW,
      height: renderH,
      fill: fillColor,
      stroke: typeConfig ? typeConfig.color : getCanvasStroke(),
      strokeWidth: 2,
      shapeParams: position.shapeParams
    })

    // 创建文字标签（相对于Group中心）
    const text = new fabric.Text(displayText, {
      left: 0,
      top: 0,
      fontSize: 12,
      fontWeight: 'bold',
      fill: '#ffffff',
      textAlign: 'center',
      originX: 'center',
      originY: 'center',
      selectable: false,
      evented: false,
      objectCaching: false
    })

    // 使用 Group 将形状和文字组合
    const group = new fabric.Group([shape, text], {
      left: renderX + renderW / 2,
      top: renderY + renderH / 2,
      originX: 'center',
      originY: 'center',
      selectable: true,       // 始终可选（支持多选和右键菜单）
      evented: true,          // 始终响应事件
      lockMovementX: !editMode.value,
      lockMovementY: !editMode.value,
      lockScalingX: !editMode.value,
      lockScalingY: !editMode.value,
      lockRotation: true,
      lockUniScaling: false, // 允许非等比例缩放，可以单独调整宽度或高度
      hasControls: editMode.value,
      hasBorders: true,
      hoverCursor: editMode.value ? 'move' : 'pointer',
      subTargetCheck: false,
      objectCaching: false
    })

    // 存储资产数据
    group.assetData = asset

    const key = `${asset.assetType}_${asset.id}`

    // 新增资源高亮：虚线边框 + 发光阴影，3秒后自动消除
    const isNewAsset = previousKeys.size > 0 && !previousKeys.has(key)
    if (isNewAsset) {
      group.set({
        shadow: new fabric.Shadow({ color: 'rgba(76, 175, 80, 0.7)', blur: 16, offsetX: 0, offsetY: 0 }),
        strokeWidth: 0
      })
      // 给内部shape加虚线边框
      const innerShape = group.getObjects()[0]
      if (innerShape) {
        innerShape.set({
          stroke: '#4CAF50',
          strokeWidth: 3,
          strokeDashArray: [6, 3]
        })
      }
      // 3秒后恢复正常样式
      setTimeout(() => {
        group.set({ shadow: null })
        if (innerShape) {
          const tc = ASSET_TYPES[asset.assetType]
          innerShape.set({
            stroke: tc ? tc.color : getCanvasStroke(),
            strokeWidth: 2,
            strokeDashArray: null
          })
        }
        canvas?.requestRenderAll()
      }, 3000)
    }

    canvas.add(group)
    canvasObjects.value.set(key, group)
  })

  // 恢复视口状态（缩放/平移），保持编辑模式下的视图位置不变
  if (savedTransform) {
    canvas.setViewportTransform(savedTransform)
  }
  // 保持编辑模式下画布的选择状态
  if (editMode.value) {
    canvas.selection = !drawMode.value
  }
  canvas.renderAll()
}


async function toggleEditMode() {
  const wasEditMode = editMode.value
  editMode.value = !editMode.value

  // 退出编辑模式时保存未保存的位置更改
  if (wasEditMode && !editMode.value) {
    await savePositionChanges()
    // 提交待清除的底图
    if (pendingClearBgFloorId.value) {
      localStorage.removeItem(`floor_bg_${pendingClearBgFloorId.value}`)
      pendingClearBgFloorId.value = null
    }
    // 清除对齐辅助线
    clearAlignmentLines()
    // 关闭网格吸附
    snapToGridEnabled.value = false
  }

  canvasObjects.value.forEach(obj => {
    obj.set({
      selectable: true,  // 始终可选
      lockMovementX: !editMode.value,
      lockMovementY: !editMode.value,
      lockScalingX: !editMode.value,
      lockScalingY: !editMode.value,
      hasControls: editMode.value,
      hoverCursor: editMode.value ? 'move' : 'pointer'
    })
  })

  // 绘制模式下禁用选择框
  if (canvas) {
    canvas.selection = editMode.value && !drawMode.value
  }

  canvas?.renderAll()
}

function handleDrawCommand(assetType) {
  // 确保进入编辑模式
  if (!editMode.value) {
    editMode.value = true
    // 更新所有对象的可编辑状态
    canvasObjects.value.forEach(obj => {
      obj.set({
        selectable: true,
        lockMovementX: false,
        lockMovementY: false,
        lockScalingX: false,
        lockScalingY: false,
        hasControls: true,
        hoverCursor: 'move'
      })
    })
  }

  currentDrawType.value = assetType
  drawMode.value = true

  // 绘制模式下禁用对象选择，避免干扰绘制
  if (canvas) {
    canvas.selection = false
    canvas.discardActiveObject()
    canvas.defaultCursor = 'crosshair'
    canvasObjects.value.forEach(obj => {
      obj.set({
        selectable: false,
        evented: false
      })
    })
    canvas.renderAll()
  }
}

function deleteSelected() {
  if (!selectedAsset.value || !selectedAsset.value.id || isDeleting.value) return

  // 设置删除中状态，防止重复点击
  isDeleting.value = true

  // 保存要删除的对象引用
  const assetToDelete = selectedAsset.value
  const objToRemove = canvasObjects.value.get(assetToDelete.id)

  // 触发删除事件
  emit('asset-delete', assetToDelete, () => {
    // 删除成功回调：直接从画布移除对象，不触发完整渲染
    if (objToRemove) {
      canvas.remove(objToRemove)
      canvasObjects.value.delete(assetToDelete.id)
      canvas.renderAll()
    }
    selectedAsset.value = null
    isDeleting.value = false
  }, () => {
    // 删除失败或取消回调
    isDeleting.value = false
  })
}

function clearSelection() {
  selectedAsset.value = null
  canvas?.discardActiveObject()
  canvas?.renderAll()
}

function handleEditAsset() {
  if (selectedAsset.value) {
    emit('asset-edit', selectedAsset.value)
  }
}

function handleCopyAsset() {
  if (!selectedAsset.value || !previousSelectedObject) return

  const asset = selectedAsset.value
  const obj = previousSelectedObject

  // 计算偏移位置（向右下角偏移30像素）
  const offsetX = 30
  const offsetY = 30
  const w = obj.width * (obj.scaleX || 1)
  const h = obj.height * (obj.scaleY || 1)
  const originLeft = obj.left - w / 2 // 反算左上角坐标（originX: 'center'）
  const originTop = obj.top - h / 2

  const position = {
    x: originLeft + offsetX,
    y: originTop + offsetY,
    width: asset.position?.width || w,
    height: asset.position?.height || h,
    shape: asset.position?.shape || 'rect',
    shapeParams: asset.position?.shapeParams
  }

  const newAsset = {
    assetType: asset.assetType,
    position: position
  }

  emit('asset-create', newAsset)
}

function handleTypeFilterChange() {
  renderAssets()
}

function zoomIn() {
  zoomLevel.value = Math.min(zoomLevel.value + 0.1, 5)
  canvas?.setZoom(zoomLevel.value)
}

function zoomOut() {
  zoomLevel.value = Math.max(zoomLevel.value - 0.1, 0.1)
  canvas?.setZoom(zoomLevel.value)
}

function resetView() {
  zoomLevel.value = 1
  canvas?.setZoom(1)
  canvas?.absolutePan({ x: 0, y: 0 })
}

function toggleFullscreen() {
  const container = document.querySelector('.asset-visual-container')
  if (!container) return

  if (!isFullscreen.value) {
    // 进入全屏
    if (container.requestFullscreen) {
      container.requestFullscreen()
    } else if (container.webkitRequestFullscreen) {
      container.webkitRequestFullscreen()
    } else if (container.mozRequestFullScreen) {
      container.mozRequestFullScreen()
    } else if (container.msRequestFullscreen) {
      container.msRequestFullscreen()
    }
  } else {
    // 退出全屏
    if (document.exitFullscreen) {
      document.exitFullscreen()
    } else if (document.webkitExitFullscreen) {
      document.webkitExitFullscreen()
    } else if (document.mozCancelFullScreen) {
      document.mozCancelFullScreen()
    } else if (document.msExitFullscreen) {
      document.msExitFullscreen()
    }
  }
}

// 监听全屏状态变化
function handleFullscreenChange() {
  isFullscreen.value = !!(
    document.fullscreenElement ||
    document.webkitFullscreenElement ||
    document.mozFullScreenElement ||
    document.msFullscreenElement
  )

  // 全屏状态变化时调整画布大小
  nextTick(() => {
    handleResize()
  })
}

function importBackground() {
  // 检查是否有已有图层（底图或资产），若有则提示用户是清除还是取消
  const hasExistingBg = hasBackground.value
  const hasCanvasObjects = canvas ? canvas.getObjects().length > 0 : false
  if (hasExistingBg || hasCanvasObjects) {
    ElMessageBox.confirm(
      t('asset.visual.confirmSvgBgWithExisting'),
      t('asset.visual.confirmSvgBgTitle'),
      {
        confirmButtonText: t('common.confirm'),
        cancelButtonText: t('common.cancel'),
        type: 'warning'
      }
    ).then(() => {
      // 确认：清空整个画布，然后继续打开文件选择
      canvas.clear()
      hasBackground.value = false
      bgSvgInfo.value = { width: 0, height: 0 }
      bgCanvasSize.value = { width: 0, height: 0 }
      fileInput.value?.click()
    }).catch(() => {
      // 取消：什么都不做
    })
    return
  }
  // 无已有图层，直接打开文件选择
  fileInput.value?.click()
}

function handleFileChange(e) {
  const file = e.target.files?.[0]
  if (!file) return

  // 检测是否为SVG文件
  const isSvg = file.type === 'image/svg+xml' || file.name.toLowerCase().endsWith('.svg')

  if (isSvg) {
    // SVG走解析流程：解析图形 + 触发预览弹窗（不在此处加载底图，等用户确认后再加载）
    const textReader = new FileReader()
    textReader.onload = (event) => {
      try {
        const svgContent = event.target.result
        const { shapes, cleanSvgContent } = parseSVGShapes(svgContent)
        emit('svg-parsed', { shapes, svgContent, cleanSvgContent })
      } catch (error) {
        console.error('SVG解析失败', error)
      }
    }
    textReader.readAsText(file)
  } else {
    // 非SVG走原有底图流程
    const reader = new FileReader()
    reader.onload = async (event) => {
      try {
        const dataUrl = event.target.result
        await applyBackgroundImage(dataUrl)
        // 持久化到 localStorage（按楼层存储）
        if (props.floorId) {
          try {
            localStorage.setItem(`floor_bg_${props.floorId}`, dataUrl)
          } catch (storageErr) {
            console.warn('底图过大，无法存入localStorage，仅在当前会话中保留', storageErr)
          }
        }
      } catch (error) {
        console.error('加载背景图失败', error)
      }
    }
    reader.readAsDataURL(file)
  }
  // 重置 input，允许重复选择同一文件
  e.target.value = ''
}

/**
 * 解析SVG内容，提取所有图形元素的几何和属性信息
 * 同时生成干净底图SVG（移除被识别为资产的shape，保留建筑轮廓/网格线/标注等）
 * @param {string} svgContent SVG文件的文本内容
 * @returns {{shapes: Array, cleanSvgContent: string|null}} 形状数组 + 干净底图SVG文本
 */
function parseSVGShapes(svgContent) {
  const parser = new DOMParser()
  const doc = parser.parseFromString(svgContent, 'image/svg+xml')
  const svgEl = doc.querySelector('svg')
  if (!svgEl) return { shapes: [], cleanSvgContent: null }

  // 支持的图形元素选择器
  const shapeSelectors = 'rect, circle, ellipse, polygon, path'
  const elements = svgEl.querySelectorAll(shapeSelectors)
  const shapes = []
  // 记录需要从背景SVG中移除的DOM元素（被识别为资产的shape）
  const assetElementsToRemove = []

  elements.forEach((el, index) => {
    const tagName = el.tagName.toLowerCase()

    // 提取SVG属性
    const dataType = el.getAttribute('data-type') || null
    const dataName = el.getAttribute('data-name') || null
    const dataCode = el.getAttribute('data-code') || null
    const actualArea = parseFloat(el.getAttribute('data-actual_area')) || null
    const id = el.getAttribute('id') || null
    const className = el.getAttribute('class') || null
    const fillColor = el.getAttribute('fill') || null
    const strokeColor = el.getAttribute('stroke') || null
    const strokeWidth = parseFloat(el.getAttribute('stroke-width') || '0')

    // 提取几何属性（根据元素类型）
    let x = 0, y = 0, width = 0, height = 0
    let shapeType = 'rect'

    switch (tagName) {
      case 'rect': {
        x = parseFloat(el.getAttribute('x') || '0')
        y = parseFloat(el.getAttribute('y') || '0')
        width = parseFloat(el.getAttribute('width') || '0')
        height = parseFloat(el.getAttribute('height') || '0')
        shapeType = 'rect'
        break
      }
      case 'circle': {
        const cx = parseFloat(el.getAttribute('cx') || '0')
        const cy = parseFloat(el.getAttribute('cy') || '0')
        const r = parseFloat(el.getAttribute('r') || '0')
        x = cx - r
        y = cy - r
        width = r * 2
        height = r * 2
        shapeType = 'circle'
        break
      }
      case 'ellipse': {
        const cx = parseFloat(el.getAttribute('cx') || '0')
        const cy = parseFloat(el.getAttribute('cy') || '0')
        const rx = parseFloat(el.getAttribute('rx') || '0')
        const ry = parseFloat(el.getAttribute('ry') || '0')
        x = cx - rx
        y = cy - ry
        width = rx * 2
        height = ry * 2
        shapeType = 'ellipse'
        break
      }
      case 'polygon': {
        const points = el.getAttribute('points')
        if (points) {
          const coords = points.trim().split(/[\s,]+/).map(Number)
          let minX = Infinity, minY = Infinity, maxX = -Infinity, maxY = -Infinity
          for (let i = 0; i < coords.length; i += 2) {
            const px = coords[i]
            const py = coords[i + 1]
            if (px < minX) minX = px
            if (py < minY) minY = py
            if (px > maxX) maxX = px
            if (py > maxY) maxY = py
          }
          x = minX
          y = minY
          width = maxX - minX
          height = maxY - minY
        }
        shapeType = 'polygon'
        break
      }
      case 'path': {
        // 使用getBBox无法在DOMParser文档中使用，通过d属性简单估算
        const d = el.getAttribute('d') || ''
        const bbox = estimatePathBBox(d)
        x = bbox.x
        y = bbox.y
        width = bbox.width
        height = bbox.height
        shapeType = 'path'
        break
      }
    }

    // 过滤规则：太小的形状、纯线条、text元素等
    const area = width * height
    if (area < 100) return // 面积小于100px^2
    if (strokeWidth > 0 && (!fillColor || fillColor === 'none') && tagName !== 'path') return // 纯线条

    // 推断资产类型
    const inferredType = inferAssetType({ dataType, id, className, fillColor })

    // 确定识别来源
    let source = 'unknown'
    if (dataType) source = 'data-type'
    else if (id && inferredType) source = 'id'
    else if (className && inferredType) source = 'class'
    else if (fillColor && inferredType) source = 'color'

    // 标记为资产：从DOM中移除（背景SVG不包含资产色块，由canvas上的fabric.Group渲染）
    if (inferredType) {
      assetElementsToRemove.push(el)
    }

    shapes.push({
      index,
      shape: shapeType,
      x, y, width, height,
      fillColor,
      strokeColor,
      dataType,
      dataName,
      dataCode,
      actualArea,
      id,
      className,
      inferredType,
      source
    })
  })

  // 从DOM中移除资产元素，生成干净底图SVG
  let cleanSvgContent = null
  if (assetElementsToRemove.length > 0) {
    assetElementsToRemove.forEach(el => el.remove())
    cleanSvgContent = new XMLSerializer().serializeToString(doc)
  }

  return { shapes, cleanSvgContent }
}

/**
 * 简单估算path的边界框（从d属性中提取数值坐标）
 * @param {string} d SVG path的d属性值
 * @returns {{x: number, y: number, width: number, height: number}}
 */
function estimatePathBBox(d) {
  // 提取所有数值（包括负数和小数）
  const numbers = d.match(/-?[\d.]+/g)
  if (!numbers || numbers.length < 2) return { x: 0, y: 0, width: 0, height: 0 }

  let minX = Infinity, minY = Infinity, maxX = -Infinity, maxY = -Infinity
  // 简单取连续的x,y对
  for (let i = 0; i < numbers.length - 1; i += 2) {
    const px = parseFloat(numbers[i])
    const py = parseFloat(numbers[i + 1])
    if (!isNaN(px) && !isNaN(py)) {
      if (px < minX) minX = px
      if (py < minY) minY = py
      if (px > maxX) maxX = px
      if (py > maxY) maxY = py
    }
  }

  if (minX === Infinity) return { x: 0, y: 0, width: 0, height: 0 }
  return { x: minX, y: minY, width: maxX - minX, height: maxY - minY }
}

/**
 * 推断SVG元素对应的资产类型
 * 优先级：data-type > id前缀 > class > fill颜色
 * @param {{dataType: string|null, id: string|null, className: string|null, fillColor: string|null}} attrs
 * @returns {string|null} 匹配的ASSET_TYPES键，或null
 */
function inferAssetType(attrs) {
  const typeKeys = Object.keys(ASSET_TYPES)

  // 1. data-type 属性直接匹配
  if (attrs.dataType) {
    const upper = attrs.dataType.toUpperCase()
    if (ASSET_TYPES[upper]) return upper
  }

  // 2. id 属性前缀匹配（按下划线分割取首段）
  if (attrs.id) {
    const prefix = attrs.id.split('_')[0].toUpperCase()
    if (ASSET_TYPES[prefix]) return prefix
  }

  // 3. class 属性匹配
  if (attrs.className) {
    const classes = attrs.className.split(/\s+/)
    for (const cls of classes) {
      const upper = cls.toUpperCase()
      if (ASSET_TYPES[upper]) return upper
      // 也支持下划线连接形式，如 shared_space
      const normalized = upper.replace(/-/g, '_')
      if (ASSET_TYPES[normalized]) return normalized
    }
  }

  // 4. fill 颜色兜底匹配
  if (attrs.fillColor && attrs.fillColor !== 'none') {
    const fillRGB = parseColor(attrs.fillColor)
    if (fillRGB) {
      let bestMatch = null
      let bestDistance = Infinity
      for (const key of typeKeys) {
        const typeRGB = parseColor(ASSET_TYPES[key].color)
        if (typeRGB) {
          const dist = colorDistance(fillRGB, typeRGB)
          if (dist < bestDistance) {
            bestDistance = dist
            bestMatch = key
          }
        }
      }
      // 色差容差30（每个通道）
      if (bestMatch && bestDistance <= 30) return bestMatch
    }
  }

  return null
}

/**
 * 解析颜色字符串为RGB对象
 * 支持 #hex、rgb()、常见颜色名
 * @param {string} colorStr
 * @returns {{r: number, g: number, b: number}|null}
 */
function parseColor(colorStr) {
  if (!colorStr) return null
  colorStr = colorStr.trim()

  // #hex 格式
  if (colorStr.startsWith('#')) {
    let hex = colorStr.slice(1)
    if (hex.length === 3) {
      hex = hex[0] + hex[0] + hex[1] + hex[1] + hex[2] + hex[2]
    }
    if (hex.length === 6) {
      return {
        r: parseInt(hex.slice(0, 2), 16),
        g: parseInt(hex.slice(2, 4), 16),
        b: parseInt(hex.slice(4, 6), 16)
      }
    }
  }

  // rgb() 格式
  const rgbMatch = colorStr.match(/rgb\s*\(\s*(\d+)\s*,\s*(\d+)\s*,\s*(\d+)\s*\)/)
  if (rgbMatch) {
    return {
      r: parseInt(rgbMatch[1]),
      g: parseInt(rgbMatch[2]),
      b: parseInt(rgbMatch[3])
    }
  }

  return null
}

/**
 * 计算两个RGB颜色的最大通道差值
 * @param {{r: number, g: number, b: number}} c1
 * @param {{r: number, g: number, b: number}} c2
 * @returns {number}
 */
function colorDistance(c1, c2) {
  return Math.max(
    Math.abs(c1.r - c2.r),
    Math.abs(c1.g - c2.g),
    Math.abs(c1.b - c2.b)
  )
}

async function applyBackgroundImage(dataUrl) {
  if (!canvas || !dataUrl) return
  try {
    const img = await fabric.Image.fromURL(dataUrl)
    img.scaleToWidth(canvas.width)
    canvas.backgroundImage = img
    hasBackground.value = true
    // raster图片背景：背景图本身已经是canvas尺寸，比例因子=1（不缩放资产位置）
    bgSvgInfo.value = { width: canvas.width, height: canvas.height }
    bgCanvasSize.value = { width: canvas.width, height: canvas.height }
    canvas.renderAll()
  } catch (error) {
    console.error('应用背景图失败', error)
  }
}

/**
 * 将SVG文本内容作为背景图加载到画布
 * 使用 fabric.loadSVGFromString 直接解析SVG文本
 */
async function applyBackgroundSVG(svgContent) {
  console.log('applyBackgroundSVG被调用，svgContent长度=', svgContent?.length)
  if (!canvas || !svgContent) return

  // 如果canvas未初始化，等下一帧
  if (!canvas.width || !canvas.height) {
    await new Promise(resolve => requestAnimationFrame(resolve))
  }

  try {
    canvas.backgroundImage = null

    // 从SVG文本本身解析原始尺寸（不依赖fabric的img.width）
    const parser = new DOMParser()
    const svgDoc = parser.parseFromString(svgContent, 'image/svg+xml')
    const svgEl = svgDoc.querySelector('svg')
    let svgWidth = canvas.width
    let svgHeight = canvas.height
    if (svgEl) {
      const viewBox = svgEl.getAttribute('viewBox')
      if (viewBox) {
        const parts = viewBox.split(/[\s,]+/)
        if (parts.length >= 4) {
          svgWidth = parseFloat(parts[2])
          svgHeight = parseFloat(parts[3])
        }
      }
      if (!svgWidth || isNaN(svgWidth)) {
        svgWidth = parseFloat(svgEl.getAttribute('width')) || canvas.width
      }
      if (!svgHeight || isNaN(svgHeight)) {
        svgHeight = parseFloat(svgEl.getAttribute('height')) || canvas.height
      }
    }
    console.log('[applyBackgroundSVG] SVG原始尺寸:', svgWidth, 'x', svgHeight)

    // 将SVG文本编码为blob URL
    const svgBlob = new Blob([svgContent], { type: 'image/svg+xml' })
    const svgUrl = URL.createObjectURL(svgBlob)

    const img = await fabric.Image.fromURL(svgUrl)
    img.set({
      selectable: false,
      evented: false,
      excludeFromExport: false
    })

    // 记录SVG原始尺寸（用解析出来的值，不用fabric的img.width）
    bgSvgInfo.value = { width: svgWidth, height: svgHeight }
    bgCanvasSize.value = { width: canvas.width, height: canvas.height }

    // 缩放以适应canvas（保持宽高比）
    const scaleX = canvas.width / svgWidth
    const scaleY = canvas.height / svgHeight
    const scale = Math.min(scaleX, scaleY)
    img.scale(scale)
    img.set({
      left: 0,
      top: 0,
      originX: 'left',
      originY: 'top'
    })

    canvas.backgroundImage = img
    hasBackground.value = true
    canvas.renderAll()

    URL.revokeObjectURL(svgUrl)
  } catch (error) {
    console.error('应用SVG背景失败', error)
    ElMessage.error(t('asset.visual.applySvgFailed') || '应用SVG背景失败')
  }
}

function restoreBackgroundImage() {
  if (!props.floorId) return
  const stored = localStorage.getItem(`floor_bg_${props.floorId}`)
  if (!stored) {
    hasBackground.value = false
    bgSvgInfo.value = { width: 0, height: 0 }
    bgCanvasSize.value = { width: 0, height: 0 }
    return
  }
  // 区分SVG文本和raster图片dataUrl
  if (stored.trim().startsWith('<svg')) {
    // SVG内容：使用SVG加载方法
    applyBackgroundSVG(stored)
  } else {
    // raster图片dataUrl
    applyBackgroundImage(stored)
  }
}

function clearBackground() {
  if (!canvas) return
  canvas.backgroundImage = null
  hasBackground.value = false
  bgSvgInfo.value = { width: 0, height: 0 }
  bgCanvasSize.value = { width: 0, height: 0 }
  pendingClearBgFloorId.value = props.floorId
  canvas.renderAll()
}

async function handleClearFloor() {
  if (!props.floorId) return
  try {
    await ElMessageBox.confirm(
      t('asset.visual.clearFloorConfirmMsg'),
      t('asset.visual.clearFloorConfirmTitle'),
      { type: 'warning', confirmButtonText: t('asset.visual.clearFloorConfirmBtn'), cancelButtonText: t('common.cancel') }
    )
  } catch {
    return // 取消
  }

  isClearing.value = true
  try {
    const res = await clearFloorAssets(props.floorId)
    if (res.code === 200) {
      ElMessage.success(t('asset.visual.clearedCount', { count: res.data.deletedCount }))
    }
    // 清除底图
    if (canvas) {
      canvas.backgroundImage = null
      hasBackground.value = false
      bgSvgInfo.value = { width: 0, height: 0 }
      bgCanvasSize.value = { width: 0, height: 0 }
      canvas.renderAll()
    }
    if (props.floorId) {
      localStorage.removeItem(`floor_bg_${props.floorId}`)
    }
    pendingClearBgFloorId.value = null
    // 通知父组件刷新
    emit('refresh')
  } catch (error) {
    console.error('清除楼层失败', error)
    ElMessage.error(t('asset.visual.clearFailed', { msg: error.message || t('common.unknown') }))
  } finally {
    isClearing.value = false
  }
}

function handleResize() {
  if (!canvasWrapper.value || !canvas) return

  const wrapper = canvasWrapper.value
  const width = wrapper.clientWidth
  const height = wrapper.clientHeight

  // 确保尺寸有效
  if (width > 0 && height > 0) {
    canvas.setDimensions({ width, height })
    canvas.renderAll()
  }
}

function handleKeyDown(e) {
  // ESC 退出画线拆分模式
  if (e.key === 'Escape' && splitMode.value) {
    exitSplitMode()
    return
  }
  // ESC 退出合并预览
  if (e.key === 'Escape' && mergePreviewActive.value) {
    clearMergePreview()
    return
  }
  if (e.key === 'Escape' && drawMode.value) {
    if (drawingRect.value) {
      canvas.remove(drawingRect.value)
      drawingRect.value = null
    }
    isDrawing.value = false
    exitDrawMode()
  }
  // Ctrl+D 复制选中资源
  if ((e.ctrlKey || e.metaKey) && e.key === 'd' && editMode.value && selectedAsset.value) {
    e.preventDefault()
    handleCopyAsset()
  }
}

function getAssetTypeLabel(type) {
  const config = ASSET_TYPES[type]
  return config ? t(config.label) : type
}

watch(() => props.assets, () => {
  renderAssets()
}, { deep: true })

// 切换楼层时恢复该楼层的底图（编辑模式下楼层切换已被锁定，此处仅处理非编辑态切换）
watch(() => props.floorId, async (newId) => {
  if (!newId) return
  await nextTick()
  if (canvas) {
    canvas.backgroundImage = null
    restoreBackgroundImage()
  }
})

// 外部选中联动画布高亮
watch(() => props.selectedAssetId, (newId) => {
  if (!canvas || !newId) {
    clearSelectionHighlight()
    return
  }
  // 查找对应 fabric 对象并高亮
  for (const [key, obj] of canvasObjects.value) {
    if (String(obj.assetData?.id) === String(newId)) {
      canvas.setActiveObject(obj)
      selectAssetObject(obj)
      return
    }
  }
})

// 编辑模式变化时只更新对象属性，不重新渲染（避免使用旧位置数据覆盖当前拖拽状态）
// 对象属性更新已在 toggleEditMode() 中处理

// 网格相关
const gridLines = ref([])
// 对齐辅助线
const alignmentLines = ref([])
let alignmentLineTimer = null

watch(showGrid, (newVal) => {
  if (newVal) {
    nextTick(() => {
      // 确保画布尺寸正确后再绘制网格
      if (canvasWrapper.value && canvas) {
        const wrapper = canvasWrapper.value
        const width = wrapper.clientWidth
        const height = wrapper.clientHeight
        if (width > 0 && height > 0) {
          canvas.setDimensions({ width, height })
        }
      }
      drawGrid()
    })
  } else {
    clearGrid()
  }
})

function drawGrid() {
  if (!canvas) return

  // 先清除旧的网格线
  clearGrid()

  const gridSizeValue = 50
  // 绘制一个超大范围的固定网格，避免缩放时重绘
  // 网格范围：-10000 到 +10000，足够覆盖各种缩放和平移
  const gridRange = 10000
  const startX = -gridRange
  const endX = gridRange
  const startY = -gridRange
  const endY = gridRange

  console.log('绘制固定大范围网格 - 范围:', { startX, endX, startY, endY })

  // 绘制垂直线
  for (let i = startX; i <= endX; i += gridSizeValue) {
    const line = new fabric.Line([i, startY, i, endY], {
      stroke: '#ddd',
      strokeWidth: 1,
      selectable: false,
      evented: false,
      excludeFromExport: true,
      hasControls: false,
      hasBorders: false,
      lockMovementX: true,
      lockMovementY: true
    })
    gridLines.value.push(line)
    canvas.add(line)
    canvas.sendObjectToBack(line)
  }

  // 绘制水平线
  for (let i = startY; i <= endY; i += gridSizeValue) {
    const line = new fabric.Line([startX, i, endX, i], {
      stroke: '#ddd',
      strokeWidth: 1,
      selectable: false,
      evented: false,
      excludeFromExport: true,
      hasControls: false,
      hasBorders: false,
      lockMovementX: true,
      lockMovementY: true
    })
    gridLines.value.push(line)
    canvas.add(line)
    canvas.sendObjectToBack(line)
  }

  console.log('网格绘制完成 - 线条数量:', gridLines.value.length, '(固定大范围，不再动态重绘)')
  canvas.renderAll()
}

function clearGrid() {
  if (!canvas) return

  gridLines.value.forEach(line => {
    canvas.remove(line)
  })
  gridLines.value = []
  canvas.renderAll()
}

// 显示对齐辅助线
function showAlignmentLines(x, y, wasSnapped) {
  if (!canvas || !wasSnapped) return

  // 清除之前的辅助线
  clearAlignmentLines()

  const width = canvas.getWidth()
  const height = canvas.getHeight()

  // 垂直辅助线
  if (wasSnapped.x) {
    const vLine = new fabric.Line([x, 0, x, height], {
      stroke: '#f56c6c',
      strokeWidth: 1,
      strokeDashArray: [5, 5],
      selectable: false,
      evented: false,
      excludeFromExport: true
    })
    alignmentLines.value.push(vLine)
    canvas.add(vLine)
  }

  // 水平辅助线
  if (wasSnapped.y) {
    const hLine = new fabric.Line([0, y, width, y], {
      stroke: '#f56c6c',
      strokeWidth: 1,
      strokeDashArray: [5, 5],
      selectable: false,
      evented: false,
      excludeFromExport: true
    })
    alignmentLines.value.push(hLine)
    canvas.add(hLine)
  }

  canvas.renderAll()

  // 1秒后自动清除辅助线
  if (alignmentLineTimer) {
    clearTimeout(alignmentLineTimer)
  }
  alignmentLineTimer = setTimeout(() => {
    clearAlignmentLines()
  }, 1000)
}

// 清除对齐辅助线
function clearAlignmentLines() {
  if (!canvas) return

  // 清除定时器
  if (alignmentLineTimer) {
    clearTimeout(alignmentLineTimer)
    alignmentLineTimer = null
  }

  // 清除记录的辅助线
  alignmentLines.value.forEach(line => {
    canvas.remove(line)
  })
  alignmentLines.value = []

  // 额外保险：遍历画布上所有对象，清除所有红色虚线（对齐辅助线）
  const allObjects = canvas.getObjects()
  for (let i = allObjects.length - 1; i >= 0; i--) {
    const obj = allObjects[i]
    // 识别对齐辅助线：红色、虚线、Line类型
    if (obj.type === 'line' &&
        obj.stroke === '#f56c6c' &&
        obj.strokeDashArray &&
        obj.strokeDashArray[0] === 5) {
      canvas.remove(obj)
    }
  }

  canvas.renderAll()
}

onMounted(() => {
  nextTick(() => {
    initCanvas()
    restoreBackgroundImage()
    renderAssets()
  })

  // 监听全屏状态变化
  document.addEventListener('fullscreenchange', handleFullscreenChange)
  document.addEventListener('webkitfullscreenchange', handleFullscreenChange)
  document.addEventListener('mozfullscreenchange', handleFullscreenChange)
  document.addEventListener('MSFullscreenChange', handleFullscreenChange)
})

onBeforeUnmount(() => {
  window.removeEventListener('resize', handleResize)
  document.removeEventListener('keydown', handleKeyDown)
  document.removeEventListener('fullscreenchange', handleFullscreenChange)
  document.removeEventListener('webkitfullscreenchange', handleFullscreenChange)
  document.removeEventListener('mozfullscreenchange', handleFullscreenChange)
  document.removeEventListener('MSFullscreenChange', handleFullscreenChange)
  canvas?.dispose()
})

defineExpose({
  refresh: renderAssets,
  applyBackgroundImage,
  applyBackgroundSVG,
  editMode,
  hasBackground
})
</script>

<style scoped lang="scss">
.asset-visual-container {
  display: flex;
  flex-direction: column;
  height: 100%;
  position: relative;
  background: var(--bg-section);

  // 全屏样式
  &:fullscreen,
  &:-webkit-full-screen,
  &:-moz-full-screen,
  &:-ms-fullscreen {
    width: 100vw;
    height: 100vh;
    z-index: 0; // 创建堆叠上下文但使用较低的z-index
  }
}
</style>

<!-- 全局样式：确保MessageBox在全屏模式下能正常显示 -->
<style lang="scss">
// Element Plus MessageBox在全屏模式下的z-index
// 使用极高的z-index确保在全屏模式下也能显示在最上层
.el-message-box__wrapper {
  z-index: 999999 !important;
}
.el-overlay {
  z-index: 999998 !important;
}
</style>

<style scoped lang="scss">
.asset-visual-container {
  .visual-toolbar {
    display: flex;
    justify-content: space-between;
    align-items: center;
    padding: 12px 16px;
    background: var(--bg-card);
    border-bottom: 1px solid var(--border-base);
    gap: 16px;

    .toolbar-left,
    .toolbar-center,
    .toolbar-right {
      display: flex;
      align-items: center;
      gap: 8px;
    }

    .type-dot {
      display: inline-block;
      width: 10px;
      height: 10px;
      border-radius: 2px;
      margin-right: 6px;
    }
  }

  .canvas-wrapper {
    flex: 1;
    position: relative;
    background: var(--bg-section);
    overflow: hidden;

    canvas {
      display: block;
    }

    .draw-hint {
      position: absolute;
      top: 12px;
      left: 50%;
      transform: translateX(-50%);
      padding: 8px 16px;
      background: rgba(0, 0, 0, 0.7);
      color: #fff;
      border-radius: 4px;
      font-size: 14px;
      pointer-events: none;
    }

    .split-mode-toolbar {
      position: absolute;
      top: 12px;
      left: 50%;
      transform: translateX(-50%);
      display: flex;
      align-items: center;
      gap: 12px;
      padding: 10px 20px;
      background: rgba(0, 0, 0, 0.85);
      color: #fff;
      border-radius: 8px;
      font-size: 13px;
      z-index: 100;
      box-shadow: 0 4px 16px rgba(0, 0, 0, 0.3);
      white-space: nowrap;
    }
    .split-mode-label { font-weight: 700; color: #67c23a; font-size: 14px; }
    .split-mode-hint { color: #ccc; font-size: 12px; }
    .split-mode-actions { display: flex; gap: 6px; margin-left: 4px; }

    .operation-hint {
      position: absolute;
      bottom: 12px;
      left: 50%;
      transform: translateX(-50%);
      padding: 6px 12px;
      background: rgba(0, 0, 0, 0.5);
      color: #fff;
      border-radius: 4px;
      font-size: 12px;
      pointer-events: none;
      opacity: 0.7;
    }

    .asset-tooltip {
      position: absolute;
      padding: 8px 12px;
      background: rgba(48, 49, 51, 0.95);
      color: #fff;
      border-radius: 4px;
      font-size: 13px;
      white-space: nowrap;
      pointer-events: none;
      z-index: 100;
      box-shadow: 0 2px 8px rgba(0, 0, 0, 0.15);
      max-width: 300px;
      word-wrap: break-word;
    }
  }

  .type-filter-panel {
    position: absolute;
    top: 70px;
    right: 16px;
    padding: 12px;
    background: var(--bg-overlay);
    border-radius: 4px;
    box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
    min-width: 140px;

    .filter-title {
      font-size: 14px;
      font-weight: 600;
      color: var(--text-primary);
      margin-bottom: 8px;
    }

    .filter-items {
      :deep(.el-checkbox-group) {
        display: flex;
        flex-direction: column;
        gap: 6px;
      }

      :deep(.el-checkbox__label) {
        display: flex;
        align-items: center;
      }

      .type-dot {
        display: inline-block;
        width: 10px;
        height: 10px;
        border-radius: 2px;
        margin-right: 6px;
      }
    }
  }

  .legend-panel {
    position: absolute;
    top: 70px;
    left: 16px;
    padding: 12px;
    background: var(--bg-overlay);
    border-radius: 4px;
    box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);

    .legend-title {
      font-size: 14px;
      font-weight: 600;
      color: var(--text-primary);
      margin-bottom: 8px;
    }

    .legend-items {
      .legend-item {
        display: flex;
        align-items: center;
        gap: 8px;
        margin-bottom: 6px;

        &:last-child {
          margin-bottom: 0;
        }

        .legend-color {
          width: 16px;
          height: 16px;
          border-radius: 2px;
          border: 1px solid var(--border-base);
        }

        .legend-label {
          font-size: 12px;
          color: var(--text-regular);
        }

        .legend-count {
          font-size: 12px;
          color: var(--text-secondary);
        }
      }
    }
  }

  .properties-panel {
    position: absolute;
    bottom: 16px;
    right: 16px;
    width: 280px;
    background: var(--bg-overlay);
    border-radius: 4px;
    box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);

    .panel-header {
      display: flex;
      justify-content: space-between;
      align-items: center;
      padding: 12px;
      border-bottom: 1px solid var(--border-base);

      h4 {
        margin: 0;
        font-size: 14px;
        font-weight: 600;
        color: var(--text-primary);
      }
    }

    :deep(.el-form) {
      padding: 12px;
    }

    :deep(.el-form-item) {
      margin-bottom: 12px;

      &:last-child {
        margin-bottom: 0;
      }
    }
  }
}
</style>
