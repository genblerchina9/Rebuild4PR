<template>
  <div class="data-table-container">
    <PureTableBar
      title="租赁合同列表"
      :columns="columns"
      @refresh="handleRefresh"
    >
      <template #buttons>
        <PermissionButton
          menu-path="/my-page/lease-contract"
          button-key="add"
          type="primary"
          :icon="useRenderIcon('ep:plus')"
          @click="handleAdd"
        >
          新增合同
        </PermissionButton>
        <PermissionButton
          menu-path="/my-page/lease-contract"
          button-key="export"
          type="success"
          :icon="useRenderIcon('ep:download')"
          @click="handleExport"
        >
          导出数据
        </PermissionButton>
      </template>
      
      <template v-slot="{ size, dynamicColumns }">
        <div
          v-if="selectedNum > 0"
          class="bg-[var(--el-fill-color-light)] w-full h-[46px] mb-2 pl-4 flex items-center"
        >
          <div class="flex-auto">
            <span
              style="font-size: var(--el-font-size-base)"
              class="text-[rgba(42,46,54,0.5)] dark:text-[rgba(220,220,242,0.5)]"
            >
              已选 {{ selectedNum }} 项
            </span>
            <el-button type="primary" text @click="onSelectionCancel">
              取消选择
            </el-button>
          </div>
          <el-popconfirm title="是否确认批量删除?" @confirm="onBatchDelete">
            <template #reference>
              <el-button type="danger" text class="mr-1!"> 批量删除 </el-button>
            </template>
          </el-popconfirm>
        </div>
        
        <pure-table
          ref="tableRef"
          row-key="CONT_NO"
          align-whole="center"
          table-layout="auto"
          :loading="loading"
          :size="size"
          adaptive
          :adaptiveConfig="{ offsetBottom: 108 }"
          :data="tableData"
          :columns="dynamicColumns"
          :pagination="pagination"
          :header-cell-style="{
            background: 'var(--el-fill-color-light)',
            color: 'var(--el-text-color-primary)'
          }"
          @selection-change="handleSelectionChange"
          @page-size-change="handleSizeChange"
          @page-current-change="handleCurrentChange"
          @row-click="handleRowClick"
        />
      </template>
    </PureTableBar>
  </div>
</template>

<script setup>
import { h, ref, computed } from 'vue'
import { ElButton, ElMessage, ElMessageBox, ElTag } from 'element-plus'
import { useRenderIcon } from "@/components/ReIcon/src/hooks"
import PermissionButton from '@/components/PermissionButton/index.vue'
import { PureTableBar } from "@/components/RePureTableBar"
import dayjs from "dayjs"

const props = defineProps({
  tableData: {
    type: Array,
    default: () => []
  },
  loading: {
    type: Boolean,
    default: false
  },
  total: {
    type: Number,
    default: 0
  },
  currentPage: {
    type: Number,
    default: 1
  },
  pageSize: {
    type: Number,
    default: 20
  }
})

const emit = defineEmits([
  'row-click',
  'view',
  'edit',
  'modify',
  'renewal',
  'delete',
  'page-change',
  'size-change',
  'add',
  'refresh'
])

const tableRef = ref()
const selectedNum = ref(0)

// 分页配置
const pagination = computed(() => ({
  total: props.total,
  pageSize: props.pageSize,
  currentPage: props.currentPage,
  background: true
}))

