<template>
  <div class="shop-visual-container">
    <!-- 工具栏 -->
    <div class="visual-toolbar">
      <div class="toolbar-left">
        <el-button-group>
          <el-button
            :type="editMode ? 'primary' : ''"
            icon="Edit"
            @click="toggleEditMode"
          >
            {{ editMode ? t('asset.visual.exitEdit') : t('asset.visual.editMode') }}
          </el-button>
          <el-button
            icon="Plus"
            :disabled="!editMode"
            @click="enableDrawMode"
          >
            {{ t('asset.visual.drawShop') }}
          </el-button>
          <el-button
            icon="Delete"
            :disabled="!selectedShop || !editMode"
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
        <el-switch
          v-model="showGrid"
          :active-text="t('asset.visual.grid')"
          :disabled="!editMode"
        />
        <el-button
          icon="Upload"
          @click="importBackground"
          v-if="editMode"
        >
          {{ t('asset.visual.importBg') }}
        </el-button>
      </div>
    </div>

    <!-- Canvas 容器 -->
    <div class="canvas-wrapper" ref="canvasWrapper">
      <canvas ref="fabricCanvas"></canvas>
      <!-- 绘制提示 -->
      <div v-if="drawMode" class="draw-hint">
        {{ t('asset.visual.drawShopHint') }}
      </div>
    </div>

    <!-- 图例面板 -->
    <div class="legend-panel">
      <div class="legend-title">{{ t('asset.visual.legend') }}</div>
      <div class="legend-items">
        <div class="legend-item" v-for="item in legendItems" :key="item.status">
          <span class="legend-color" :style="{ background: item.color }"></span>
          <span class="legend-label">{{ item.label }}</span>
          <span class="legend-count">({{ item.count }})</span>
        </div>
      </div>
    </div>

    <!-- 属性编辑面板 -->
    <div class="properties-panel" v-if="selectedShop && editMode">
      <div class="panel-header">
        <h4>{{ t('asset.visual.shopProperties') }}</h4>
        <el-button link icon="Close" @click="selectedShop = null" />
      </div>
      <el-form :model="selectedShop" label-width="80px" size="small" @submit.prevent>
        <el-form-item :label="t('asset.visual.shopName')">
          <el-input v-model="selectedShop.shopName" @change="updateSelectedShop" />
        </el-form-item>
        <el-form-item :label="t('asset.visual.shopCode')">
          <el-input v-model="selectedShop.shopCode" @change="updateSelectedShop" />
        </el-form-item>
        <el-form-item :label="t('asset.table.columnStatus')">
          <el-select v-model="selectedShop.status" @change="updateSelectedShop">
            <el-option :label="t('asset.shop.statusAvailable')" value="AVAILABLE" />
            <el-option :label="t('asset.shop.statusRented')" value="RENTED" />
            <el-option :label="t('asset.shop.statusMaintenance')" value="MAINTENANCE" />
            <el-option :label="t('asset.shop.statusReserved')" value="RESERVED" />
          </el-select>
        </el-form-item>
        <el-form-item :label="t('asset.table.columnArea')">
          <el-input-number v-model="selectedShop.area" :min="0" :precision="2" @change="updateSelectedShop" />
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

<script setup name="ShopVisual">
import { ref, computed, onMounted, onBeforeUnmount, watch, nextTick } from 'vue'
import { useI18n } from 'vue-i18n'
import * as fabric from 'fabric'

const { t } = useI18n()
import { updateShop as apiUpdateShop } from '@/api/asset/shop'

const props = defineProps({
  floorId: {
    type: [String, Number],
    default: null
  },
  shops: {
    type: Array,
    default: () => []
  }
})

const emit = defineEmits(['shop-edit', 'shop-delete'])

// 状态
const canvasWrapper = ref(null)
const fabricCanvas = ref(null)
const fileInput = ref(null)
const editMode = ref(false)
const drawMode = ref(false)
const showGrid = ref(false)
const selectedShop = ref(null)
const zoomLevel = ref(1)
const canvasObjects = ref(new Map()) // shopId -> fabric object

