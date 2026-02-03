package com.mallmanagesystem.service.impl;

import com.mallmanagesystem.service.IPermissionCacheService;
import com.mallmanagesystem.service.IRedisService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

/**
 * 权限缓存服务实现类
 *
 * @author system
 * @version 1.0.0
 * @since 2026-02-02
 */
@Slf4j
@Service
public class PermissionCacheServiceImpl implements IPermissionCacheService {

    @Autowired
    private IRedisService redisService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    // 缓存有效期：2小时
    private static final Duration CACHE_TTL = Duration.ofHours(2);

    @Override
    public List<String> getUserPermissions(Long userId) {
        // 1. 优先从Redis缓存查询
        List<String> permissions = redisService.getUserPermissions(userId);
        if (permissions != null && !permissions.isEmpty()) {
            log.debug("从缓存获取用户权限成功, userId: {}, count: {}", userId, permissions.size());
            return permissions;
        }

        // 2. 缓存未命中，从数据库查询
        permissions = queryUserPermissionsFromDb(userId);

        // 3. 将查询结果缓存到Redis
        if (permissions != null && !permissions.isEmpty()) {
            redisService.cacheUserPermissions(userId, permissions, CACHE_TTL);
            log.debug("从数据库查询用户权限并缓存, userId: {}, count: {}", userId, permissions.size());
        } else {
            log.debug("用户无权限或权限为空, userId: {}", userId);
            permissions = new ArrayList<>();
        }

        return permissions;
    }

    @Override
    public List<String> refreshUserPermissions(Long userId) {
        // 1. 清除缓存
        clearUserPermissions(userId);

        // 2. 重新查询并缓存
        return getUserPermissions(userId);
    }

    @Override
    public int refreshRolePermissions(Long roleId) {
        try {
            // 查询该角色下的所有用户
            String sql = "SELECT DISTINCT user_id FROM sys_user_role WHERE role_id = ?";
            List<Long> userIds = jdbcTemplate.queryForList(sql, Long.class, roleId);

            // 刷新每个用户的权限缓存
            for (Long userId : userIds) {
                refreshUserPermissions(userId);
            }

            log.info("刷新角色权限缓存成功, roleId: {}, 影响用户数: {}", roleId, userIds.size());
            return userIds.size();

        } catch (Exception e) {
            log.error("刷新角色权限缓存失败, roleId: {}", roleId, e);
            return 0;
        }
    }

    @Override
    public boolean clearAllPermissionsCache() {
        try {
            // 注意：这里只是示意，实际应该使用Redis的scan命令或者维护一个用户ID列表
            log.warn("清除所有权限缓存 - 该操作影响范围较大");
            // TODO: 实现批量清除逻辑
            return true;
        } catch (Exception e) {
            log.error("清除所有权限缓存失败", e);
            return false;
        }
    }

    @Override
    public boolean clearUserPermissions(Long userId) {
        Boolean result = redisService.deleteUserPermissions(userId);
        log.debug("清除用户权限缓存, userId: {}, result: {}", userId, result);
        return result != null && result;
    }

    /**
     * 从数据库查询用户权限
     * 查询逻辑：用户 -> 角色 -> 菜单 -> 权限
     *
     * @param userId 用户ID
     * @return 权限列表
     */
    private List<String> queryUserPermissionsFromDb(Long userId) {
        try {
            // SQL查询：通过用户->角色->菜单获取权限
            String sql = "SELECT DISTINCT m.perms " +
                    "FROM sys_menu m " +
                    "INNER JOIN sys_role_menu rm ON m.id = rm.menu_id " +
                    "INNER JOIN sys_user_role ur ON rm.role_id = ur.role_id " +
                    "WHERE ur.user_id = ? " +
                    "AND m.perms IS NOT NULL " +
                    "AND m.perms != '' " +
                    "AND m.status = 1 " +
                    "AND m.deleted = 0";

            List<String> permsWithComma = jdbcTemplate.queryForList(sql, String.class, userId);

            // 处理perms字段（可能包含逗号分隔的多个权限）
            List<String> permissions = new ArrayList<>();
            for (String perms : permsWithComma) {
                if (perms != null && !perms.isEmpty()) {
                    // 拆分逗号分隔的权限
                    String[] permArray = perms.split(",");
                    for (String perm : permArray) {
                        String trimmedPerm = perm.trim();
                        if (!trimmedPerm.isEmpty() && !permissions.contains(trimmedPerm)) {
                            permissions.add(trimmedPerm);
                        }
                    }
                }
            }

            // 额外查询权限矩阵中的权限（如果使用权限矩阵）
            try {
                String matrixSql = "SELECT DISTINCT permission_code " +
                        "FROM sys_permission_matrix pm " +
                        "INNER JOIN sys_user_role ur ON pm.role_id = ur.role_id " +
                        "WHERE ur.user_id = ? " +
                        "AND pm.status = 1 " +
                        "AND pm.deleted = 0";

                List<String> matrixPermissions = jdbcTemplate.queryForList(matrixSql, String.class, userId);
                for (String perm : matrixPermissions) {
                    if (perm != null && !perm.isEmpty() && !permissions.contains(perm)) {
                        permissions.add(perm);
                    }
                }
            } catch (Exception e) {
                // 权限矩阵表可能不存在，忽略错误
                log.debug("查询权限矩阵失败（表可能不存在）, userId: {}", userId);
            }

            return permissions;

        } catch (Exception e) {
            log.error("从数据库查询用户权限失败, userId: {}", userId, e);
            return new ArrayList<>();
        }
    }
}
