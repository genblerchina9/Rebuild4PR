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
      <el-button
        @click="handleDeleteSelected"
        :disabled="!selectedElement || readonly"
        title="删除选中"
        type="danger"
        plain
      >
        <el-icon><Delete /></el-icon>
      </el-button>
    </div>

    <!-- 节点面板 -->
    <div class="designer-container">
      <div class="node-panel" v-if="!readonly">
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
      <div class="property-panel" v-if="selectedElement">
        <!-- 节点属性 -->
        <template v-if="selectionType === 'node'">
          <div class="panel-title">
            <span>节点属性</span>
            <el-tag :type="nodeTypeTag.type" size="small" effect="plain">{{ nodeTypeTag.label }}</el-tag>
          </div>
          <el-form label-width="80px" size="default">
            <el-form-item label="节点ID">
              <el-input :model-value="selectedElement.id" disabled size="small" />
            </el-form-item>
            <el-form-item label="节点名称">
              <el-input v-model="nodeProperties.name" @change="handleNodePropertyChange" :disabled="readonly" />
            </el-form-item>

            <!-- 审批节点属性 -->
            <template v-if="isTaskNode">
              <el-divider content-position="left">审批设置</el-divider>
              <el-form-item label="审批人类型">
                <el-select v-model="nodeProperties.assigneeType" @change="handleNodePropertyChange" style="width: 100%" :teleported="false" :disabled="readonly">
                  <el-option label="指定用户" value="USER" />
                  <el-option label="角色" value="ROLE" />
                  <el-option label="部门" value="DEPT" />
                  <el-option label="发起人" value="INITIATOR" />
                </el-select>
              </el-form-item>
              <el-form-item label="审批人ID" v-if="nodeProperties.assigneeType && nodeProperties.assigneeType !== 'INITIATOR'">
                <el-input v-model="nodeProperties.assigneeIds" @change="handleNodePropertyChange" placeholder="多个ID用逗号分隔" :disabled="readonly" />
              </el-form-item>
              <el-form-item label="多实例类型">
                <el-select v-model="nodeProperties.multiInstanceType" @change="handleNodePropertyChange" style="width: 100%" :teleported="false" :disabled="readonly">
                  <el-option label="单人审批" value="" />
                  <el-option label="顺序审批" value="SEQUENTIAL" />
                  <el-option label="并行审批" value="PARALLEL" />
                  <el-option label="会签" value="COUNTERSIGN" />
                </el-select>
              </el-form-item>
              <el-form-item label="通过比例" v-if="nodeProperties.multiInstanceType === 'COUNTERSIGN'">
                <el-input-number v-model="nodeProperties.passRatio" :min="1" :max="100" @change="handleNodePropertyChange" :disabled="readonly" />%
              </el-form-item>
              <el-divider content-position="left">高级设置</el-divider>
              <el-form-item label="超时(小时)">
                <el-input-number v-model="nodeProperties.timeout" :min="0" :max="720" @change="handleNodePropertyChange" :disabled="readonly" placeholder="0=不限" controls-position="right" style="width: 100%" />
              </el-form-item>
              <el-form-item label="驳回策略">
                <el-select v-model="nodeProperties.rejectStrategy" @change="handleNodePropertyChange" style="width: 100%" :teleported="false" :disabled="readonly" clearable>
                  <el-option label="退回上一步" value="PREVIOUS" />
                  <el-option label="退回发起人" value="INITIATOR" />
                  <el-option label="直接终止" value="TERMINATE" />
                </el-select>
              </el-form-item>
              <el-form-item label="允许转办">
                <el-switch v-model="nodeProperties.allowTransfer" @change="handleNodePropertyChange" :disabled="readonly" />
              </el-form-item>
              <el-form-item label="允许加签">
                <el-switch v-model="nodeProperties.allowDelegate" @change="handleNodePropertyChange" :disabled="readonly" />
              </el-form-item>
              <el-divider content-position="left">通知设置</el-divider>
              <el-form-item label="启用通知">
                <el-switch v-model="nodeProperties.notificationEnabled" @change="handleNotificationEnabledChange" :disabled="readonly" />
              </el-form-item>
              <template v-if="nodeProperties.notificationEnabled">
                <el-form-item label="通知审批人">
                  <el-switch v-model="nodeProperties.notifyAssignee" @change="handleNodePropertyChange" :disabled="readonly" />
                  <div class="form-item-tip">开启后，审批人将收到通知（默认启用）</div>
                </el-form-item>
                <el-form-item label="模板">
                  <el-select v-model="nodeProperties.notificationTemplateKey" @change="handleNodePropertyChange" style="width: 100%" :teleported="false" :disabled="readonly" clearable placeholder="选择通知模板">
                    <el-option v-for="t in notificationTemplates" :key="t.key" :label="t.label" :value="t.key" />
                  </el-select>
                </el-form-item>
                <el-form-item label="通知其他人" v-if="nodeProperties.notificationTemplateKey">
                  <div class="notify-others-config">
                    <div v-for="(other, index) in nodeProperties.notifyOthers" :key="index" class="notify-other-item">
                      <el-select v-model="other.type" @change="handleNodePropertyChange" style="width: 100px" :teleported="false" :disabled="readonly">
                        <el-option label="发起人" value="INITIATOR" />
                        <el-option label="商户" value="MERCHANT" />
                        <el-option label="角色" value="ROLES" />
                        <el-option label="指定用户" value="USERS" />
                      </el-select>
                      <el-select v-model="other.templateKey" @change="handleNodePropertyChange" style="width: 120px" :teleported="false" :disabled="readonly" clearable placeholder="模板">
                        <el-option v-for="t in notificationTemplates" :key="t.key" :label="t.label" :value="t.key" />
                      </el-select>
                      <el-button link type="danger" @click="removeNotifyOther(index)" :disabled="readonly">
                        <el-icon><Delete /></el-icon>
                      </el-button>
                    </div>
                    <el-button link type="primary" @click="addNotifyOther" :disabled="readonly" size="small">
                      <el-icon><Plus /></el-icon>添加
                    </el-button>
                  </div>
                </el-form-item>
                <el-form-item label="角色" v-if="hasNotifyOtherType('ROLES')" style="margin-top: 8px;">
                  <el-select v-model="nodeProperties.notificationRoleKeys" multiple @change="handleNodePropertyChange" style="width: 100%" :teleported="false" :disabled="readonly" placeholder="选择角色">
                    <el-option v-for="r in roleOptions" :key="r.key" :label="r.label" :value="r.key" />
                  </el-select>
                </el-form-item>
                <el-form-item label="指定用户" v-if="hasNotifyOtherType('USERS')" style="margin-top: 8px;">
                  <el-input v-model="nodeProperties.notificationUserIds" @change="handleNodePropertyChange" placeholder="用户ID，多个用逗号分隔" :disabled="readonly" />
                </el-form-item>
                <el-form-item label="渠道">
                  <el-checkbox-group v-model="nodeProperties.notificationChannels" @change="handleNodePropertyChange">
                    <el-checkbox value="IN_APP" :disabled="readonly">PC站内信</el-checkbox>
                    <el-checkbox value="MINI_APP" :disabled="readonly">小程序</el-checkbox>
                  </el-checkbox-group>
                </el-form-item>
              </template>
            </template>

            <!-- 条件节点属性 -->
            <template v-if="isConditionNode">
              <el-divider content-position="left">条件设置</el-divider>
              <el-form-item label="条件表达式">
                <el-input v-model="nodeProperties.condition" type="textarea" :rows="3" @change="handleNodePropertyChange" placeholder="如: amount > 10000" :disabled="readonly" />
              </el-form-item>
              <el-form-item label="优先级">
                <el-input-number v-model="nodeProperties.priority" :min="1" :max="99" @change="handleNodePropertyChange" :disabled="readonly" controls-position="right" style="width: 100%" />
              </el-form-item>
            </template>

            <!-- 删除按钮 -->
            <div class="panel-actions" v-if="!readonly">
              <el-button type="danger" plain size="small" @click="handleDeleteSelected" style="width: 100%">
                <el-icon><Delete /></el-icon>删除节点
              </el-button>
            </div>
          </el-form>
        </template>

        <!-- 连线属性 -->
        <template v-if="selectionType === 'edge'">
          <div class="panel-title">
            <span>连线属性</span>
            <el-tag type="info" size="small" effect="plain">连线</el-tag>
          </div>
          <el-form label-width="80px" size="default">
            <el-form-item label="连线ID">
              <el-input :model-value="selectedElement.id" disabled size="small" />
            </el-form-item>
            <el-form-item label="连线文字">
              <el-input v-model="edgeProperties.text" @change="handleEdgeTextChange" placeholder="连线上的说明文字" :disabled="readonly" />
            </el-form-item>
            <el-form-item label="起始节点">
              <el-input :model-value="edgeSourceLabel" disabled size="small" />
            </el-form-item>
            <el-form-item label="目标节点">
              <el-input :model-value="edgeTargetLabel" disabled size="small" />
            </el-form-item>
            <el-form-item label="条件表达式">
              <el-input v-model="edgeProperties.condition" type="textarea" :rows="3" @change="handleEdgePropertyChange" placeholder="路由条件，如: approved === true" :disabled="readonly" />
            </el-form-item>
            <!-- 删除按钮 -->
            <div class="panel-actions" v-if="!readonly">
              <el-button type="danger" plain size="small" @click="handleDeleteSelected" style="width: 100%">
                <el-icon><Delete /></el-icon>删除连线
              </el-button>
            </div>
          </el-form>
        </template>
      </div>

      <!-- 无选中时的提示 -->
      <div class="property-panel empty-hint" v-else>
        <div class="panel-title">属性面板</div>
        <div class="empty-content">
          <el-icon :size="32" color="var(--el-text-color-placeholder)"><InfoFilled /></el-icon>
          <p>点击节点或连线<br/>查看和编辑属性</p>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onBeforeUnmount, watch, nextTick } from 'vue'
