<template>
  <div class="process-designer">
    <!-- 工具栏 -->
    <div class="designer-toolbar">
      <el-button-group>
        <el-button @click="handleZoomIn" title="放大">
          <el-icon><ZoomIn /></el-icon>
        </el-button>
        <el-button @click="handleZoomOut" title="缩小">
          <el-icon><ZoomOut /></el-icon>
        </el-button>
        <el-button @click="handleResetZoom" title="重置缩放">
          <el-icon><FullScreen /></el-icon>
        </el-button>
      </el-button-group>
      <el-divider direction="vertical" />
      <el-button-group>
        <el-button @click="handleUndo" :disabled="!canUndo" title="撤销">
          <el-icon><Back /></el-icon>
        </el-button>
        <el-button @click="handleRedo" :disabled="!canRedo" title="重做">
          <el-icon><Right /></el-icon>
        </el-button>
      </el-button-group>
      <el-divider direction="vertical" />
      <el-button type="primary" @click="handleSave">
        <el-icon><Check /></el-icon>保存
      </el-button>
    </div>

    <!-- 节点面板 -->
    <div class="designer-container">
      <div class="node-panel">
        <div class="panel-title">流程节点</div>
        <div class="node-list">
          <div
            class="node-item"
            v-for="node in nodeTypes"
            :key="node.type"
            @mousedown="handleDragStart(node, $event)"
          >
            <div class="node-icon" :style="{ backgroundColor: node.color }">
              <el-icon><component :is="node.icon" /></el-icon>
            </div>
            <span class="node-label">{{ node.label }}</span>
          </div>
        </div>
      </div>

      <!-- 画布 -->
      <div class="designer-canvas" ref="canvasRef"></div>

      <!-- 属性面板 -->
      <div class="property-panel" v-if="selectedNode">
        <div class="panel-title">节点属性</div>
        <el-form label-width="80px" size="small">
          <el-form-item label="节点名称">
            <el-input v-model="nodeProperties.name" @change="handlePropertyChange" />
          </el-form-item>
          <!-- 审批节点属性 -->
          <template v-if="selectedNode.properties?.nodeType === 'TASK' || selectedNode.type === 'rect'">
            <el-form-item label="审批人类型">
              <el-select v-model="nodeProperties.assigneeType" @change="handlePropertyChange" style="width: 100%">
                <el-option label="指定用户" value="USER" />
                <el-option label="角色" value="ROLE" />
                <el-option label="部门" value="DEPT" />
                <el-option label="发起人" value="INITIATOR" />
              </el-select>
            </el-form-item>
            <el-form-item label="审批人ID" v-if="nodeProperties.assigneeType && nodeProperties.assigneeType !== 'INITIATOR'">
              <el-input v-model="nodeProperties.assigneeIds" @change="handlePropertyChange" placeholder="多个ID用逗号分隔" />
            </el-form-item>
            <el-form-item label="多实例类型">
              <el-select v-model="nodeProperties.multiInstanceType" @change="handlePropertyChange" style="width: 100%">
                <el-option label="单人审批" value="" />
                <el-option label="顺序审批" value="SEQUENTIAL" />
                <el-option label="并行审批" value="PARALLEL" />
                <el-option label="会签" value="COUNTERSIGN" />
              </el-select>
            </el-form-item>
            <el-form-item label="通过比例" v-if="nodeProperties.multiInstanceType === 'COUNTERSIGN'">
              <el-input-number v-model="nodeProperties.passRatio" :min="1" :max="100" @change="handlePropertyChange" />%
            </el-form-item>
          </template>
          <!-- 条件节点属性 -->
          <template v-if="selectedNode.properties?.nodeType === 'CONDITION' || selectedNode.type === 'diamond'">
            <el-form-item label="条件表达式">
              <el-input v-model="nodeProperties.condition" type="textarea" :rows="3" @change="handlePropertyChange" placeholder="如: amount > 10000" />
            </el-form-item>
          </template>
        </el-form>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted, onBeforeUnmount, watch, nextTick } from 'vue'
