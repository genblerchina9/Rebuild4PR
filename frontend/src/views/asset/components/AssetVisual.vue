<template>
  <div class="asset-visual-container">
    <!-- 工具栏 -->
    <div class="visual-toolbar">
      <div class="toolbar-left">
        <el-button-group>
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
          <el-button
            icon="Delete"
            :disabled="!selectedAsset || !editMode"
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
        <el-switch
          v-model="showGrid"
          active-text="网格"
          :disabled="!editMode"
        />
        <el-button
          icon="Upload"
          @click="importBackground"
          v-if="editMode"
        >
          导入底图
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
    </div>

    <!-- 资产类型筛选器 -->
    <div class="type-filter-panel">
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

    <!-- 图例面板 -->
    <div class="legend-panel">
      <div class="legend-title">状态图例</div>
      <div class="legend-items">
        <div class="legend-item" v-for="item in statusLegend" :key="item.status">
          <span class="legend-color" :style="{ background: item.color }"></span>
          <span class="legend-label">{{ item.label }}</span>
          <span class="legend-count">({{ item.count }})</span>
        </div>
      </div>
    </div>

    <!-- 属性编辑面板 -->
    <div class="properties-panel" v-if="selectedAsset && editMode">
      <div class="panel-header">
        <h4>{{ getAssetTypeLabel(selectedAsset.assetType) }}属性</h4>
        <el-button link icon="Close" @click="clearSelection" />
      </div>
      <el-form :model="selectedAsset" label-width="80px" size="small" @submit.prevent>
        <el-form-item label="编码">
          <el-input v-model="selectedAsset.code" disabled />
        </el-form-item>
        <el-form-item label="名称">
          <el-input v-model="selectedAsset.name" @change="updateSelectedAsset" />
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="selectedAsset.status" @change="updateSelectedAsset">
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
            编辑详情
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
const showGrid = ref(false)
const selectedAsset = ref(null)
const zoomLevel = ref(1)
const canvasObjects = ref(new Map()) // key: `${assetType}_${id}` -> fabric object
const selectedTypes = ref(['SHOP', 'ADVERTISING', 'SHARED_SPACE', 'WAREHOUSE'])
let canvas = null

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
    preserveObjectStacking: true
  })

  setupCanvasEvents()
  window.addEventListener('resize', handleResize)
}

// 设置画布事件
function setupCanvasEvents() {
  if (!canvas) return

  canvas.on('mouse:down', (options) => {
    if (drawMode.value && editMode.value) {
      startDrawing(options)
    } else if (options.target && options.target.assetData) {
      selectAssetObject(options.target)
    }
  })

  canvas.on('mouse:move', (options) => {
    if (drawMode.value && isDrawing.value) {
      drawRectangle(options)
    }
  })

  canvas.on('mouse:up', () => {
    if (drawMode.value && isDrawing.value) {
      finishDrawing()
    }
  })

  canvas.on('object:moving', (options) => {
    if (options.target && options.target.assetData) {
      markPositionChanged(options.target)
    }
  })

  canvas.on('object:scaling', (options) => {
    if (options.target && options.target.assetData) {
      markPositionChanged(options.target)
    }
  })

  canvas.on('object:modified', () => {
    savePositionChanges()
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
    if (!editMode.value) {
      selectedAsset.value = null
    }
  })

  document.addEventListener('keydown', handleKeyDown)
}

// 绘制相关状态
const isDrawing = ref(false)
const startPoint = ref(null)
const drawingRect = ref(null)
const positionChanges = ref(new Map())

function startDrawing(options) {
  if (!canvas || !currentDrawType.value) return

  isDrawing.value = true
  startPoint.value = canvas.getPointer(options.e)

  const typeConfig = ASSET_TYPES[currentDrawType.value]
  const color = typeConfig ? typeConfig.color : '#409EFF'

  drawingRect.value = new fabric.Rect({
    left: startPoint.value.x,
    top: startPoint.value.y,
    width: 0,
    height: 0,
    fill: `${color}40`,
    stroke: color,
    strokeWidth: 2,
    selectable: false
  })

  canvas.add(drawingRect.value)
}

function drawRectangle(options) {
  if (!canvas || !drawingRect.value) return

  const point = canvas.getPointer(options.e)
  const width = Math.abs(point.x - startPoint.value.x)
  const height = Math.abs(point.y - startPoint.value.y)
  const left = Math.min(point.x, startPoint.value.x)
  const top = Math.min(point.y, startPoint.value.y)

  drawingRect.value.set({ width, height, left, top })
  canvas.renderAll()
}

function finishDrawing() {
  isDrawing.value = false

  if (!drawingRect.value || drawingRect.value.width < 20 || drawingRect.value.height < 20) {
    if (drawingRect.value) {
      canvas.remove(drawingRect.value)
    }
    drawingRect.value = null
    drawMode.value = false
    currentDrawType.value = null
    return
  }

  const newAsset = {
    assetType: currentDrawType.value,
    position: {
      x: drawingRect.value.left,
      y: drawingRect.value.top,
      width: drawingRect.value.width,
      height: drawingRect.value.height
    }
  }

  canvas.remove(drawingRect.value)
  drawingRect.value = null
  drawMode.value = false

  emit('asset-create', newAsset)
  currentDrawType.value = null
}

function selectAssetObject(fabricObject) {
  if (!fabricObject || !fabricObject.assetData) return
  selectedAsset.value = { ...fabricObject.assetData }
  emit('asset-select', selectedAsset.value)
}