import LogicFlow, { CircleNode, CircleNodeModel } from '@logicflow/core'
import { MiniMap } from '@logicflow/extension'
import '@logicflow/core/dist/style/index.css'
import '@logicflow/extension/lib/style/index.css'
import {
  ZoomIn, ZoomOut, FullScreen, Back, Right, Delete, Plus,
  VideoPause, VideoPlay, Switch, SuccessFilled, InfoFilled
} from '@element-plus/icons-vue'
import { notificationTemplateApi } from '@/api/system/notificationTemplate'

// 自定义结束节点（继承圆形节点，红色样式）
class EndNodeView extends CircleNode {}
class EndNodeModel extends CircleNodeModel {
  getNodeStyle() {
    const style = super.getNodeStyle()
    style.fill = '#F56C6C'
    style.stroke = '#F56C6C'
    return style
  }
  setAttributes() {
    super.setAttributes()
    this.r = 25
  }
}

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
const selectedElement = ref(null)
const selectionType = ref(null) // 'node' | 'edge'
const nodeProperties = ref({})
const edgeProperties = ref({})
const canUndo = ref(false)
const canRedo = ref(false)

// 节点类型定义
const nodeTypes = [
  { type: 'circle', label: '开始', icon: 'VideoPlay', color: '#67C23A', text: '开始' },
  { type: 'end', label: '结束', icon: 'VideoPause', color: '#F56C6C', text: '结束', isEnd: true },
  { type: 'rect', label: '审批节点', icon: 'SuccessFilled', color: '#409EFF', text: '审批' },
  { type: 'diamond', label: '条件节点', icon: 'Switch', color: '#E6A23C', text: '条件' }
]

