package com.mallmanagesystem.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.mallmanagesystem.entity.SysRole;

import java.util.List;

/**
 * 角色Service接口
 *
 * @author system
 * @version 1.0.0
 * @since 2025-10-26
 */
public interface IRoleService extends IService<SysRole> {

    /**
     * 根据用户ID查询角色列表
     *
     * @param userId 用户ID
     * @return 角色列表
     */
    List<SysRole> getRolesByUserId(Long userId);

    /**
     * 根据角色ID查询权限列表
     *
     * @param roleId 角色ID
     * @return 权限列表
     */
    List<String> getPermissionsByRoleId(Long roleId);

    /**
     * 查询所有正常状态的角色
     *
     * @return 角色列表
     */
    List<SysRole> getAllNormalRoles();

    /**
     * 创建角色
     *
     * @param role 角色信息
     * @param menuIds 菜单ID列表
     * @return 是否成功
     */
    boolean createRole(SysRole role, Long[] menuIds);

    /**
     * 更新角色信息
     *
     * @param role 角色信息
     * @param menuIds 菜单ID列表
     * @return 是否成功
     */
    boolean updateRole(SysRole role, Long[] menuIds);

    /**
     * 删除角色
     *
     * @param roleId 角色ID
     * @return 是否成功
     */
    boolean deleteRole(Long roleId);

    /**
     * 批量删除角色
     *
     * @param roleIds 角色ID列表
     * @return 是否成功
     */
    boolean deleteRoles(List<Long> roleIds);

    /**
     * 更新角色状态
     *
     * @param roleId 角色ID
     * @param status 状态
     * @return 是否成功
     */
    boolean updateRoleStatus(Long roleId, Integer status);

    /**
     * 检查角色名称是否唯一
     *
     * @param roleName 角色名称
     * @param excludeRoleId 排除的角色ID
     * @return 是否唯一
     */
    boolean checkRoleNameUnique(String roleName, Long excludeRoleId);

    /**
     * 检查角色键是否唯一
     *
     * @param roleKey 角色键
     * @param excludeRoleId 排除的角色ID
     * @return 是否唯一
     */
    boolean checkRoleKeyUnique(String roleKey, Long excludeRoleId);

    /**
     * 分配角色菜单权限
     *
     * @param roleId 角色ID
     * @param menuIds 菜单ID列表
     * @return 是否成功
     */
    boolean assignRoleMenus(Long roleId, Long[] menuIds);

    /**
     * 获取角色菜单ID列表
     *
     * @param roleId 角色ID
     * @return 菜单ID列表
     */
    List<Long> getRoleMenuIds(Long roleId);

    /**
     * 根据菜单ID获取角色列表
     *
     * @param menuId 菜单ID
     * @return 角色列表
     */
    List<SysRole> getRolesByMenuId(Long menuId);
}