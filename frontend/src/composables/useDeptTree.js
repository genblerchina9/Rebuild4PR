import { ref } from 'vue'
import { getDeptTree } from '@/api/dept'

/**
 * 统一的部门树加载 composable
 * - 自动加载部门树并转换为 el-tree-select / el-select 兼容格式
 * - label 格式：编码 + 名称（如 "010704 采购部"）
 * - 同时提供树形数据（treeData）和平铺数据（flatList），适用于不同场景
 */
export function useDeptTree() {
  const treeData = ref([])
  const flatList = ref([])

  const walk = (nodes) => {
    const result = []
    for (const n of nodes) {
      const label = (n.deptCode ? n.deptCode + ' ' : '') + (n.deptName || '')
      const node = {
        id: n.id,
        label,
        deptCode: n.deptCode,
        deptName: n.deptName,
        children: []
      }
      flatList.value.push({ id: n.id, label, deptCode: n.deptCode, deptName: n.deptName })
      if (n.children && n.children.length) {
        node.children = walk(n.children)
      }
      result.push(node)
    }
    return result
  }

  const load = async (orgId) => {
    try {
      const res = await getDeptTree(orgId)
      const data = (res.code === 200 ? res.data : res) || []
      flatList.value = []
      treeData.value = walk(data)
    } catch (e) {
      console.error('加载部门树失败', e)
    }
  }

  return { treeData, flatList, load }
}