import LogicFlow from '@logicflow/core'
import { SelectionSelect, MiniMap } from '@logicflow/extension'
import '@logicflow/core/dist/style/index.css'
import '@logicflow/extension/lib/style/index.css'
import {
  ZoomIn, ZoomOut, FullScreen, Back, Right, Check,
  VideoPause, VideoPlay, Switch, SuccessFilled
} from '@element-plus/icons-vue'

const props = defineProps({
  modelValue: {
    type: String,
    default: ''
  },
  readonly: {
    type: Boolean,
    default: false
  }
})

const emit = defineEmits(['update:modelValue', 'save'])

const canvasRef = ref(null)
let lf = null
const selectedNode = ref(null)
const nodeProperties = ref({})
const canUndo = ref(false)
const canRedo = ref(false)

// 节点类型定义
const nodeTypes = [
  { type: 'circle', label: '开始', icon: 'VideoPlay', color: '#67C23A', text: '开始' },
  { type: 'circle', label: '结束', icon: 'VideoPause', color: '#F56C6C', text: '结束', isEnd: true },
  { type: 'rect', label: '审批节点', icon: 'SuccessFilled', color: '#409EFF', text: '审批' },
  { type: 'diamond', label: '条件节点', icon: 'Switch', color: '#E6A23C', text: '条件' }
]

// 初始化LogicFlow
const initLogicFlow = () => {
  if (!canvasRef.value) return

  lf = new LogicFlow({
    container: canvasRef.value,
    grid: {
      size: 10,
      visible: true,
      type: 'dot'
    },
    keyboard: {
      enabled: true
    },
    plugins: [SelectionSelect, MiniMap],
    edgeTextDraggable: true,
    nodeTextDraggable: true,
    isSilentMode: props.readonly,
    style: {
      circle: {
        r: 25,
        fill: '#67C23A',
        stroke: '#67C23A'
      },
      rect: {
        width: 120,
        height: 40,
        radius: 5,
        fill: '#409EFF',
        stroke: '#409EFF'
      },
      diamond: {
        rx: 35,
        ry: 30,
        fill: '#E6A23C',
        stroke: '#E6A23C'
      }
    }
  })

  // 设置默认边样式
  lf.setDefaultEdgeType('polyline')
  lf.setTheme({
    polyline: {
      stroke: '#999',
      strokeWidth: 2,
      outlineColor: '#88f'
    },
    arrow: {
      offset: 4,
      verticalLength: 3
    },
    nodeText: {
      color: '#fff',
      fontSize: 14
    }
  })

  // 监听节点选中事件
  lf.on('node:click', ({ data }) => {
    selectedNode.value = data
    nodeProperties.value = { ...data.properties }
  })

  // 监听画布点击（取消选中）
  lf.on('blank:click', () => {
    selectedNode.value = null
    nodeProperties.value = {}
  })

  // 监听历史记录变化
  lf.on('history:change', () => {
    canUndo.value = lf.history.undos.length > 1
    canRedo.value = lf.history.redos.length > 0
  })

  // 加载数据
  if (props.modelValue) {
    try {
      const graphData = JSON.parse(props.modelValue)
      lf.render(graphData)
    } catch (e) {
      console.error('解析流程图数据失败', e)
      renderDefaultGraph()
    }
  } else {
    renderDefaultGraph()
  }
}

// 渲染默认流程图
const renderDefaultGraph = () => {
  lf.render({
    nodes: [
      {
        id: 'start_1',
        type: 'circle',
        x: 200,
        y: 200,
        text: '开始',
        properties: {
          name: '开始',
          nodeType: 'START'
        }
      }
    ],
    edges: []
  })
}