function markPositionChanged(fabricObject) {
  if (!fabricObject || !fabricObject.assetData) return

  const key = `${fabricObject.assetData.assetType}_${fabricObject.assetData.id}`
  positionChanges.value.set(key, {
    id: fabricObject.assetData.id,
    assetType: fabricObject.assetData.assetType,
    position: {
      x: Math.round(fabricObject.left),
      y: Math.round(fabricObject.top),
      width: Math.round(fabricObject.getScaledWidth()),
      height: Math.round(fabricObject.getScaledHeight())
    }
  })
}

async function savePositionChanges() {
  if (positionChanges.value.size === 0) return

  try {
    const positions = Array.from(positionChanges.value.values())
    await batchUpdatePositions(positions)
    positionChanges.value.clear()
  } catch (error) {
    console.error('保存位置失败', error)
  }
}

function updateSelectedAsset() {
  if (!selectedAsset.value || !selectedAsset.value.id) return

  const key = `${selectedAsset.value.assetType}_${selectedAsset.value.id}`
  const fabricObject = canvasObjects.value.get(key)

  if (fabricObject) {
    const textObj = fabricObject.getObjects().find(obj => obj.type === 'text')
    if (textObj) {
      textObj.set('text', selectedAsset.value.name || selectedAsset.value.code)
    }

    const rectObj = fabricObject.getObjects().find(obj => obj.type === 'rect')
    if (rectObj) {
      rectObj.set('fill', getStatusColor(selectedAsset.value.status))
    }

    fabricObject.assetData = { ...selectedAsset.value }
    canvas?.renderAll()
  }

  emit('asset-edit', selectedAsset.value)
}

function renderAssets() {
  if (!canvas) return

  canvasObjects.value.forEach((obj) => {
    canvas.remove(obj)
  })
  canvasObjects.value.clear()

  filteredAssets.value.forEach(asset => {
    const position = asset.position || { x: 100, y: 100, width: 80, height: 60 }
    const typeConfig = ASSET_TYPES[asset.assetType]
    const statusColor = getStatusColor(asset.status)

    const rect = new fabric.Rect({
      left: 0,
      top: 0,
      width: position.width || 80,
      height: position.height || 60,
      fill: statusColor,
      stroke: typeConfig ? typeConfig.color : '#333',
      strokeWidth: 2,
      rx: 4,
      ry: 4
    })

    const text = new fabric.Text(asset.name || asset.code, {
      left: (position.width || 80) / 2,
      top: (position.height || 60) / 2,
      fontSize: 11,
      fill: '#fff',
      originX: 'center',
      originY: 'center',
      fontWeight: 'bold'
    })

    const group = new fabric.Group([rect, text], {
      left: position.x || 100,
      top: position.y || 100,
      selectable: editMode.value,
      hasControls: editMode.value,
      hoverCursor: editMode.value ? 'move' : 'pointer'
    })

    group.assetData = asset
    canvas.add(group)

    const key = `${asset.assetType}_${asset.id}`
    canvasObjects.value.set(key, group)
  })

  canvas.renderAll()
}

function toggleEditMode() {
  editMode.value = !editMode.value

  canvasObjects.value.forEach(obj => {
    obj.set({
      selectable: editMode.value,
      hasControls: editMode.value,
      hoverCursor: editMode.value ? 'move' : 'pointer'
    })
  })

  canvas?.renderAll()
}

function handleDrawCommand(assetType) {
  if (!editMode.value) {
    editMode.value = true
    toggleEditMode()
  }
  currentDrawType.value = assetType
  drawMode.value = true
}

function deleteSelected() {
  if (!selectedAsset.value || !selectedAsset.value.id) return

  const key = `${selectedAsset.value.assetType}_${selectedAsset.value.id}`
  const fabricObject = canvasObjects.value.get(key)

  if (fabricObject) {
    canvas.remove(fabricObject)
    canvasObjects.value.delete(key)
    canvas.renderAll()
  }

  emit('asset-delete', selectedAsset.value)
  selectedAsset.value = null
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
  zoomLevel.value = Math.min(zoomLevel.value + 0.1, 2)
  canvas?.setZoom(zoomLevel.value)
}

function zoomOut() {
  zoomLevel.value = Math.max(zoomLevel.value - 0.1, 0.5)
  canvas?.setZoom(zoomLevel.value)
}

function resetView() {
  zoomLevel.value = 1
  canvas?.setZoom(1)
  canvas?.absolutePan({ x: 0, y: 0 })
}

function importBackground() {
  fileInput.value?.click()
}

function handleFileChange(e) {
  const file = e.target.files?.[0]
  if (!file) return

  const reader = new FileReader()
  reader.onload = (event) => {
    fabric.Image.fromURL(event.target.result).then((img) => {
      if (!canvas) return
      img.scaleToWidth(canvas.width)
      canvas.setBackgroundImage(img, () => {
        canvas.renderAll()
      })
    })
  }
  reader.readAsDataURL(file)
}

function handleResize() {
  if (!canvasWrapper.value || !canvas) return

  const wrapper = canvasWrapper.value
  canvas.setDimensions({
    width: wrapper.clientWidth,
    height: wrapper.clientHeight
  })
}

function handleKeyDown(e) {
  if (e.key === 'Escape' && drawMode.value) {
    drawMode.value = false
    currentDrawType.value = null
    if (drawingRect.value) {
      canvas.remove(drawingRect.value)
      drawingRect.value = null
    }
  }
}

function getAssetTypeLabel(type) {
  const config = ASSET_TYPES[type]
  return config ? config.label : type
}

watch(() => props.assets, () => {
  renderAssets()
}, { deep: true })

watch(editMode, () => {
  renderAssets()
})

onMounted(() => {
  nextTick(() => {
    initCanvas()
    renderAssets()
  })
})

onBeforeUnmount(() => {
  window.removeEventListener('resize', handleResize)
  document.removeEventListener('keydown', handleKeyDown)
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
