<template>
  <div class="placement-visual-container">
    <!-- 工具栏 -->
    <div class="visual-toolbar">
      <div class="toolbar-left">
        <el-button-group>
          <el-button
            :type="filterPlaced === null ? '' : (filterPlaced ? 'success' : 'info')"
            @click="toggleFilter"
          >
            <Filter class="el-icon--left" />
            {{ filterLabel }}
          </el-button>
        </el-button-group>
      </div>
      <div class="toolbar-center">
        <el-button-group>
          <el-button @click="zoomOut"><Minus /></el-button>
          <el-button disabled>{{ Math.round(zoomLevel * 100) }}%</el-button>
          <el-button @click="zoomIn"><Plus /></el-button>
        </el-button-group>
      </div>
      <div class="toolbar-right">
        <el-button @click="resetView"><RotateCcw /></el-button>
      </div>
    </div>

    <!-- Canvas 容器 -->
    <div class="canvas-wrapper" ref="canvasWrapper">
      <canvas ref="fabricCanvas"></canvas>
      <!-- Tooltip -->
      <div v-if="tooltipVisible" class="shop-tooltip" :style="tooltipStyle">
        {{ tooltipContent }}
      </div>
    </div>

    <!-- 图例面板 -->
    <div class="legend-panel">
      <div class="legend-title">{{ t('merchant.placement.statusLegend') }}</div>
      <div class="legend-items">
        <div class="legend-item" @click="setFilter(null)" :class="{ active: filterPlaced === null }">
          <span class="legend-color" style="background: #c0c4cc;"></span>
          <span class="legend-label">{{ t('merchant.placement.unplaced') }}</span>
          <span class="legend-count">({{ counts.unplaced }})</span>
        </div>
        <div class="legend-item" @click="setFilter(true)" :class="{ active: filterPlaced === true }">
          <span class="legend-color" style="background: #67c23a;"></span>
          <span class="legend-label">{{ t('merchant.placement.placed') }}</span>
          <span class="legend-count">({{ counts.placed }})</span>
        </div>
        <div class="legend-item" @click="setFilter(false)" :class="{ active: filterPlaced === false }">
          <span class="legend-color" style="background: #909399;"></span>
          <span class="legend-label">{{ t('merchant.placement.all') }}</span>
          <span class="legend-count">({{ shops.length }})</span>
        </div>
      </div>
    </div>

    <!-- 侧边详情面板 -->
    <div class="detail-panel" v-if="selectedShop" :class="{ show: !!selectedShop }">
      <div class="panel-header">
        <h4>{{ t('merchant.placement.shopDetail') }}</h4>
        <el-button link @click="selectedShop = null"><X /></el-button>
      </div>
      <div class="panel-content">
        <div class="detail-row">
          <span class="detail-label">{{ t('merchant.placement.shopCode') }}:</span>
          <span class="detail-value">{{ selectedShop.shopCode || '-' }}</span>
        </div>
        <div class="detail-row">
          <span class="detail-label">{{ t('merchant.placement.shopName') }}:</span>
          <span class="detail-value">{{ selectedShop.shopName || '-' }}</span>
        </div>
        <div class="detail-row">
          <span class="detail-label">{{ t('merchant.placement.area') }}:</span>
          <span class="detail-value">{{ selectedShop.area || '-' }} m²</span>
        </div>
        <div class="detail-row">
          <span class="detail-label">{{ t('merchant.placement.businessTypeName') }}:</span>
          <span class="detail-value">{{ selectedShop.businessTypeName || '-' }}</span>
        </div>
        <div class="detail-row" v-if="selectedShop.placed">
          <span class="detail-label">{{ t('merchant.placement.brand') }}:</span>
          <span class="detail-value brand-value">{{ selectedShop.brandName || '-' }}</span>
        </div>
        <div class="detail-actions">
          <template v-if="!selectedShop.placed">
            <el-button type="primary" size="small" @click="handleAssign(selectedShop)">
              {{ t('merchant.placement.assign') }}
            </el-button>
          </template>
          <template v-else>
            <el-button type="primary" size="small" @click="handleReplace(selectedShop)">
              {{ t('merchant.placement.replace') }}
            </el-button>
            <el-button type="danger" size="small" @click="handleClear(selectedShop)">
              {{ t('merchant.placement.clear') }}
            </el-button>
          </template>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onBeforeUnmount, watch, nextTick } from 'vue'
import { useI18n } from 'vue-i18n'
import { Filter, Minus, Plus, RotateCcw, X } from 'lucide-vue-next'

const { t } = useI18n()