// 拖拽开始
const handleDragStart = (node, e) => {
  if (props.readonly) return

  const nodeType = node.isEnd ? 'END' : (node.type === 'circle' ? 'START' : (node.type === 'rect' ? 'TASK' : 'CONDITION'))

  lf.dnd.startDrag({
    type: node.type,
    text: node.text,
    properties: {
      name: node.label,
      nodeType: nodeType
    }
  })
}

// 缩放操作
const handleZoomIn = () => lf?.zoom(true)
const handleZoomOut = () => lf?.zoom(false)
const handleResetZoom = () => lf?.resetZoom()

// 撤销重做
const handleUndo = () => lf?.undo()
const handleRedo = () => lf?.redo()

// 属性变更
const handlePropertyChange = () => {
  if (selectedNode.value && lf) {
    lf.setProperties(selectedNode.value.id, nodeProperties.value)
    // 更新节点文本
    if (nodeProperties.value.name) {
      lf.updateText(selectedNode.value.id, nodeProperties.value.name)
    }
  }
}

// 保存
const handleSave = () => {
  if (!lf) return
  const graphData = lf.getGraphData()
  const graphJson = JSON.stringify(graphData)
  emit('update:modelValue', graphJson)
  emit('save', graphJson)
}

// 获取图数据（供外部调用）
const getGraphData = () => {
  if (!lf) return null
  return lf.getGraphData()
}

// 获取图JSON字符串
const getGraphJson = () => {
  if (!lf) return ''
  return JSON.stringify(lf.getGraphData())
}

// 暴露方法
defineExpose({
  getGraphData,
  getGraphJson
})

// 监听modelValue变化
watch(() => props.modelValue, (newVal) => {
  if (newVal && lf) {
    try {
      const graphData = JSON.parse(newVal)
      lf.render(graphData)
    } catch (e) {
      console.error('解析流程图数据失败', e)
    }
  }
})

onMounted(() => {
  nextTick(() => {
    initLogicFlow()
  })
})

onBeforeUnmount(() => {
  if (lf) {
    try {
      // 检查 destroy 方法是否存在
      if (typeof lf.destroy === 'function') {
        lf.destroy()
      } else if (typeof lf.clear === 'function') {
        // 某些版本可能使用 clear 方法
        lf.clear()
      }
    } catch (error) {
      console.warn('清理 LogicFlow 实例时出错:', error)
    } finally {
      lf = null
    }
  }
})
</script>

<style scoped>
.process-designer {
  display: flex;
  flex-direction: column;
  height: 100%;
  border: 1px solid #dcdfe6;
  border-radius: 4px;
  background: #fff;
}

.designer-toolbar {
  display: flex;
  align-items: center;
  padding: 8px 12px;
  border-bottom: 1px solid #dcdfe6;
  background: #fafafa;
}

.designer-container {
  display: flex;
  flex: 1;
  overflow: hidden;
}

.node-panel {
  width: 160px;
  border-right: 1px solid #dcdfe6;
  background: #fafafa;
  overflow-y: auto;
}

.panel-title {
  padding: 12px;
  font-weight: 600;
  font-size: 14px;
  border-bottom: 1px solid #dcdfe6;
  color: #303133;
}

.node-list {
  padding: 12px;
}

.node-item {
  display: flex;
  align-items: center;
  padding: 8px;
  margin-bottom: 8px;
  border: 1px solid #dcdfe6;
  border-radius: 4px;
  cursor: grab;
  transition: all 0.2s;
}

.node-item:hover {
  border-color: #409eff;
  background: #ecf5ff;
}

.node-icon {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 28px;
  height: 28px;
  border-radius: 4px;
  color: #fff;
  margin-right: 8px;
}

.node-label {
  font-size: 13px;
  color: #606266;
}

.designer-canvas {
  flex: 1;
  background: #f5f7fa;
}

.property-panel {
  width: 280px;
  border-left: 1px solid #dcdfe6;
  background: #fafafa;
  overflow-y: auto;
}

.property-panel :deep(.el-form) {
  padding: 12px;
}

.property-panel :deep(.el-form-item) {
  margin-bottom: 12px;
}
</style>
