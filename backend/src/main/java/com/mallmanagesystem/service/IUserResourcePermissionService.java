package com.mallmanagesystem.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.mallmanagesystem.entity.UserResourcePermission;

import java.util.List;

/**
 * 用户资源权限Service接口
 *
 * @author system
 * @version 1.0.0
 * @since 2025-01-30
 */
public interface IUserResourcePermissionService extends IService<UserResourcePermission> {

    /**
     * 分页查询用户资源权限
     *
     * @param page 分页参数
     * @param userId 用户ID（可选）
     * @param resourceType 资源类型（可选）
     * @param resourceId 资源ID（可选）
     * @param permissionType 权限类型（可选）
     * @param status 状态（可选）
     * @return 分页结果
     */
    IPage<UserResourcePermission> getPermissionPage(
            Page<UserResourcePermission> page,
            Long userId,
            String resourceType,
            Long resourceId,
            String permissionType,
            Integer status
    );

    /**
     * 获取用户资源权限列表
     *
     * @param userId 用户ID
     * @param resourceType 资源类型（可选）
     * @param permissionType 权限类型（可选）
     * @return 权限列表
     */
    List<UserResourcePermission> getUserPermissions(Long userId, String resourceType, String permissionType);

    /**
     * 分配用户资源权限
     *
     * @param userId 用户ID
     * @param resourceType 资源类型
     * @param resourceId 资源ID
     * @param permissionType 权限类型
     * @param expireTime 过期时间（可选）
     * @param remark 备注（可选）
     * @param grantedBy 授权人ID
     * @return 是否成功
     */
    boolean grantPermission(
            Long userId,
            String resourceType,
            Long resourceId,
            String permissionType,
            java.time.LocalDateTime expireTime,
            String remark,
            Long grantedBy
    );

    /**
     * 批量分配用户资源权限
     *
     * @param userId 用户ID
     * @param resourceType 资源类型
     * @param resourceIds 资源ID列表
     * @param permissionType 权限类型
     * @param expireTime 过期时间（可选）
     * @param remark 备注（可选）
     * @param grantedBy 授权人ID
     * @return 是否成功
     */
    boolean grantPermissionsBatch(
            Long userId,
            String resourceType,
            List<Long> resourceIds,
            String permissionType,
            java.time.LocalDateTime expireTime,
            String remark,
            Long grantedBy
    );

    /**
     * 撤销用户资源权限
     *
     * @param permissionId 权限ID
     * @param revokedBy 撤销人ID
     * @return 是否成功
     */
    boolean revokePermission(Long permissionId, Long revokedBy);

    /**
     * 批量撤销用户资源权限
     *
     * @param userId 用户ID
     * @param resourceType 资源类型（可选）
     * @param resourceId 资源ID（可选）
     * @param revokedBy 撤销人ID
     * @return 撤销数量
     */
    int revokePermissionsBatch(Long userId, String resourceType, Long resourceId, Long revokedBy);

    /**
     * 检查用户是否有指定资源的权限
     *
     * @param userId 用户ID
     * @param resourceType 资源类型
     * @param resourceId 资源ID
     * @param permissionType 权限类型
     * @return 是否有权限
     */
    boolean hasPermission(Long userId, String resourceType, Long resourceId, String permissionType);

    /**
     * 获取用户可访问的资源ID列表
     *
     * @param userId 用户ID
     * @param resourceType 资源类型
     * @param permissionType 权限类型（可选）
     * @return 资源ID列表
     */
    List<Long> getUserAccessibleResourceIds(Long userId, String resourceType, String permissionType);

    /**
     * 获取用户资源权限统计
     *
     * @param userId 用户ID（可选）
     * @param resourceType 资源类型（可选）
     * @return 统计数量
     */
    int countPermissions(Long userId, String resourceType);

    /**
     * 更新权限状态
     *
     * @param permissionId 权限ID
     * @param status 状态
     * @param updatedBy 更新人ID
     * @return 是否成功
     */
    boolean updatePermissionStatus(Long permissionId, Integer status, Long updatedBy);

    /**
     * 续期权限
     *
     * @param permissionId 权限ID
     * @param newExpireTime 新的过期时间
     * @param updatedBy 更新人ID
     * @return 是否成功
     */
    boolean extendPermission(Long permissionId, java.time.LocalDateTime newExpireTime, Long updatedBy);

    /**
     * 清理过期权限
     *
     * @return 清理数量
     */
    int cleanExpiredPermissions();

    /**
     * 获取即将过期的权限列表
     *
     * @param days 天数（默认7天）
     * @return 权限列表
     */
    List<UserResourcePermission> getExpiringPermissions(Integer days);
}