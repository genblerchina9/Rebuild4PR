import request from '@/utils/request'

// 获取菜单列表
export function getMenuList() {
  return request({
    url: '/api/menu/list',
    method: 'get'
  })
}

// 获取菜单树结构
export function getMenuTree() {
  return request({
    url: '/api/menu/tree',
    method: 'get'
  })
}

// 根据用户ID获取菜单树
export function getUserMenuTree(userId) {
  return request({
    url: `/api/menu/user/${userId}`,
    method: 'get'
  })
}

// 获取菜单详情
export function getMenuInfo(menuId) {
  return request({
    url: `/api/menu/${menuId}`,
    method: 'get'
  })
}

// 创建菜单
export function createMenu(data) {
  return request({
    url: '/api/menu',
    method: 'post',
    data
  })
}

// 更新菜单
export function updateMenu(data) {
  return request({
    url: '/api/menu',
    method: 'put',
    data
  })
}

// 删除菜单
export function deleteMenu(menuId) {
  return request({
    url: `/api/menu/${menuId}`,
    method: 'delete'
  })
}

// 批量删除菜单
export function deleteMenus(menuIds) {
  return request({
    url: '/api/menu',
    method: 'delete',
    data: menuIds
  })
}

// 更新菜单状态
export function updateMenuStatus(menuId, status) {
  return request({
    url: '/api/menu/status',
    method: 'put',
    params: { menuId, status }
  })
}

// 检查菜单名称唯一性
export function checkMenuNameUnique(menuName, parentId, excludeMenuId) {
  return request({
    url: '/api/menu/check-name-unique',
    method: 'get',
    params: { menuName, parentId, excludeMenuId }
  })
}

// 根据角色ID获取菜单列表
export function getMenusByRoleId(roleId) {
  return request({
    url: `/api/menu/role/${roleId}`,
    method: 'get'
  })
}