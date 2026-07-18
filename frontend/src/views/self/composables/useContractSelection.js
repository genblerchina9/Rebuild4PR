import { ref } from 'vue'
import { getPurchaseContractDetail } from '@/api/self/index'

/**
 * 解析可能是 JSON 数组字符串的值
 * 后端 deptIds / shopIds 等字段存储为 JSON 数组字符串
 */
const parseJsonArray = (val) => {
  if (Array.isArray(val)) return val
  if (typeof val === 'string' && val.startsWith('[')) {
    try { return JSON.parse(val) } catch { return val ? [val] : [] }
  }
  return val ? [val] : []
}

/**
 * 合同选择公共逻辑
 * 用于采购订单、采购入库、采购退货三个页面
 *
 * 用法：
 *   const { contractOptions, setContractOptions, onContractChange, ... } = useContractSelection()
 *   // 外部加载合同列表后设置
 *   setContractOptions(contractList)
 *   // 合同下拉变更时调用
 *   const result = await onContractChange(contractId, { allDepts, allShops })
 */
export function useContractSelection() {
  // ==================== 合同下拉选项 ====================
  const contractOptions = ref([])

  /**
   * 由外部传入已加载的合同列表
   * @param {Array} list - 合同列表，每项需包含 id, contractNo 等
   */
  const setContractOptions = (list) => {
    contractOptions.value = list
  }

  // ==================== 合同详情 & 自动带出 ====================
  const selectedContract = ref(null)
  const contractItems = ref([])
  const supplierLocked = ref({ id: null, name: '' })
  const deptOptions = ref([])
  const shopOptions = ref([])

  /**
   * 扁平化部门树，提取 id + deptName
   * @param {Array} tree - 部门树形结构
   * @returns {Array} [{ id, deptName }]
   */
  const flattenDeptTree = (tree) => {
    const result = []
    const walk = (nodes) => {
      if (!nodes) return
      for (const node of nodes) {
        result.push({ id: node.id, deptName: node.deptName })
        if (node.children) walk(node.children)
      }
    }
    walk(tree)
    return result
  }

  /**
   * 重置所有合同相关数据
   */
  const resetContractData = () => {
    selectedContract.value = null
    contractItems.value = []
    supplierLocked.value = { id: null, name: '' }
    deptOptions.value = []
    shopOptions.value = []
  }

  /**
   * 合同变更回调 — 加载合同详情并带出供应商、部门、门店、商品
   *
   * @param {String|Number} contractId - 选中的合同ID
   * @param {Object} [options={}] - 可选配置
   * @param {Array} [options.allDepts] - 部门树（外部预加载）
   * @param {Array} [options.allShops] - 门店列表（外部预加载，通常是 warehouseOptions 中 shopId 不为空的）
   * @returns {Promise<Object|null>} 带出信息对象，合同ID为空时返回 null
   */
  const onContractChange = async (contractId, options = {}) => {
    if (!contractId) {
      resetContractData()
      return null
    }

    try {
      const res = await getPurchaseContractDetail(contractId)
      const contract = res.data || res
      selectedContract.value = contract

      // 1. 供应商锁定
      supplierLocked.value = {
        id: contract.supplierId,
        name: contract.supplierName
      }

      // 2. 采购部门 — 从合同 deptIds（JSON 数组字符串）解析
      deptOptions.value = []
      if (contract.deptIds && options.allDepts) {
        const deptIdList = parseJsonArray(contract.deptIds)
        if (deptIdList.length) {
          const flatDepts = flattenDeptTree(options.allDepts)
          deptOptions.value = flatDepts.filter(d =>
            deptIdList.some(id => String(id) === String(d.id))
          )
        }
      }

      // 3. 门店 — 从合同 shopIds（JSON 数组字符串）解析，匹配 asset_shop 的 id
      shopOptions.value = []
      if (contract.shopIds && options.allShops) {
        const shopIdList = parseJsonArray(contract.shopIds)
        if (shopIdList.length) {
          shopOptions.value = options.allShops.filter(s =>
            shopIdList.some(id => String(id) === String(s.id))
          )
        }
      }

      // 4. 合同商品
      contractItems.value = contract.items || []

      return {
        supplierId: contract.supplierId,
        supplierName: contract.supplierName,
        deptOptions: deptOptions.value,
        shopOptions: shopOptions.value,
        contractItems: contractItems.value,
        deptId: deptOptions.value.length === 1 ? deptOptions.value[0].id : null,
        shopId: shopOptions.value.length === 1 ? shopOptions.value[0].id : null,
        orgId: contract.orgId
      }
    } catch (e) {
      console.error('加载合同详情失败', e)
      return null
    }
  }

  return {
    contractOptions,
    setContractOptions,
    selectedContract,
    contractItems,
    supplierLocked,
    deptOptions,
    shopOptions,
    onContractChange,
    resetContractData,
    flattenDeptTree
  }
}