// 状态颜色配置
const statusColors = {
  AVAILABLE: '#10B981',   // 绿色
  RENTED: '#3B82F6',      // 蓝色
  MAINTENANCE: '#F59E0B', // 橙色
  RESERVED: '#8B5CF6'     // 紫色
}

// 状态标签配置
const statusLabels = computed(() => ({
  AVAILABLE: t('asset.shop.statusAvailable'),
  RENTED: t('asset.shop.statusRented'),
  MAINTENANCE: t('asset.shop.statusMaintenance'),
  RESERVED: t('asset.shop.statusReserved')
}))

// 图例数据
const legendItems = computed(() => {
  const counts = {
    AVAILABLE: 0,
    RENTED: 0,
    MAINTENANCE: 0,
    RESERVED: 0
  }
  props.shops.forEach(shop => {
    if (counts[shop.status] !== undefined) {
      counts[shop.status]++
    }
  })
  return Object.keys(statusColors).map(status => ({
    status,
    label: statusLabels.value[status],
    color: statusColors[status],
    count: counts[status] || 0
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

  fabricCanvas.value = new fabric.Canvas('fabricCanvas', {
    width,
    height,
    backgroundColor: getComputedStyle(document.documentElement).getPropertyValue('--bg-section').trim(),
    selection: true,
    preserveObjectStacking: true
  })

  // 事件监听
  setupCanvasEvents()

  // 响应式调整大小
  window.addEventListener('resize', handleResize)
}

// 设置画布事件
function setupCanvasEvents() {
  const canvas = fabricCanvas.value
  if (!canvas) return

  // 鼠标按下事件
  canvas.on('mouse:down', (options) => {
    if (drawMode.value && editMode.value) {
      startDrawing(options)
    } else if (options.target && editMode.value) {
      selectShopObject(options.target)
    }
  })

  // 鼠标移动事件
  canvas.on('mouse:move', (options) => {
    if (drawMode.value && isDrawing.value) {
      drawRectangle(options)
    }
  })

  // 鼠标抬起事件
  canvas.on('mouse:up', () => {
    if (drawMode.value && isDrawing.value) {
      finishDrawing()
    }
  })

  // 对象移动事件
  canvas.on('object:moving', (options) => {
    saveObjectPosition(options.target)
  })

  // 对象缩放事件
  canvas.on('object:scaling', (options) => {
    saveObjectPosition(options.target)
  })

  // 选择对象事件
  canvas.on('selection:created', (options) => {
    if (options.selected && options.selected.length > 0) {
      selectShopObject(options.selected[0])
    }
  })

  canvas.on('selection:updated', (options) => {
    if (options.selected && options.selected.length > 0) {
      selectShopObject(options.selected[0])
    }
  })

  canvas.on('selection:cleared', () => {
    if (!editMode.value) {
      selectedShop.value = null
    }
  })

  // 键盘事件
  document.addEventListener('keydown', handleKeyDown)
}

// 绘制相关状态
const isDrawing = ref(false)
const startPoint = ref(null)
const drawingRect = ref(null)

// 开始绘制
function startDrawing(options) {
  const canvas = fabricCanvas.value
  if (!canvas) return

  isDrawing.value = true
  startPoint.value = canvas.getPointer(options.e)

  drawingRect.value = new fabric.Rect({
    left: startPoint.value.x,
    top: startPoint.value.y,
    width: 0,
    height: 0,
    fill: 'rgba(16, 185, 129, 0.3)',
    stroke: '#10B981',
    strokeWidth: 2,
    selectable: false
  })

  canvas.add(drawingRect.value)
}

// 绘制矩形
function drawRectangle(options) {
  const canvas = fabricCanvas.value
  if (!canvas || !drawingRect.value) return

  const point = canvas.getPointer(options.e)
  const width = Math.abs(point.x - startPoint.value.x)
  const height = Math.abs(point.y - startPoint.value.y)
  const left = Math.min(point.x, startPoint.value.x)
  const top = Math.min(point.y, startPoint.value.y)

  drawingRect.value.set({ width, height, left, top })
  canvas.renderAll()
}

// 完成绘制
function finishDrawing() {
  isDrawing.value = false
  drawMode.value = false

  if (!drawingRect.value || drawingRect.value.width < 20 || drawingRect.value.height < 20) {
    if (drawingRect.value) {
      fabricCanvas.value.remove(drawingRect.value)
    }
    drawingRect.value = null
    return
  }

  // 创建新铺位
  const newShop = {
    id: null,
    shopName: t('asset.visual.newShopName', { n: props.shops.length + 1 }),
    shopCode: `S${Date.now()}`,
    status: 'AVAILABLE',
    area: Math.round(drawingRect.value.width * drawingRect.value.height / 100),
    position: JSON.stringify({
      x: drawingRect.value.left,
      y: drawingRect.value.top,
      width: drawingRect.value.width,
      height: drawingRect.value.height
    })
  }

  // 移除绘制矩形
  fabricCanvas.value.remove(drawingRect.value)
  drawingRect.value = null

  // 触发编辑事件
  emit('shop-edit', newShop)
}

// 选择铺位对象
function selectShopObject(fabricObject) {
  if (!fabricObject) return

  const shopData = fabricObject.shopData
  if (shopData) {
    selectedShop.value = { ...shopData }
  }
}

// 保存对象位置
function saveObjectPosition(fabricObject) {
  if (!fabricObject || !fabricObject.shopData || !fabricObject.shopData.id) return

  const position = {
    x: Math.round(fabricObject.left),
    y: Math.round(fabricObject.top),
    width: Math.round(fabricObject.getScaledWidth()),
    height: Math.round(fabricObject.getScaledHeight())
  }

  // 保存到后端
  apiUpdateShop(fabricObject.shopData.id, {
    position: JSON.stringify(position)
  }).catch(() => {})
}

// 更新选中的铺位
function updateSelectedShop() {
  if (!selectedShop.value || !selectedShop.value.id) return

  const fabricObject = canvasObjects.value.get(selectedShop.value.id)
  if (fabricObject) {
    // 更新对象显示
    updateFabricObject(fabricObject, selectedShop.value)
  }

  // 保存到后端
  apiUpdateShop(selectedShop.value.id, selectedShop.value).catch(() => {})

  // 更新父组件数据
  emit('shop-edit', selectedShop.value)
}

// 更新 Fabric 对象
function updateFabricObject(fabricObject, shop) {
  fabricObject.set('fill', statusColors[shop.status] || '#9CA3AF')
  fabricObject.shopData = { ...shop }
  fabricCanvas.value?.renderAll()
}

// 渲染铺位
function renderShops() {
  const canvas = fabricCanvas.value
  if (!canvas) return

  // 清除现有对象
  canvasObjects.value.forEach((obj) => {
    canvas.remove(obj)
  })
  canvasObjects.value.clear()

  // 渲染每个铺位
  props.shops.forEach(shop => {
    let x, y, width, height

    // 解析位置信息
    if (shop.position) {
      try {
        const pos = JSON.parse(shop.position)
        x = pos.x || 100
        y = pos.y || 100
        width = pos.width || 80
        height = pos.height || 60
      } catch {
        // 默认位置
        x = 100 + canvasObjects.value.size() * 100
        y = 100
        width = 80
        height = 60
      }
    } else {
      // 默认位置
      x = 100 + canvasObjects.value.size() * 100
      y = 100
      width = 80
      height = 60
    }

    // 创建矩形
    const rect = new fabric.Rect({
      id: shop.id,
      left: x,
      top: y,
      width: width,
      height: height,
      fill: statusColors[shop.status] || '#9CA3AF',
      stroke: getCanvasStroke(),
      strokeWidth: 1,
      selectable: editMode.value,
      hasControls: editMode.value,
      hoverCursor: editMode.value ? 'move' : 'pointer',
      shopData: shop
    })

    // 创建文本
    const text = new fabric.Text(shop.shopName || shop.shopCode, {
      left: x + width / 2,
      top: y + height / 2,
      fontSize: 12,
      fill: '#fff',
      originX: 'center',
      originY: 'center',
      selectable: false,
      evented: false
    })

    // 创建组
    const group = new fabric.Group([rect, text], {
      selectable: editMode.value,
      hasControls: editMode.value
    })

    group.shopData = shop
    canvas.add(group)
    canvasObjects.value.set(shop.id, group)
  })

  canvas.renderAll()
}

// 切换编辑模式
function toggleEditMode() {
  editMode.value = !editMode.value
  const canvas = fabricCanvas.value

  canvasObjects.value.forEach(obj => {
    obj.set({
      selectable: editMode.value,
      hasControls: editMode.value,
      hoverCursor: editMode.value ? 'move' : 'pointer'
    })
  })

  canvas.renderAll()
}

// 启用绘制模式
function enableDrawMode() {
  if (!editMode.value) {
    editMode.value = true
    toggleEditMode()
  }
  drawMode.value = true
}

// 删除选中对象
function deleteSelected() {
  if (!selectedShop.value || !selectedShop.value.id) return

  const fabricObject = canvasObjects.value.get(selectedShop.value.id)
  if (fabricObject) {
    fabricCanvas.value.remove(fabricObject)
    canvasObjects.value.delete(selectedShop.value.id)
    fabricCanvas.value.renderAll()
  }

  emit('shop-delete', selectedShop.value)
  selectedShop.value = null
}

// 缩放操作
function zoomIn() {
  zoomLevel.value = Math.min(zoomLevel.value + 0.1, 2)
  fabricCanvas.value?.setZoom(zoomLevel.value)
}

function zoomOut() {
  zoomLevel.value = Math.max(zoomLevel.value - 0.1, 0.5)
  fabricCanvas.value?.setZoom(zoomLevel.value)
}

function resetView() {
  zoomLevel.value = 1
  fabricCanvas.value?.setZoom(1)
  fabricCanvas.value?.absolutePan({ x: 0, y: 0 })
}

// 导入背景图
function importBackground() {
  fileInput.value?.click()
}

function handleFileChange(e) {
  const file = e.target.files?.[0]
  if (!file) return

  const reader = new FileReader()
  reader.onload = (event) => {
    fabric.Image.fromURL(event.target.result, (img) => {
      const canvas = fabricCanvas.value
      if (!canvas) return

      img.scaleToWidth(canvas.width)
      canvas.setBackgroundImage(img, () => {
        canvas.renderAll()
      })
    })
  }
  reader.readAsDataURL(file)
}

// 处理窗口大小变化
function handleResize() {
  if (!canvasWrapper.value || !fabricCanvas.value) return

  const wrapper = canvasWrapper.value
  fabricCanvas.value.setDimensions({
    width: wrapper.clientWidth,
    height: wrapper.clientHeight
  })
}

// 处理键盘事件
function handleKeyDown(e) {
  if (e.key === 'Escape' && drawMode.value) {
    drawMode.value = false
    if (drawingRect.value) {
      fabricCanvas.value.remove(drawingRect.value)
      drawingRect.value = null
    }
  }
}

// 监听 shops 变化
watch(() => props.shops, () => {
  renderShops()
}, { deep: true })

// 监听编辑模式变化
watch(editMode, () => {
  renderShops()
})

// 生命周期
onMounted(() => {
  nextTick(() => {
    initCanvas()
    renderShops()
  })
})

onBeforeUnmount(() => {
  window.removeEventListener('resize', handleResize)
  document.removeEventListener('keydown', handleKeyDown)
  fabricCanvas.value?.dispose()
})
</script>

<style scoped lang="scss">
.shop-visual-container {
  display: flex;
  flex-direction: column;
  height: 100%;
  position: relative;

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
    top: 70px;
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