// 通知模板选项（从API动态加载）
const notificationTemplates = ref([])

// 加载通知模板
const loadNotificationTemplates = async () => {
  try {
    const response = await notificationTemplateApi.getActiveList()
    if (response.code === 200 && response.data) {
      notificationTemplates.value = response.data.map(t => ({
        key: t.templateKey,
        label: t.templateName,
        businessType: t.bizType
      }))
    }
  } catch (error) {
    console.error('加载通知模板失败:', error)
  }
}

// 角色选项
const roleOptions = [
  { key: 'admin', label: '超级管理员' },
  { key: 'finance_manager', label: '财务经理' },
  { key: 'operation_manager', label: '营运经理' },
  { key: 'recruitment_manager', label: '招商经理' },
  { key: 'property_supervisor', label: '物业主管' },
  { key: 'merchant', label: '商户' }
]

// 检查是否有指定类型的 notifyOther
const hasNotifyOtherType = (type) => {
  if (!nodeProperties.value.notifyOthers || nodeProperties.value.notifyOthers.length === 0) {
    return false
  }
  return nodeProperties.value.notifyOthers.some(other => other.type === type)
}

// 添加通知其他人配置
const addNotifyOther = () => {
  if (!nodeProperties.value.notifyOthers) {
    nodeProperties.value.notifyOthers = []
  }
  nodeProperties.value.notifyOthers.push({
    type: 'INITIATOR',
    templateKey: nodeProperties.value.notificationTemplateKey || '',
    params: {}
  })
  handleNodePropertyChange()
}

