<template>
  <div class="hiprint-renderer" v-loading="rendering">
    <div ref="renderContainer" class="hiprint-render-content"></div>
  </div>
</template>

<script setup>
/**
 * HiprintRenderer - 动态模板渲染组件
 * 根据 hiprint JSON 模板 + 业务数据，渲染打印内容
 *
 * Props:
 *   templateJson {String} - hiprint 模板 JSON 字符串
 *   printData {Object} - 已映射的扁平业务数据
 */
import { ref, watch, onMounted, nextTick } from 'vue'

var props = defineProps({
  templateJson: { type: String, required: true },
  printData: { type: Object, default: function () { return {} } },
})

var renderContainer = ref(null)
var rendering = ref(false)

async function renderTemplate() {
  if (!props.templateJson || !renderContainer.value) return

  rendering.value = true
  try {
    // Lazy load jQuery + hiprint only when rendering
    var jQuery = (await import('jquery')).default
    if (!window.jQuery) {
      window.jQuery = window.$ = jQuery
    }

    var hiprintModule = await import('vue-plugin-hiprint')
    var hiprint = hiprintModule.hiprint

    // Disable auto-connect to local print client
    window.autoConnect = false

    // Parse template JSON
    var jsonData = typeof props.templateJson === 'string'
      ? JSON.parse(props.templateJson)
      : props.templateJson

    // Create template instance
    var template = new hiprint.PrintTemplate({ template: jsonData })

    // Clear container and render
    renderContainer.value.innerHTML = ''

    // Use getHtml to render the template with data
    var html = template.getHtml(props.printData || {})
    if (html && html.length) {
      for (var i = 0; i < html.length; i++) {
        renderContainer.value.appendChild(html[i])
      }
    }
  } catch (e) {
    console.error('HiprintRenderer render error:', e)
    renderContainer.value.innerHTML = '<div style="color:#f56c6c;padding:20px;">模板渲染失败: ' + (e.message || '') + '</div>'
  } finally {
    rendering.value = false
  }
}

watch(function () { return props.templateJson }, function () {
  nextTick(renderTemplate)
})

watch(function () { return props.printData }, function () {
  nextTick(renderTemplate)
}, { deep: true })

onMounted(function () {
  nextTick(renderTemplate)
})
</script>

<style lang="scss" scoped>
.hiprint-renderer {
  min-height: 200px;

  .hiprint-render-content {
    // Match print page styles
    :deep(.hiprint-printPaper) {
      background: #fff;
      margin: 0 auto;
    }

    :deep(.hiprint-printPanel) {
      position: relative;
    }
  }
}
</style>
