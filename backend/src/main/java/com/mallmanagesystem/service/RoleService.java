package com.mallmanagesystem.service;

import com.mallmanagesystem.dto.RolePermissionDTO;
import com.mallmanagesystem.entity.SysRole;
import com.mallmanagesystem.entity.SysMenu;

import java.util.List;

/**
 * 角色服务接口
 *
 * @author system
 * @version 1.0.0
 * @since 2025-10-26
 */
public interface RoleService {

    /**
     * 获取所有正常状态的角色
     *
     * @return 角色列表
     */
    List<SysRole> getAllRoles();

    /**
     * 根据用户ID获取角色列表
     *
     * @param userId 用户ID
     * @return 角色列表
     */
    List<SysRole> getRolesByUserId(Long userId);

    /**
     * 根据角色ID获取权限字符串列表
     *
     * @param roleId 角色ID
     * @return 权限字符串列表
     */
    List<String> getPermissionsByRoleId(Long roleId);

    /**
     * 根据角色ID获取菜单ID列表
     *
     * @param roleId 角色ID
     * @return 菜单ID列表
     */
    List<Long> getMenuIdsByRoleId(Long roleId);

    /**
     * 获取权限树（用于权限配置）
     *
     * @return 菜单树
     */
    List<SysMenu> getPermissionTree();

    /**
     * 分配角色权限
     *
     * @param roleId 角色ID
     * @param rolePermissionDTO 角色权限DTO
     * @return 是否成功
     */
    boolean assignRolePermissions(Long roleId, RolePermissionDTO rolePermissionDTO);

    /**
     * 根据角色ID查询角色信息
     *
     * @param roleId 角色ID
     * @return 角色信息
     */
    SysRole getRoleById(Long roleId);

    /**
     * 根据角色名称查询角色信息
     *
     * @param roleName 角色名称
     * @return 角色信息
     */
    SysRole getRoleByName(String roleName);

    /**
     * 根据角色键查询角色信息
     *
     * @param roleKey 角色键
     * @return 角色信息
     */
    SysRole getRoleByKey(String roleKey);

    /**
     * 创建角色
     *
     * @param role 角色信息
     * @return 是否成功
     */
    boolean createRole(SysRole role);

    /**
     * 更新角色信息
     *
     * @param role 角色信息
     * @return 是否成功
     */
    boolean updateRole(SysRole role);

    /**
     * 更新角色状态
     *
     * @param roleId 角色ID
     * @param status 状态
     * @return 是否成功
     */
    boolean updateRoleStatus(Long roleId, Integer status);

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
     * @return 删除数量
     */
    int deleteRolesByIds(List<Long> roleIds);

    /**
     * 检查角色名称是否唯一
     *
     * @param roleName 角色名称
     * @param excludeRoleId 排除的角色ID
     * @return 数量
     */
    int checkRoleNameUnique(String roleName, Long excludeRoleId);

    /**
     * 检查角色键是否唯一
     *
     * @param roleKey 角色键
     * @param excludeRoleId 排除的角色ID
     * @return 数量
     */
    int checkRoleKeyUnique(String roleKey, Long excludeRoleId);

    // ==================== 数据权限管理相关方法 ====================

    /**
     * 获取角色的部门权限ID列表
     *
     * @param roleId 角色ID
     * @return 部门ID列表
     */
    List<Long> getRoleDeptIds(Long roleId);

    /**
     * 分配角色部门权限
     *
     * @param roleId 角色ID
     * @param deptIds 部门ID列表
     * @return 是否成功
     */
    boolean assignRoleDeptPermissions(Long roleId, List<Long> deptIds);

    /**
     * 删除角色的部门权限
     *
     * @param roleId 角色ID
     * @return 是否成功
     */
    boolean deleteRoleDeptPermissions(Long roleId);
}