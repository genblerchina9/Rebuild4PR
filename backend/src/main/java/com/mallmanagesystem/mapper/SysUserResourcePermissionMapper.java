package com.mallmanagesystem.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mallmanagesystem.entity.SysUserResourcePermission;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 用户资源权限关联表Mapper接口
 *
 * @author system
 * @version 1.0.0
 * @since 2025-10-31
 */
@Mapper
public interface SysUserResourcePermissionMapper extends BaseMapper<SysUserResourcePermission> {

    /**
     * 根据用户ID查询资源权限
     *
     * @param userId 用户ID
     * @return 用户资源权限列表
     */
    @Select("SELECT * FROM sys_user_resource_permission WHERE user_id = #{userId} AND status = 1")
    List<SysUserResourcePermission> selectByUserId(@Param("userId") Long userId);

    /**
     * 根据用户ID和资源类型查询权限
     *
     * @param userId 用户ID
     * @param resourceType 资源类型
     * @return 用户资源权限列表
     */
    @Select("SELECT * FROM sys_user_resource_permission WHERE " +
            "user_id = #{userId} AND resource_type = #{resourceType} AND status = 1")
    List<SysUserResourcePermission> selectByUserIdAndResourceType(@Param("userId") Long userId,
                                                                 @Param("resourceType") String resourceType);

    /**
     * 根据用户ID、资源类型和权限类型查询权限
     *
     * @param userId 用户ID
     * @param resourceType 资源类型
     * @param permissionType 权限类型
     * @return 用户资源权限列表
     */
    @Select("SELECT * FROM sys_user_resource_permission WHERE " +
            "user_id = #{userId} AND resource_type = #{resourceType} " +
            "AND permission_type = #{permissionType} AND status = 1")
    List<SysUserResourcePermission> selectByUserIdAndResourcePermission(@Param("userId") Long userId,
                                                                     @Param("resourceType") String resourceType,
                                                                     @Param("permissionType") String permissionType);

    /**
     * 根据用户ID、资源类型和资源ID查询权限
     *
     * @param userId 用户ID
     * @param resourceType 资源类型
     * @param resourceId 资源ID
     * @return 用户资源权限列表
     */
    @Select("SELECT * FROM sys_user_resource_permission WHERE " +
            "user_id = #{userId} AND resource_type = #{resourceType} " +
            "AND resource_id = #{resourceId} AND status = 1")
    List<SysUserResourcePermission> selectByUserIdAndResourceId(@Param("userId") Long userId,
                                                                 @Param("resourceType") String resourceType,
                                                                 @Param("resourceId") Long resourceId);

    /**
     * 获取用户可访问的资源ID列表
     *
     * @param userId 用户ID
     * @param resourceType 资源类型
     * @param permissionType 权限类型
     * @return 资源ID列表
     */
    @Select("SELECT DISTINCT resource_id FROM sys_user_resource_permission WHERE " +
            "user_id = #{userId} AND resource_type = #{resourceType} " +
            "AND permission_type = #{permissionType} AND status = 1 " +
            "AND (expire_time IS NULL OR expire_time > #{currentTime})")
    List<Long> selectAccessibleResourceIds(@Param("userId") Long userId,
                                          @Param("resourceType") String resourceType,
                                          @Param("permissionType") String permissionType,
                                          @Param("currentTime") LocalDateTime currentTime);

    /**
     * 获取用户可访问的所有资源ID列表（包含所有权限类型）
     *
     * @param userId 用户ID
     * @param resourceType 资源类型
     * @return 资源ID列表
     */
    @Select("SELECT DISTINCT resource_id FROM sys_user_resource_permission WHERE " +
            "user_id = #{userId} AND resource_type = #{resourceType} AND status = 1 " +
            "AND (expire_time IS NULL OR expire_time > #{currentTime})")
    List<Long> selectAllAccessibleResourceIds(@Param("userId") Long userId,
                                            @Param("resourceType") String resourceType,
                                            @Param("currentTime") LocalDateTime currentTime);

    /**
     * 检查用户对特定资源是否有指定权限
     *
     * @param userId 用户ID
     * @param resourceType 资源类型
     * @param resourceId 资源ID
     * @param permissionType 权限类型
     * @return 是否有权限
     */
    @Select("SELECT COUNT(1) FROM sys_user_resource_permission WHERE " +
            "user_id = #{userId} AND resource_type = #{resourceType} " +
            "AND resource_id = #{resourceId} AND permission_type = #{permissionType} " +
            "AND status = 1 AND (expire_time IS NULL OR expire_time > #{currentTime})")
    boolean checkUserResourcePermission(@Param("userId") Long userId,
                                       @Param("resourceType") String resourceType,
                                       @Param("resourceId") Long resourceId,
                                       @Param("permissionType") String permissionType,
                                       @Param("currentTime") LocalDateTime currentTime);

    /**
     * 批量删除用户的资源权限
     *
     * @param userId 用户ID
     * @return 删除数量
     */
    @Select("DELETE FROM sys_user_resource_permission WHERE user_id = #{userId}")
    int deleteByUserId(@Param("userId") Long userId);

    /**
     * 批量删除指定资源的权限
     *
     * @param resourceType 资源类型
     * @param resourceId 资源ID
     * @return 删除数量
     */
    @Select("DELETE FROM sys_user_resource_permission WHERE resource_type = #{resourceType} AND resource_id = #{resourceId}")
    int deleteByResource(@Param("resourceType") String resourceType, @Param("resourceId") Long resourceId);

    /**
     * 清理过期的权限记录
     *
     * @param currentTime 当前时间
     * @return 清理数量
     */
    @Select("DELETE FROM sys_user_resource_permission WHERE expire_time IS NOT NULL AND expire_time <= #{currentTime}")
    int cleanExpiredPermissions(@Param("currentTime") LocalDateTime currentTime);

    /**
     * 检查用户资源权限是否存在
     *
     * @param userId 用户ID
     * @param resourceType 资源类型
     * @param resourceId 资源ID
     * @param permissionType 权限类型
     * @return 是否存在
     */
    @Select("SELECT COUNT(1) FROM sys_user_resource_permission WHERE " +
            "user_id = #{userId} AND resource_type = #{resourceType} " +
            "AND resource_id = #{resourceId} AND permission_type = #{permissionType} AND status = 1")
    int checkPermissionExists(@Param("userId") Long userId,
                            @Param("resourceType") String resourceType,
                            @Param("resourceId") Long resourceId,
                            @Param("permissionType") String permissionType);
}