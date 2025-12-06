package com.mallmanagesystem.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mallmanagesystem.entity.UserResourcePermission;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 用户资源权限Mapper接口
 *
 * @author system
 * @version 1.0.0
 * @since 2025-01-30
 */
@Mapper
public interface UserResourcePermissionMapper extends BaseMapper<UserResourcePermission> {

    /**
     * 分页查询用户资源权限（包含关联信息）
     *
     * @param page 分页参数
     * @param userId 用户ID（可选）
     * @param resourceType 资源类型（可选）
     * @param resourceId 资源ID（可选）
     * @param permissionType 权限类型（可选）
     * @param status 状态（可选）
     * @return 分页结果
     */
    IPage<UserResourcePermission> selectPermissionPage(
            Page<UserResourcePermission> page,
            @Param("userId") Long userId,
            @Param("resourceType") String resourceType,
            @Param("resourceId") Long resourceId,
            @Param("permissionType") String permissionType,
            @Param("status") Integer status
    );

    /**
     * 根据用户ID查询资源权限列表
     *
     * @param userId 用户ID
     * @return 权限列表
     */
    List<UserResourcePermission> selectByUserId(@Param("userId") Long userId);

    /**
     * 根据用户ID和资源类型查询权限列表
     *
     * @param userId 用户ID
     * @param resourceType 资源类型
     * @return 权限列表
     */
    List<UserResourcePermission> selectByUserIdAndResourceType(
            @Param("userId") Long userId,
            @Param("resourceType") String resourceType
    );

    /**
     * 根据用户ID、资源类型和权限类型查询权限列表
     *
     * @param userId 用户ID
     * @param resourceType 资源类型
     * @param permissionType 权限类型
     * @return 权限列表
     */
    List<UserResourcePermission> selectByUserIdAndResourceTypeAndPermissionType(
            @Param("userId") Long userId,
            @Param("resourceType") String resourceType,
            @Param("permissionType") String permissionType
    );

    /**
     * 根据用户ID和资源ID查询权限列表
     *
     * @param userId 用户ID
     * @param resourceId 资源ID
     * @return 权限列表
     */
    List<UserResourcePermission> selectByUserIdAndResourceId(
            @Param("userId") Long userId,
            @Param("resourceId") Long resourceId
    );

    /**
     * 检查用户是否对指定资源有指定权限
     *
     * @param userId 用户ID
     * @param resourceType 资源类型
     * @param resourceId 资源ID
     * @param permissionType 权限类型
     * @return 权限记录数
     */
    int checkUserPermission(
            @Param("userId") Long userId,
            @Param("resourceType") String resourceType,
            @Param("resourceId") Long resourceId,
            @Param("permissionType") String permissionType
    );

    /**
     * 批量删除用户资源权限
     *
     * @param userId 用户ID
     * @param resourceType 资源类型（可选）
     * @param resourceId 资源ID（可选）
     * @return 删除记录数
     */
    int deleteByConditions(
            @Param("userId") Long userId,
            @Param("resourceType") String resourceType,
            @Param("resourceId") Long resourceId
    );

    /**
     * 获取用户可访问的资源ID列表
     *
     * @param userId 用户ID
     * @param resourceType 资源类型
     * @param permissionType 权限类型（可选）
     * @return 资源ID列表
     */
    List<Long> selectUserAccessibleResourceIds(
            @Param("userId") Long userId,
            @Param("resourceType") String resourceType,
            @Param("permissionType") String permissionType
    );

    /**
     * 统计用户资源权限数量
     *
     * @param userId 用户ID（可选）
     * @param resourceType 资源类型（可选）
     * @param status 状态（可选）
     * @return 统计数量
     */
    int countPermissions(
            @Param("userId") Long userId,
            @Param("resourceType") String resourceType,
            @Param("status") Integer status
    );
}