// 引入 fabric.js (从 AssetVisual 复用)
let fabric = null
try {
  fabric = require('fabric')
} catch (e) {
  console.error('fabric.js not loaded:', e)
}

const props = defineProps({
  shops: {
    type: Array,
    default: () => []
  }
})

const emit = defineEmits(['assign', 'replace', 'clear'])

const canvasWrapper = ref(null)
const fabricCanvas = ref(null)
const selectedShop = ref(null)
const tooltipVisible = ref(false)
const tooltipContent = ref('')
const tooltipStyle = ref({ left: '0px', top: '0px' })
const zoomLevel = ref(1)
const filterPlaced = ref(null) // null: all, true: placed only, false: unplaced only
const canvasObjects = ref(new Map())

let canvas = null

// 统计
const counts = computed(() => {
  const result = { placed: 0, unplaced: 0 }
  props.shops.forEach(shop => {
    if (shop.placed) result.placed++
    else result.unplaced++
  })
  return result
})

// 过滤器标签
const filterLabel = computed(() => {
  if (filterPlaced.value === null) return t('merchant.placement.all')
  if (filterPlaced.value === true) return t('merchant.placement.placed')
  return t('merchant.placement.unplaced')
})

// 过滤后的铺位
const filteredShops = computed(() => {
  if (filterPlaced.value === null) return props.shops
  return props.shops.filter(shop => shop.placed === filterPlaced.value)
})

// 获取落位颜色
function getCanvasStroke() {
  return getComputedStyle(document.documentElement).getPropertyValue('--text-secondary').trim() || '#333'
}

function getPlacementColor(shop) {
  if (!shop.placed) return '#c0c4cc' // 灰色：未落位
  return '#67c23a' // 绿色：已落位
}

// 初始化画布
function initCanvas() {
  if (!fabric || !canvasWrapper.value) return

  const wrapper = canvasWrapper.value
  const width = wrapper.clientWidth
  const height = wrapper.clientHeight

  canvas = new fabric.Canvas(fabricCanvas.value, {
    width,
    height,
    backgroundColor: getComputedStyle(document.documentElement).getPropertyValue('--bg-section').trim(),
    selection: true,
    preserveObjectStacking: true
  })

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

  // 鼠标悬浮显示Tooltip
  canvas.on('mouse:over', (options) => {
    if (options.target && options.target.shopData) {
      const shop = options.target.shopData
      tooltipContent.value = `${shop.shopCode || shop.shopName} | ${shop.area || 0}㎡ | ${shop.placed ? (shop.brandName || t('merchant.placement.statusPlaced')) : t('merchant.placement.statusUnplaced')}`
      tooltipVisible.value = true
    }
  })

  canvas.on('mouse:out', () => {
    tooltipVisible.value = false
  })

  canvas.on('mouse:move', (options) => {
    if (tooltipVisible.value) {
      const evt = options.e
      tooltipStyle.value = {
        left: `${evt.offsetX + 15}px`,
        top: `${evt.offsetY + 15}px`
      }
    }
  })

  // 点击选中
  canvas.on('mouse:down', (options) => {
    if (options.target && options.target.shopData) {
      selectedShop.value = { ...options.target.shopData }
    } else if (!options.target) {
      selectedShop.value = null
    }
  })
}

// 渲染铺位
function renderShops() {
  if (!canvas || !fabric) return

  // 清除现有对象
  canvasObjects.value.forEach(obj => canvas.remove(obj))
  canvasObjects.value.clear()

  filteredShops.value.forEach(shop => {
    const position = shop.position || { x: 100, y: 100, width: 80, height: 60 }
    const fillColor = getPlacementColor(shop)

    // 创建矩形
    const rect = new fabric.Rect({
      left: (position.x || 100) + (position.width || 80) / 2,
      top: (position.y || 100) + (position.height || 60) / 2,
      originX: 'center',
      originY: 'center',
      width: position.width || 80,
      height: position.height || 60,
      fill: fillColor,
      stroke: getCanvasStroke(),
      strokeWidth: 2,
      rx: 4,
      ry: 4
    })

    // 创建文字
    const displayText = shop.shopCode || shop.shopName || '-'
    const text = new fabric.Text(displayText, {
      left: 0,
      top: 0,
      fontSize: 12,
      fontWeight: 'bold',
      fill: '#ffffff',
      textAlign: 'center',
      originX: 'center',
      originY: 'center'
    })

    // 创建组合
    const group = new fabric.Group([rect, text], {
      left: (position.x || 100) + (position.width || 80) / 2,
      top: (position.y || 100) + (position.height || 60) / 2,
      originX: 'center',
      originY: 'center',
      selectable: true,
      hoverCursor: 'pointer'
    })

    group.shopData = shop

    canvas.add(group)
    canvasObjects.value.set(shop.id || shop.shopId, group)
  })

  canvas.renderAll()
}

