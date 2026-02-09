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
            {{ editMode ? '退出编辑' : '编辑模式' }}
          </el-button>
          <el-dropdown v-if="editMode" @command="handleDrawCommand">
            <el-button icon="Plus">
              绘制资产 <el-icon class="el-icon--right"><ArrowDown /></el-icon>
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
            placeholder="选择形状"
            style="width: 140px"
          >
            <template #prefix>
              <span style="margin-left: 4px">形状:</span>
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
            删除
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
            active-text="网格"
          />
          <el-switch
            v-model="snapToGridEnabled"
            active-text="网格吸附"
            :disabled="!editMode"
          />
          <el-button
            icon="Upload"
            @click="importBackground"
            v-if="editMode"
          >
            导入底图
          </el-button>
        </template>
        <el-button
          :icon="isFullscreen ? 'Close' : 'FullScreen'"
          @click="toggleFullscreen"
        >
          {{ isFullscreen ? '退出全屏' : '全屏' }}
        </el-button>
      </div>
    </div>

    <!-- Canvas 容器 -->
    <div class="canvas-wrapper" ref="canvasWrapper">
      <canvas ref="fabricCanvas"></canvas>
      <!-- 绘制提示 -->
      <div v-if="drawMode" class="draw-hint">
        正在绘制 {{ currentDrawType ? getAssetTypeLabel(currentDrawType) : '' }}，拖拽鼠标绘制，按 ESC 取消
      </div>
      <!-- 操作提示 -->
      <div v-if="!drawMode" class="operation-hint">
        滚轮缩放 | Alt+拖拽平移 | 中键拖拽平移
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

    <!-- 资产类型筛选器（可通过props控制显示） -->
    <div class="type-filter-panel" v-if="showTypeFilter">
      <div class="filter-title">资产类型筛选</div>
      <div class="filter-items">
        <el-checkbox-group v-model="selectedTypes" @change="handleTypeFilterChange">
          <el-checkbox
            v-for="type in assetTypeOptions"
            :key="type.value"
            :label="type.value"
          >
            <span class="type-dot" :style="{ background: type.color }"></span>
            {{ type.label }}
          </el-checkbox>
        </el-checkbox-group>
      </div>
    </div>

    <!-- 图例面板（可通过props控制显示） -->
    <div class="legend-panel" v-if="showLegend">
      <div class="legend-title">状态图例</div>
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
        <h4>{{ getAssetTypeLabel(selectedAsset.assetType) }}{{ editMode ? '属性' : '信息' }}</h4>
        <el-button link icon="Close" @click="clearSelection" />
      </div>
      <el-form :model="selectedAsset" label-width="80px" size="small" @submit.prevent>
        <el-form-item label="编码">
          <el-input v-model="selectedAsset.code" disabled />
        </el-form-item>
        <el-form-item label="名称">
          <el-input
            v-model="selectedAsset.name"
            :disabled="!editMode"
            @change="updateSelectedAsset"
          />
        </el-form-item>
        <el-form-item label="状态">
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
        <el-form-item label="面积">
          <el-input-number v-model="selectedAsset.area" :min="0" :precision="2" disabled />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" size="small" @click="handleEditAsset">
            {{ editMode ? '编辑详情' : '查看详情' }}
          </el-button>
        </el-form-item>
      </el-form>
    </div>

    <!-- 隐藏的文件上传 -->
    <input
      ref="fileInput"
      type="file"
      accept="image/*"
      style="display: none"
      @change="handleFileChange"
    />
  </div>
</template>

<script setup name="AssetVisual">
import { ref, computed, onMounted, onBeforeUnmount, watch, nextTick } from 'vue'
import { ArrowDown } from '@element-plus/icons-vue'
import * as fabric from 'fabric'
import { ASSET_TYPES, ASSET_STATUS, getStatusColor, getAssetTypeColor } from '@/config/assetTypes'
import { batchUpdatePositions } from '@/api/asset/visualization'

