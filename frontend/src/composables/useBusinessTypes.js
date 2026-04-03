import { ref, computed } from 'vue'
import { listBusinessTypes } from '@/api/workflow/businessType'
import { useI18n } from 'vue-i18n'

/**
 * 缓存：避免多个页面重复请求
 */
let cachedTypes = null
let cachePromise = null

function fetchTypes() {
  if (cachePromise) return cachePromise
  cachePromise = listBusinessTypes()
    .then(res => {
      cachedTypes = res.data || []
      return cachedTypes
    })
    .catch(() => {
      cachePromise = null
      return []
    })
  return cachePromise
}

/**
 * 工作流业务类型 composable
 *
 * 从后端字典表动态获取业务类型列表，替代前端硬编码的 typeMap。
 * 支持中英文自动切换、分组展示。
 */
export function useBusinessTypes() {
  const types = ref([])
  const loaded = ref(false)
  const { locale } = useI18n()

  const load = async () => {
    if (cachedTypes) {
      types.value = cachedTypes
      loaded.value = true
      return
    }
    const data = await fetchTypes()
    types.value = data
    loaded.value = true
  }

  // 立即加载
  load()

  /**
   * 根据 typeCode 获取显示名称（自动按当前语言选择）
   */
  const getTypeName = (code) => {
    if (!code) return '-'
    const item = types.value.find(t => t.typeCode === code)
    if (!item) return code
    if (locale.value === 'en' || locale.value === 'en-US') {
      return item.typeNameEn || item.typeName
    }
    return item.typeName
  }

  /**
   * 顶级类型（无 parentCode 的）
   */
  const topLevelTypes = computed(() => {
    return types.value.filter(t => !t.parentCode)
  })

  /**
   * 获取某个父级下的子类型
   */
  const getChildTypes = (parentCode) => {
    return types.value.filter(t => t.parentCode === parentCode)
  }

  /**
   * 构建分组结构，用于 el-option-group 渲染
   * 返回: [{ label, children: [{ typeCode, typeName }] }, ...]
   */
  const groupedTypes = computed(() => {
    const groups = []
    const isEn = locale.value === 'en' || locale.value === 'en-US'

    for (const top of topLevelTypes.value) {
      const children = getChildTypes(top.typeCode)
      if (children.length > 0) {
        // 有子类型 → 作为分组
        // 父类型仅用于回调路由回退，不应作为可选项，只展示子类型
        const groupItems = children.map(t => ({
          typeCode: t.typeCode,
          label: isEn ? (t.typeNameEn || t.typeName) : t.typeName
        }))
        groups.push({
          label: isEn ? (top.typeNameEn || top.typeName) : top.typeName,
          children: groupItems
        })
      } else {
        // 无子类型 → 独立选项（包在一个单项组中）
        groups.push({
          label: null,
          children: [{
            typeCode: top.typeCode,
            label: isEn ? (top.typeNameEn || top.typeName) : top.typeName
          }]
        })
      }
    }
    return groups
  })

  /**
   * 强制刷新缓存
   */
  const refresh = () => {
    cachedTypes = null
    cachePromise = null
    return load()
  }

  return { types, loaded, getTypeName, groupedTypes, topLevelTypes, getChildTypes, refresh }
}