function toggleFilter() {
  if (filterPlaced.value === null) {
    filterPlaced.value = true
  } else if (filterPlaced.value === true) {
    filterPlaced.value = false
  } else {
    filterPlaced.value = null
  }
  renderShops()
}

function setFilter(value) {
  filterPlaced.value = value
  renderShops()
}

function zoomIn() {
  if (!canvas) return
  zoomLevel.value = Math.min(zoomLevel.value + 0.1, 5)
  canvas.setZoom(zoomLevel.value)
}

function zoomOut() {
  if (!canvas) return
  zoomLevel.value = Math.max(zoomLevel.value - 0.1, 0.1)
  canvas.setZoom(zoomLevel.value)
}

function resetView() {
  if (!canvas) return
  zoomLevel.value = 1
  canvas.setZoom(1)
  canvas.absolutePan({ x: 0, y: 0 })
}

function handleResize() {
  if (!canvasWrapper.value || !canvas) return
  const wrapper = canvasWrapper.value
  const width = wrapper.clientWidth
  const height = wrapper.clientHeight
  if (width > 0 && height > 0) {
    canvas.setDimensions({ width, height })
    canvas.renderAll()
  }
}

function handleAssign(shop) {
  emit('assign', shop)
}

function handleReplace(shop) {
  emit('replace', shop)
}

function handleClear(shop) {
  emit('clear', shop)
}

watch(() => props.shops, () => {
  renderShops()
}, { deep: true })

onMounted(() => {
  nextTick(() => {
    initCanvas()
    renderShops()
  })
})

onBeforeUnmount(() => {
  window.removeEventListener('resize', handleResize)
  canvas?.dispose()
})

defineExpose({
  refresh: renderShops
})
</script>

<style scoped>
.placement-visual-container {
  display: flex;
  flex-direction: column;
  height: 100%;
  position: relative;
  background: var(--bg-section);
}

.visual-toolbar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 12px 16px;
  background: var(--bg-card);
  border-bottom: 1px solid var(--border-base);
}

.toolbar-left,
.toolbar-center,
.toolbar-right {
  display: flex;
  align-items: center;
  gap: 8px;
}

.canvas-wrapper {
  flex: 1;
  position: relative;
  background: var(--bg-section);
  overflow: hidden;
}

.canvas-wrapper canvas {
  display: block;
}

.shop-tooltip {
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
}

.legend-panel {
  position: absolute;
  top: 70px;
  left: 16px;
  padding: 12px;
  background: var(--bg-overlay);
  border-radius: 4px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
  z-index: 10;
}

.legend-title {
  font-size: 14px;
  font-weight: 600;
  color: var(--text-primary);
  margin-bottom: 8px;
}

.legend-items {
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.legend-item {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 4px 8px;
  border-radius: 4px;
  cursor: pointer;
  transition: background 0.2s;
}

.legend-item:hover {
  background: var(--bg-section);
}

.legend-item.active {
  background: var(--bg-info-light);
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
  margin-left: auto;
}

.detail-panel {
  position: absolute;
  top: 70px;
  right: -320px;
  width: 300px;
  height: calc(100% - 100px);
  background: var(--bg-overlay);
  border-radius: 4px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
  transition: right 0.3s ease;
  overflow: hidden;
  display: flex;
  flex-direction: column;
}

.detail-panel.show {
  right: 16px;
}

.panel-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 12px 16px;
  border-bottom: 1px solid var(--border-base);
  background: var(--bg-muted);
}

.panel-header h4 {
  margin: 0;
  font-size: 14px;
  font-weight: 600;
  color: var(--text-primary);
}

.panel-content {
  flex: 1;
  padding: 16px;
  overflow-y: auto;
}

.detail-row {
  display: flex;
  margin-bottom: 12px;
}

.detail-label {
  width: 80px;
  font-size: 13px;
  color: var(--text-secondary);
  flex-shrink: 0;
}

.detail-value {
  flex: 1;
  font-size: 13px;
  color: var(--text-primary);
}

.brand-value {
  font-weight: 500;
  color: var(--primary);
}

.detail-actions {
  display: flex;
  gap: 8px;
  margin-top: 16px;
  padding-top: 16px;
  border-top: 1px solid var(--border-base);
}
</style>