const props = defineProps({
  floorId: {
    type: Number,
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

const emit = defineEmits(['asset-select', 'asset-edit', 'asset-delete', 'asset-create', 'refresh'])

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
const zoomLevel = ref(1)
const canvasObjects = ref(new Map()) // key: `${assetType}_${id}` -> fabric object
const selectedTypes = ref(['SHOP', 'ADVERTISING', 'SHARED_SPACE', 'WAREHOUSE'])
const isFullscreen = ref(false)
let canvas = null
let previousSelectedObject = null
let highlightRect = null  // 独立的高亮边框对象

// 形状选项
const shapeOptions = [
  { value: 'rect', label: '矩形', icon: '▭' },
  { value: 'circle', label: '圆形', icon: '●' },
  { value: 'ellipse', label: '椭圆', icon: '⬭' },
  { value: 'triangle', label: '三角形', icon: '▲' },
  { value: 'diamond', label: '菱形', icon: '◆' }
]

// 资产类型选项
const assetTypeOptions = computed(() => {
  return Object.values(ASSET_TYPES).map(item => ({
    value: item.type,
    label: item.label,
    color: item.color,
    shape: item.shape
  }))
})

// 状态选项
const statusOptions = computed(() => {
  return Object.values(ASSET_STATUS).map(item => ({
    value: item.value,
    label: item.label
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
    label: config.label,
    color: config.color,
    count: counts[key] || 0
  }))
})

// 初始化 Fabric.js 画布
function initCanvas() {
  if (!canvasWrapper.value) return

  const wrapper = canvasWrapper.value
  const width = wrapper.clientWidth
  const height = wrapper.clientHeight

  canvas = new fabric.Canvas(fabricCanvas.value, {
    width,
    height,
    backgroundColor: '#f5f5f5',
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

    // 点击对象 - 选中显示信息
    if (options.target && options.target.assetData) {
      selectAssetObject(options.target)
    }
  })

  canvas.on('mouse:move', (options) => {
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
    // 结束平移
    if (isPanning.value) {
      isPanning.value = false
      canvas.selection = editMode.value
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
      RENTED: '已出租',
      AVAILABLE: '空置',
      RESERVED: '预留',
      MAINTENANCE: '维修'
    }
    parts.push(statusMap[asset.status] || asset.status)
  }
  if (asset.businessTypeName) {
    parts.push(asset.businessTypeName)
  }
  return parts.join(' | ') || '资产信息'
}

// 绘制相关状态
const isDrawing = ref(false)
const startPoint = ref(null)
const drawingRect = ref(null)
const positionChanges = ref(new Map())

// 平移相关状态
const isPanning = ref(false)
const lastPanPosition = ref({ x: 0, y: 0 })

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
    canvas.selection = editMode.value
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
  const w = fabricObject.width * (fabricObject.scaleX || 1)
  const h = fabricObject.height * (fabricObject.scaleY || 1)
  const pad = 5

  highlightRect = new fabric.Rect({
    left: fabricObject.left,
    top: fabricObject.top,
    width: w + pad * 2,
    height: h + pad * 2,
    originX: 'center',
    originY: 'center',
    fill: 'transparent',
    stroke: '#409EFF',
    strokeWidth: 3,
    rx: 6,
    ry: 6,
    selectable: false,
    evented: false,
    excludeFromExport: true,
    objectCaching: false,
    shadow: new fabric.Shadow({ color: 'rgba(64,158,255,0.6)', blur: 15 })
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

  // 清除对齐辅助线
  clearAlignmentLines()

  // 重置高亮状态（对象即将被销毁）
  clearSelectionHighlight()
  previousSelectedObject = null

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
    const position = asset.position || { x: 100, y: 100, width: 80, height: 60 }
    const typeConfig = ASSET_TYPES[asset.assetType]
    // 优先使用传入的fill颜色（图层颜色），如果没有则使用状态颜色
    const fillColor = asset.fill || getStatusColor(asset.status)
    const rectWidth = position.width || 80
    const rectHeight = position.height || 60
    const displayText = asset.code || asset.name || '-'

    // 获取形状类型（向后兼容，默认为矩形）
    const shapeType = position.shape || 'rect'

    // 创建形状对象（相对于Group中心的坐标，所以是0,0）
    const shape = createAssetShape(shapeType, {
      width: rectWidth,
      height: rectHeight,
      fill: fillColor,
      stroke: typeConfig ? typeConfig.color : '#333',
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
      originX: 'center',
      originY: 'center',
      selectable: false,
      evented: false,
      objectCaching: false
    })

    // 使用 Group 将形状和文字组合
    const group = new fabric.Group([shape, text], {
      left: (position.x || 100) + rectWidth / 2,
      top: (position.y || 100) + rectHeight / 2,
      originX: 'center',
      originY: 'center',
      selectable: true,
      evented: true,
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
    canvas.add(group)

    const key = `${asset.assetType}_${asset.id}`
    canvasObjects.value.set(key, group)
  })

  canvas.renderAll()
}


async function toggleEditMode() {
  const wasEditMode = editMode.value
  editMode.value = !editMode.value

  // 退出编辑模式时保存未保存的位置更改
  if (wasEditMode && !editMode.value) {
    await savePositionChanges()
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
  fileInput.value?.click()
}

function handleFileChange(e) {
  const file = e.target.files?.[0]
  if (!file) return

  const reader = new FileReader()
  reader.onload = async (event) => {
    try {
      const img = await fabric.Image.fromURL(event.target.result)
      if (!canvas) return
      img.scaleToWidth(canvas.width)
      // Fabric.js v6+ 直接赋值 backgroundImage
      canvas.backgroundImage = img
      canvas.renderAll()
    } catch (error) {
      console.error('加载背景图失败', error)
    }
  }
  reader.readAsDataURL(file)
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
  if (e.key === 'Escape' && drawMode.value) {
    if (drawingRect.value) {
      canvas.remove(drawingRect.value)
      drawingRect.value = null
    }
    isDrawing.value = false
    exitDrawMode()
  }
}

function getAssetTypeLabel(type) {
  const config = ASSET_TYPES[type]
  return config ? config.label : type
}

watch(() => props.assets, () => {
  renderAssets()
}, { deep: true })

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
  refresh: renderAssets
})
</script>

<style scoped lang="scss">
.asset-visual-container {
  display: flex;
  flex-direction: column;
  height: 100%;
  position: relative;
  background: #f5f5f5;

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
    background: #fff;
    border-bottom: 1px solid #e4e7ed;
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
    background: #f5f5f5;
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
    background: rgba(255, 255, 255, 0.95);
    border-radius: 4px;
    box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
    min-width: 140px;

    .filter-title {
      font-size: 14px;
      font-weight: 600;
      color: #303133;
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
    background: rgba(255, 255, 255, 0.95);
    border-radius: 4px;
    box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);

    .legend-title {
      font-size: 14px;
      font-weight: 600;
      color: #303133;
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
          border: 1px solid #dcdfe6;
        }

        .legend-label {
          font-size: 12px;
          color: #606266;
        }

        .legend-count {
          font-size: 12px;
          color: #909399;
        }
      }
    }
  }

  .properties-panel {
    position: absolute;
    bottom: 16px;
    right: 16px;
    width: 280px;
    background: rgba(255, 255, 255, 0.95);
    border-radius: 4px;
    box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);

    .panel-header {
      display: flex;
      justify-content: space-between;
      align-items: center;
      padding: 12px;
      border-bottom: 1px solid #e4e7ed;

      h4 {
        margin: 0;
        font-size: 14px;
        font-weight: 600;
        color: #303133;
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
