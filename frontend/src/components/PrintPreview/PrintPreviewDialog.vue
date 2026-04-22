<template>
  <el-dialog
    v-model="dialogVisible"
    :title="title"
    fullscreen
    :close-on-click-modal="false"
    destroy-on-close
    class="print-preview-dialog"
    append-to-body
  >
    <template #header>
      <div class="print-preview-toolbar no-print">
        <span class="toolbar-title">{{ title }}</span>
        <div class="toolbar-actions">
          <el-button type="primary" @click="handlePrint">
            <Printer :size="16" style="margin-right: 4px" />
            打印
          </el-button>
        </div>
      </div>
    </template>

    <div class="print-preview-body">
      <div id="printPreviewArea">
        <slot />
      </div>
    </div>
  </el-dialog>
</template>

<script setup>
import { computed } from 'vue'
import { triggerPrint } from './composables/usePrint'

const props = defineProps({
  visible: { type: Boolean, default: false },
  title: { type: String, default: '打印预览' }
})

const emit = defineEmits(['update:visible'])

const dialogVisible = computed({
  get: () => props.visible,
  set: (val) => emit('update:visible', val)
})

function handlePrint() {
  triggerPrint('#printPreviewArea', props.title)
}
</script>

<style lang="scss">
// 覆盖 element-plus-fixes.css 中的全局 flex 居中，确保全屏 dialog 填满视口
.el-overlay:has(.print-preview-dialog) {
  .el-overlay-dialog {
    display: block !important;
    align-items: unset !important;
    justify-content: unset !important;
  }
}

.print-preview-dialog {
  // 覆盖全局 border-radius / margin，全屏无需圆角
  &.el-dialog {
    margin: 0 !important;
    border-radius: 0 !important;
    position: fixed !important;
    top: 0 !important;
    left: 0 !important;
    width: 100vw !important;
    height: 100vh !important;
    z-index: 9999 !important;
  }

  .el-dialog__header {
    margin: 0;
    padding: 0;
    border-bottom: 1px solid var(--border-base);
  }

  .el-dialog__body {
    padding: 0;
    background-color: #e8e8e8;
    height: calc(100vh - 56px);
    overflow-y: auto;
  }

  // 暗色模式下预览背景同样为灰色
  html.dark & {
    .el-dialog__body {
      background-color: #333;
    }
  }
}

.print-preview-toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 12px 20px;

  .toolbar-title {
    font-size: 16px;
    font-weight: 600;
  }

  .toolbar-actions {
    display: flex;
    gap: 8px;
    margin-right: 32px; // 给 dialog 关闭按钮(×)留出空间
  }
}

.print-preview-body {
  padding: 24px;
  display: flex;
  flex-direction: column;
  align-items: center;
}

// ============================================
// 暗色模式打印内容强制黑字
// 打印预览区所有内容必须在白色纸张上显示深色文字
// ============================================
.print-preview-body {
  // 覆盖 hiprint 模板渲染内容
  .hiprint-printPaper {
    background: #fff !important;
    color: #000 !important;

    *,
    *::before,
    *::after {
      color: #000 !important;
      border-color: #000 !important;
    }

    table {
      border-color: #000 !important;

      th,
      td {
        border-color: #000 !important;
        color: #000 !important;
      }

      th {
        background-color: #f0f0f0 !important;
      }
    }
  }

  // 覆盖默认模板(.print-page)内容
  .print-page {
    *,
    *::before,
    *::after {
      color: #000 !important;
      border-color: #000 !important;
    }
  }
}
</style>