// 表格列配置
const columns = [
  {
    label: "勾选列",
    type: "selection",
    fixed: "left",
    reserveSelection: true
  },
  {
    label: "合同号",
    prop: "CONT_NO",
    minWidth: 100,
    fixed: "left"
  },
  {
    label: "商户", 
    prop: "SUPPLIER_NAME",
    minWidth: 120,
    showOverflowTooltip: true,
    cellRenderer: ({ row }) => {
      return h('div', { 
        style: 'white-space: normal; word-break: break-all; line-height: 1.2; max-width: 120px; overflow: hidden; text-overflow: ellipsis;',
        title: row.SUPPLIER_NAME
      }, row.SUPPLIER_NAME)
    },
    fixed: "left"
  },
  {
    label: "项目",
    prop: "CHANNEL_NAME",
    minWidth: 70,
    showOverflowTooltip: true,
    fixed: "left"
  },
  {
    label: "采购部门",
    prop: "OU_NAME",
    minWidth: 90,
    showOverflowTooltip: true
  },
  {
    label: "销售部门", 
    prop: "OU_NAME_SELL",
    minWidth: 100,
    showOverflowTooltip: true
  },
  {
    label: "合同开始",
    prop: "CONT_START",
    minWidth: 100,
    formatter: ({ CONT_START }) => 
      CONT_START ? dayjs(CONT_START).format("YYYY-MM-DD") : '-',
    fixed: "left"
  },
  {
    label: "合同结束", 
    prop: "CONT_END",
    minWidth: 100,
    formatter: ({ CONT_END }) =>
      CONT_END ? dayjs(CONT_END).format("YYYY-MM-DD") : '-',
    fixed: "left"
  },
  {
    label: "租赁面积",
    prop: "OPERATING_AREA", 
    width: 80,
    align: "right",
    formatter: ({ OPERATING_AREA }) => 
      OPERATING_AREA ? `${parseFloat(OPERATING_AREA || 0).toFixed(2)}㎡` : '-'
  },
  {
    label: "状态",
    prop: "STATUS_NAME",
    minWidth: 80,
    cellRenderer: ({ row }) => {
      // 根据状态值获取对应的类型
      const getStatusType = (status) => {
        const statusTypeMap = {
          0: 'info',    // 未审核
          1: 'warning', // 待启动
          2: 'success', // 试销
          3: 'success', // 正常
          4: 'danger',  // 到期
          5: 'danger',  // 终止
          6: 'danger',  // 清退
          7: 'warning'  // 审批中
        }
        return statusTypeMap[status] || 'info'
      }
      
      // 使用状态值获取类型
      const statusType = getStatusType(row.STATUS)
      
      return h(ElTag, {
        type: statusType,
        size: 'small'
      }, () => row.STATUS_NAME)
    }
  },
  {
    label: "操作",
    fixed: "right",
    width: 300,
    slot: "operation",
    cellRenderer: ({ row }) => h('div', { 
      class: 'operation-buttons',
      style: 'display: flex; flex-wrap: nowrap; gap: 4px; align-items: center; justify-content: flex-start; min-width: 280px;'
    }, [
      h(PermissionButton, {
        menuPath: '/my-page/lease-contract',
        buttonKey: 'view',
        size: 'small',
        type: 'primary',
        link: true,
        icon: useRenderIcon('ep:view'),
        onClick: () => handleView(row)
      }, { default: () => '查看' }),
      h(PermissionButton, {
        menuPath: '/my-page/lease-contract',
        buttonKey: 'edit',
        size: 'small',
        link: true,
        onClick: () => handleEdit(row)
      }, { default: () => '修改' }),
      h(PermissionButton, {
        menuPath: '/my-page/lease-contract',
        buttonKey: 'modify',
        size: 'small',
        type: 'warning',
        link: true,
        onClick: () => handleModify(row),
        disabled: row.STATUS >= 1
      }, { default: () => '变更' }),
      h(PermissionButton, {
        menuPath: '/my-page/lease-contract',
        buttonKey: 'renewal',
        size: 'small',
        type: 'success',
        link: true,
        onClick: () => handleRenewal(row),
        disabled: row.STATUS !== 3
      }, { default: () => '续签' }),
      h(PermissionButton, {
        menuPath: '/my-page/lease-contract',
        buttonKey: 'delete',
        size: 'small',
        type: 'danger',
        link: true,
        onClick: () => handleDelete(row),
        disabled: row.STATUS >= 1
      }, { default: () => '删除' })
    ])
  }
]

// 事件处理
const handleRowClick = (row) => {
  emit('row-click', row)
}

const handleView = (row) => {
  emit('view', row)
}

const handleEdit = (row) => {
  emit('edit', row)
}

const handleModify = (row) => {
  emit('modify', row)
}

const handleRenewal = (row) => {
  emit('renewal', row)
}

const handleDelete = (row) => {
  ElMessageBox.confirm(
    `确定要删除合同号为 ${row.CONT_NO} 的记录吗？`,
    '确认删除',
    {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning',
    }
  ).then(() => {
    emit('delete', row)
  }).catch(() => {
    // 用户取消删除
  })
}

const handleCurrentChange = (page) => {
  emit('page-change', page)
}

const handleSizeChange = (size) => {
  emit('size-change', size)
}

const handleAdd = () => {
  emit('add')
}

const handleRefresh = () => {
  emit('refresh')
}

const handleExport = () => {
  ElMessage.info('导出功能开发中')
}

// 选择相关
const handleSelectionChange = (val) => {
  selectedNum.value = val.length
  // 重置表格高度
  tableRef.value?.setAdaptive()
}

const onSelectionCancel = () => {
  selectedNum.value = 0
  // 用于多选表格，清空用户的选择
  tableRef.value?.getTableRef().clearSelection()
}

const onBatchDelete = () => {
  // 返回当前选中的行
  const curSelected = tableRef.value?.getTableRef().getSelectionRows()
  if (curSelected && curSelected.length > 0) {
    const contractNos = curSelected.map(item => item.CONT_NO).join('、')
    ElMessage.success(`已删除合同号为 ${contractNos} 的数据`)
    tableRef.value?.getTableRef().clearSelection()
    emit('refresh')
  }
}
</script>

<style lang="scss" scoped>
.data-table-container {
  .operation-buttons {
    display: flex;
    gap: 4px;
    flex-wrap: wrap;
    
    .el-button {
      padding: 2px 4px;
      font-size: 12px;
      margin: 0;
    }
  }
}

/* Tailwind CSS 类名样式 */
.bg-\[var\(--el-fill-color-light\)\] {
  background-color: var(--el-fill-color-light);
}

.w-full {
  width: 100%;
}

.h-\[46px\] {
  height: 46px;
}

.mb-2 {
  margin-bottom: 0.5rem;
}

.pl-4 {
  padding-left: 1rem;
}

.flex {
  display: flex;
}

.items-center {
  align-items: center;
}

.flex-auto {
  flex: 1 1 auto;
}

.text-\[rgba\(42\,46\,54\,0\.5\)\] {
  color: rgba(42, 46, 54, 0.5);
}

.dark\:text-\[rgba\(220\,220\,242\,0\.5\)\] {
  @media (prefers-color-scheme: dark) {
    color: rgba(220, 220, 242, 0.5);
  }
}

.mr-1\! {
  margin-right: 0.25rem !important;
}
</style> 