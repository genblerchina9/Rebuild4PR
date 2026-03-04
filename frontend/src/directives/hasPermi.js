/**
 * 权限指令
 * 用法: v-hasPermi="'system:user:add'" 或 v-hasPermi="['system:user:add', 'system:user:edit']"
 */
import { useUserStore } from '@/stores/user'

/**
 * 权限检查函数（用于 v-if 场景，如 el-dropdown-item 等组件上不能用指令时）
 * 用法: v-if="checkPermi(['system:user:add'])"
 */
export function checkPermi(value) {
  const userStore = useUserStore()
  const all_permissions = '*:*:*'
  const permissionFlag = Array.isArray(value) ? value : [value]
  return userStore.permissions.some(permission => {
    return all_permissions === permission || permissionFlag.includes(permission)
  })
}

export default {
  mounted(el, binding) {
    const { value } = binding
    const userStore = useUserStore()
    const all_permissions = '*:*:*'

    if (value && value instanceof Array && value.length > 0) {
      const permissionFlag = value
      const hasPermissions = userStore.permissions.some(permission => {
        return all_permissions === permission || permissionFlag.includes(permission)
      })

      if (!hasPermissions) {
        el.parentNode && el.parentNode.removeChild(el)
      }
    } else if (value && typeof value === 'string') {
      const permissionFlag = [value]
      const hasPermissions = userStore.permissions.some(permission => {
        return all_permissions === permission || permissionFlag.includes(permission)
      })

      if (!hasPermissions) {
        el.parentNode && el.parentNode.removeChild(el)
      }
    } else {
      throw new Error('请设置操作权限标签值')
    }
  }
}
