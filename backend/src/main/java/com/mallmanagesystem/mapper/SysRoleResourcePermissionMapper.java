package com.mallmanagesystem.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mallmanagesystem.entity.SysRoleResourcePermission;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 角色资源权限关联表Mapper接口
 *
 * @author system
 * @version 1.0.0
 * @since 2025-10-31
 */
@Mapper
public interface SysRoleResourcePermissionMapper extends BaseMapper<SysRoleResourcePermission> {

    /**
     * 根据角色ID查询资源权限
     *
     * @param roleId 角色ID
     * @return 角色资源权限列表
     */
    @Select("SELECT * FROM sys_role_resource_permission WHERE role_id = #{roleId} AND status = 1")
    List<SysRoleResourcePermission> selectByRoleId(@Param("roleId") Long roleId);

    /**
     * 根据角色ID和资源类型查询权限
     *
     * @param roleId 角色ID
     * @param resourceType 资源类型
     * @return 角色资源权限列表
     */
    @Select("SELECT * FROM sys_role_resource_permission WHERE " +
            "role_id = #{roleId} AND resource_type = #{resourceType} AND status = 1")
    List<SysRoleResourcePermission> selectByRoleIdAndResourceType(@Param("roleId") Long roleId,
                                                                 @Param("resourceType") String resourceType);

    /**
     * 根据角色ID、资源类型和权限类型查询权限
     *
     * @param roleId 角色ID
     * @param resourceType 资源类型
     * @param permissionType 权限类型
     * @return 角色资源权限列表
     */
    @Select("SELECT * FROM sys_role_resource_permission WHERE " +
            "role_id = #{roleId} AND resource_type = #{resourceType} " +
            "AND permission_type = #{permissionType} AND status = 1")
    List<SysRoleResourcePermission> selectByRoleIdAndResourcePermission(@Param("roleId") Long roleId,
                                                                     @Param("resourceType") String resourceType,
                                                                     @Param("permissionType") String permissionType);

    /**
     * 获取角色可访问的资源ID列表
     *
     * @param roleId 角色ID
     * @param resourceType 资源类型
     * @param permissionType 权限类型
     * @param currentTime 当前时间
     * @return 资源ID列表
     */
    @Select("SELECT DISTINCT resource_id FROM sys_role_resource_permission WHERE " +
            "role_id = #{roleId} AND resource_type = #{resourceType} " +
            "AND permission_type = #{permissionType} AND status = 1 " +
            "AND (expire_time IS NULL OR expire_time > #{currentTime})")
    List<Long> selectAccessibleResourceIds(@Param("roleId") Long roleId,
                                          @Param("resourceType") String resourceType,
                                          @Param("permissionType") String permissionType,
                                          @Param("currentTime") LocalDateTime currentTime);

    /**
     * 批量删除角色的资源权限
     *
     * @param roleId 角色ID
     * @return 删除数量
     */
    @Select("DELETE FROM sys_role_resource_permission WHERE role_id = #{roleId}")
    int deleteByRoleId(@Param("roleId") Long roleId);

    /**
     * 批量删除指定资源的权限
     *
     * @param resourceType 资源类型
     * @param resourceId 资源ID
     * @return 删除数量
     */
    @Select("DELETE FROM sys_role_resource_permission WHERE resource_type = #{resourceType} AND resource_id = #{resourceId}")
    int deleteByResource(@Param("resourceType") String resourceType, @Param("resourceId") Long resourceId);

    /**
     * 清理过期的权限记录
     *
     * @param currentTime 当前时间
     * @return 清理数量
     */
    @Select("DELETE FROM sys_role_resource_permission WHERE expire_time IS NOT NULL AND expire_time <= #{currentTime}")
    int cleanExpiredPermissions(@Param("currentTime") LocalDateTime currentTime);
}