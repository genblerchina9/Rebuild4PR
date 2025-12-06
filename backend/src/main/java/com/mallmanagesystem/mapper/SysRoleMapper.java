package com.mallmanagesystem.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mallmanagesystem.entity.SysRole;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 系统角色Mapper接口
 *
 * @author system
 * @version 1.0.0
 * @since 2025-10-26
 */
@Mapper
public interface SysRoleMapper extends BaseMapper<SysRole> {

    /**
     * 根据用户ID查询角色列表
     *
     * @param userId 用户ID
     * @return 角色列表
     */
    List<SysRole> selectRolesByUserId(@Param("userId") Long userId);

    /**
     * 根据角色ID查询权限列表
     *
     * @param roleId 角色ID
     * @return 权限列表
     */
    List<String> selectPermissionsByRoleId(@Param("roleId") Long roleId);

    /**
     * 查询所有正常状态的角色
     *
     * @return 角色列表
     */
    List<SysRole> selectAllNormalRoles();

    /**
     * 根据角色名称查询角色
     *
     * @param roleName 角色名称
     * @return 角色信息
     */
    SysRole selectRoleByName(@Param("roleName") String roleName);

    /**
     * 根据角色键查询角色
     *
     * @param roleKey 角色键
     * @return 角色信息
     */
    SysRole selectRoleByKey(@Param("roleKey") String roleKey);

    /**
     * 检查角色名称是否唯一
     *
     * @param roleName 角色名称
     * @param excludeRoleId 排除的角色ID
     * @return 数量
     */
    int checkRoleNameUnique(@Param("roleName") String roleName, @Param("excludeRoleId") Long excludeRoleId);

    /**
     * 检查角色键是否唯一
     *
     * @param roleKey 角色键
     * @param excludeRoleId 排除的角色ID
     * @return 数量
     */
    int checkRoleKeyUnique(@Param("roleKey") String roleKey, @Param("excludeRoleId") Long excludeRoleId);

    /**
     * 批量删除角色
     *
     * @param roleIds 角色ID列表
     * @return 删除数量
     */
    int deleteRolesByIds(@Param("roleIds") List<Long> roleIds);

    /**
     * 更新角色状态
     *
     * @param roleId 角色ID
     * @param status 状态
     * @return 更新数量
     */
    int updateRoleStatus(@Param("roleId") Long roleId, @Param("status") Integer status);

    /**
     * 根据角色ID查询菜单ID列表
     *
     * @param roleId 角色ID
     * @return 菜单ID列表
     */
    List<Long> selectMenuIdsByRoleId(@Param("roleId") Long roleId);

    /**
     * 分配角色菜单权限
     *
     * @param roleId 角色ID
     * @param menuIds 菜单ID列表
     * @return 插入数量
     */
    int insertRoleMenus(@Param("roleId") Long roleId, @Param("menuIds") List<Long> menuIds);

    /**
     * 删除角色菜单权限
     *
     * @param roleId 角色ID
     * @return 删除数量
     */
    int deleteRoleMenusByRoleId(@Param("roleId") Long roleId);

    /**
     * 删除角色菜单权限（根据菜单ID）
     *
     * @param menuId 菜单ID
     * @return 删除数量
     */
    int deleteRoleMenusByMenuId(@Param("menuId") Long menuId);

    /**
     * 批量删除角色菜单权限
     *
     * @param menuIds 菜单ID列表
     * @return 删除数量
     */
    int deleteRoleMenusByMenuIds(@Param("menuIds") List<Long> menuIds);

    // ==================== 数据权限管理相关方法 ====================

    /**
     * 查询角色的部门权限ID列表
     *
     * @param roleId 角色ID
     * @return 部门ID列表
     */
    List<Long> selectRoleDeptIds(@Param("roleId") Long roleId);

    /**
     * 分配角色部门权限
     *
     * @param roleId 角色ID
     * @param deptIds 部门ID列表
     * @return 插入数量
     */
    int insertRoleDeptPermissions(@Param("roleId") Long roleId, @Param("deptIds") List<Long> deptIds);

    /**
     * 删除角色部门权限
     *
     * @param roleId 角色ID
     * @return 删除数量
     */
    int deleteRoleDeptPermissions(@Param("roleId") Long roleId);
}