// 移除通知其他人配置
const removeNotifyOther = (index) => {
  if (nodeProperties.value.notifyOthers) {
    nodeProperties.value.notifyOthers.splice(index, 1)
    handleNodePropertyChange()
  }
}

// 通知启用状态变更
const handleNotificationEnabledChange = () => {
  if (!nodeProperties.value.notificationEnabled) {
    // 禁用时清空通知配置
    nodeProperties.value.notifyAssignee = false
    nodeProperties.value.notificationTemplateKey = ''
    nodeProperties.value.notifyOthers = []
    nodeProperties.value.notificationChannels = []
  } else {
    // 启用时设置默认值
    nodeProperties.value.notifyAssignee = true
    if (!nodeProperties.value.notificationChannels || nodeProperties.value.notificationChannels.length === 0) {
      nodeProperties.value.notificationChannels = ['IN_APP']
    }
  }
  handleNodePropertyChange()
}

// 计算属性
const isTaskNode = computed(() => {
  if (!selectedElement.value || selectionType.value !== 'node') return false
  return selectedElement.value.properties?.nodeType === 'TASK' || selectedElement.value.type === 'rect'
})

const isConditionNode = computed(() => {
  if (!selectedElement.value || selectionType.value !== 'node') return false
  return selectedElement.value.properties?.nodeType === 'CONDITION' || selectedElement.value.type === 'diamond'
})

const nodeTypeTag = computed(() => {
  if (!selectedElement.value || selectionType.value !== 'node') return { label: '-', type: 'info' }
  const nodeType = selectedElement.value.properties?.nodeType || ''
  const typeMap = {
    'START': { label: '开始', type: 'success' },
    'END': { label: '结束', type: 'danger' },
    'TASK': { label: '审批', type: 'primary' },
    'CONDITION': { label: '条件', type: 'warning' }
  }
  // 兜底：按图形类型推断
  if (!typeMap[nodeType]) {
    const shapeMap = {
      'circle': { label: '开始', type: 'success' },
      'end': { label: '结束', type: 'danger' },
      'rect': { label: '审批', type: 'primary' },
      'diamond': { label: '条件', type: 'warning' }
    }
    return shapeMap[selectedElement.value.type] || { label: '节点', type: 'info' }
  }
  return typeMap[nodeType]
})

const edgeSourceLabel = computed(() => {
  if (!selectedElement.value || selectionType.value !== 'edge' || !lf) return '-'
  const sourceId = selectedElement.value.sourceNodeId
  try {
    const model = lf.getNodeModelById(sourceId)
    return model?.text?.value || model?.properties?.name || sourceId
  } catch (e) {
    return sourceId || '-'
  }
})

const edgeTargetLabel = computed(() => {
  if (!selectedElement.value || selectionType.value !== 'edge' || !lf) return '-'
  const targetId = selectedElement.value.targetNodeId
  try {
    const model = lf.getNodeModelById(targetId)
    return model?.text?.value || model?.properties?.name || targetId
  } catch (e) {
    return targetId || '-'
  }
})

// 读取 CSS 变量值
const getCSSVar = (name) => {
  return getComputedStyle(document.documentElement).getPropertyValue(name).trim()
}

