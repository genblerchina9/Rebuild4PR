/**
 * 加载自定义打印模板的 composable
 * 检查某业务类型是否有自定义模板，有则返回模板JSON，无则返回null（回退静态模板）
 */
import { ref } from 'vue'
import { getDefaultTemplate } from '@/api/system/printTemplate'
import { getDataMapper } from '../dataMappers'

/**
 * @param {string} templateKey - 业务类型 key (CONTRACT/BILL/MONTHLY_FEE/RENOVATION_NOTICE/COLLECTION_NOTICE)
 */
export function usePrintTemplate(templateKey) {
  var customTemplate = ref(null)
  var templateLoading = ref(false)
  var hasCustomTemplate = ref(false)

  /**
   * 加载默认自定义模板
   */
  async function loadCustomTemplate() {
    templateLoading.value = true
    try {
      var res = await getDefaultTemplate(templateKey)
      if (res.data && res.data.templateJson) {
        customTemplate.value = res.data.templateJson
        hasCustomTemplate.value = true
      } else {
        customTemplate.value = null
        hasCustomTemplate.value = false
      }
    } catch (e) {
      // 无自定义模板，静默回退
      customTemplate.value = null
      hasCustomTemplate.value = false
    } finally {
      templateLoading.value = false
    }
  }

  /**
   * 将业务数据映射为 hiprint 所需格式
   * @param  {...any} args - 业务数据参数（与各 mapper 签名一致）
   * @returns {Object|null} 映射后的扁平数据
   */
  function mapData() {
    var mapper = getDataMapper(templateKey)
    if (!mapper) return null
    return mapper.apply(null, arguments)
  }

  return {
    customTemplate: customTemplate,
    templateLoading: templateLoading,
    hasCustomTemplate: hasCustomTemplate,
    loadCustomTemplate: loadCustomTemplate,
    mapData: mapData,
  }
}
