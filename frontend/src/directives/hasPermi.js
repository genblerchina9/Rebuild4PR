/**
 * 权限指令
 * 用法: v-hasPermi="'system:user:add'" 或 v-hasPermi="['system:user:add', 'system:user:edit']"
 */
import { useUserStore } from '@/stores/user'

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