// 获取主题感知的画布样式
const getThemeStyles = () => ({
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
})

const getThemeConfig = () => ({
  polyline: {
    stroke: getCSSVar('--text-secondary') || '#999',
    strokeWidth: 2,
    outlineColor: getCSSVar('--primary') || '#88f'
  },
  arrow: {
    offset: 4,
    verticalLength: 3
  },
  nodeText: {
    color: '#fff',
    fontSize: 14,
    background: {
      fill: 'transparent'
    }
  },
  edgeText: {
    color: getCSSVar('--text-primary') || '#333',
    fontSize: 12,
    background: {
      fill: getCSSVar('--bg-section') || '#f5f7fa'
    }
  },
  grid: {
    size: 10,
    visible: true,
    type: 'dot',
    config: {
      color: getCSSVar('--border-light') || '#edf2f7'
    }
  }
})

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
    plugins: [MiniMap],
    edgeTextDraggable: true,
    nodeTextDraggable: true,
    isSilentMode: props.readonly,
    style: getThemeStyles()
  })

  // 注册自定义结束节点类型
  lf.register({
    type: 'end',
    view: EndNodeView,
    model: EndNodeModel
  })

  // 设置默认边样式
  lf.setDefaultEdgeType('polyline')
  lf.setTheme(getThemeConfig())

  // 监听节点选中事件
  lf.on('node:click', ({ data }) => {
    selectedElement.value = data
    selectionType.value = 'node'
    nodeProperties.value = { ...data.properties }
  })

  // 监听连线选中事件
  lf.on('edge:click', ({ data }) => {
    selectedElement.value = data
    selectionType.value = 'edge'
    edgeProperties.value = {
      text: data.text?.value || '',
      condition: data.properties?.condition || ''
    }
  })

  // 监听画布点击（取消选中）
  lf.on('blank:click', () => {
    clearSelection()
  })

  // 监听节点/边删除后清空选中
  lf.on('node:delete', () => {
    clearSelection()
  })
  lf.on('edge:delete', () => {
    clearSelection()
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

const clearSelection = () => {
  selectedElement.value = null
  selectionType.value = null
  nodeProperties.value = {}
  edgeProperties.value = {}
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

// 删除选中的元素
const handleDeleteSelected = () => {
  if (!lf || !selectedElement.value || props.readonly) return
  const id = selectedElement.value.id
  if (selectionType.value === 'node') {
    lf.deleteNode(id)
  } else if (selectionType.value === 'edge') {
    lf.deleteEdge(id)
  }
  clearSelection()
}

// 节点属性变更
const handleNodePropertyChange = () => {
  if (selectedElement.value && lf && selectionType.value === 'node') {
    lf.setProperties(selectedElement.value.id, nodeProperties.value)
    // 更新节点文本
    if (nodeProperties.value.name) {
      lf.updateText(selectedElement.value.id, nodeProperties.value.name)
    }
  }
}

// 连线文字变更
const handleEdgeTextChange = () => {
  if (selectedElement.value && lf && selectionType.value === 'edge') {
    lf.updateText(selectedElement.value.id, edgeProperties.value.text || '')
  }
}

// 连线属性变更
const handleEdgePropertyChange = () => {
  if (selectedElement.value && lf && selectionType.value === 'edge') {
    lf.setProperties(selectedElement.value.id, {
      condition: edgeProperties.value.condition
    })
  }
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

// 监听readonly变化，动态更新LogicFlow编辑模式
watch(() => props.readonly, (newVal) => {
  if (!lf) return
  lf.updateEditConfig({
    isSilentMode: newVal
  })
  // 切换模式时清空选中状态
  clearSelection()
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

// 监听通知模板选择，自动设置默认渠道
watch(() => nodeProperties.value.notificationTemplateKey, (newVal) => {
  if (newVal && (!nodeProperties.value.notificationChannels || nodeProperties.value.notificationChannels.length === 0)) {
    nodeProperties.value.notificationChannels = ['IN_APP']
  }
  if (!newVal) {
    nodeProperties.value.notificationChannels = []
    nodeProperties.value.notifyOthers = []
    nodeProperties.value.notificationRoleKeys = []
    nodeProperties.value.notificationUserIds = ''
  }
})

// 监听主题变化，动态更新画布样式
let themeObserver = null
const setupThemeObserver = () => {
  themeObserver = new MutationObserver(() => {
    if (!lf) return
    lf.setTheme(getThemeConfig())
  })
  themeObserver.observe(document.documentElement, {
    attributes: true,
    attributeFilter: ['class']
  })
}

onMounted(() => {
  // 加载通知模板
  loadNotificationTemplates()
  nextTick(() => {
    initLogicFlow()
    setupThemeObserver()
  })
})

onBeforeUnmount(() => {
  if (themeObserver) {
    themeObserver.disconnect()
    themeObserver = null
  }
  if (lf) {
    try {
      if (typeof lf.destroy === 'function') {
        lf.destroy()
      } else if (typeof lf.clear === 'function') {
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
  border: 1px solid var(--border-base);
  border-radius: 4px;
  background: var(--bg-card);
}

.designer-toolbar {
  display: flex;
  align-items: center;
  padding: 8px 12px;
  border-bottom: 1px solid var(--border-base);
  background: var(--bg-muted);
}

.designer-container {
  display: flex;
  flex: 1;
  overflow: hidden;
}

.node-panel {
  width: 160px;
  border-right: 1px solid var(--border-base);
  background: var(--bg-muted);
  overflow-y: auto;
}

.panel-title {
  padding: 12px;
  font-weight: 600;
  font-size: 14px;
  border-bottom: 1px solid var(--border-base);
  color: var(--text-primary);
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
}

.node-list {
  padding: 12px;
}

.node-item {
  display: flex;
  align-items: center;
  padding: 8px;
  margin-bottom: 8px;
  border: 1px solid var(--border-base);
  border-radius: 4px;
  cursor: grab;
  transition: all 0.2s;
}

.node-item:hover {
  border-color: var(--primary);
  background: var(--bg-info-light);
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
  color: var(--text-regular);
}

.designer-canvas {
  flex: 1;
  background: var(--bg-section);
}

/* LogicFlow 画布背景跟随主题（覆盖 .lf-graph 的 #ffffff） */
.designer-canvas :deep(.lf-graph) {
  background: var(--bg-section);
}

/* 连线文字颜色跟随主题 */
.designer-canvas :deep(.lf-edge text) {
  fill: var(--text-primary);
}

/* 网格点颜色跟随主题 */
.designer-canvas :deep(.lf-grid) {
  stroke: var(--border-light);
}

.property-panel {
  width: 280px;
  border-left: 1px solid var(--border-base);
  background: var(--bg-muted);
  overflow-y: auto;
}

.property-panel :deep(.el-form) {
  padding: 12px;
}

.property-panel :deep(.el-form-item) {
  margin-bottom: 14px;
}

.property-panel :deep(.el-form-item__label) {
  font-size: 13px;
}

.property-panel :deep(.el-input__inner),
.property-panel :deep(.el-textarea__inner),
.property-panel :deep(.el-select .el-input__inner) {
  font-size: 13px;
}

.property-panel :deep(.el-input.is-disabled .el-input__inner) {
  font-size: 13px;
}

.property-panel :deep(.el-divider--horizontal) {
  margin: 16px 0 12px;
}

.property-panel :deep(.el-divider__text) {
  font-size: 12px;
  color: var(--el-text-color-secondary);
  padding: 0 8px;
}

.panel-actions {
  margin-top: 20px;
  padding-top: 12px;
  border-top: 1px solid var(--border-base);
}

.empty-hint .empty-content {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 40px 20px;
  text-align: center;
}

.empty-hint .empty-content p {
  margin-top: 12px;
  font-size: 13px;
  color: var(--el-text-color-placeholder);
  line-height: 1.6;
}

.form-item-tip {
  font-size: 12px;
  color: var(--el-text-color-secondary);
  margin-top: 4px;
  line-height: 1.4;
}

.notify-others-config {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.notify-other-item {
  display: flex;
  align-items: center;
  gap: 8px;
}

.notify-other-item .el-select {
  flex-shrink: 0;
}
</style>
