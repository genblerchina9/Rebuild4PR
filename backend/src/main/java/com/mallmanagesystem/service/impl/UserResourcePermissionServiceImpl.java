package com.mallmanagesystem.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.mallmanagesystem.entity.UserResourcePermission;
import com.mallmanagesystem.exception.BusinessException;
import com.mallmanagesystem.mapper.UserResourcePermissionMapper;
import com.mallmanagesystem.service.IUserResourcePermissionService;
import com.mallmanagesystem.util.SecurityUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 用户资源权限Service实现类
 *
 * @author system
 * @version 1.0.0
 * @since 2025-01-30
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class UserResourcePermissionServiceImpl
        extends ServiceImpl<UserResourcePermissionMapper, UserResourcePermission>
        implements IUserResourcePermissionService {

    private final UserResourcePermissionMapper userResourcePermissionMapper;

    @Override
    public IPage<UserResourcePermission> getPermissionPage(
            Page<UserResourcePermission> page,
            Long userId,
            String resourceType,
            Long resourceId,
            String permissionType,
            Integer status) {

        return userResourcePermissionMapper.selectPermissionPage(
                page, userId, resourceType, resourceId, permissionType, status);
    }

    @Override
    public List<UserResourcePermission> getUserPermissions(Long userId, String resourceType, String permissionType) {
        if (resourceType == null && permissionType == null) {
            return userResourcePermissionMapper.selectByUserId(userId);
        } else if (resourceType != null && permissionType == null) {
            return userResourcePermissionMapper.selectByUserIdAndResourceType(userId, resourceType);
        } else if (resourceType != null && permissionType != null) {
            return userResourcePermissionMapper.selectByUserIdAndResourceTypeAndPermissionType(
                    userId, resourceType, permissionType);
        } else {
            throw BusinessException.validateFailed("参数错误：resourceType和permissionType必须同时提供");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean grantPermission(
            Long userId,
            String resourceType,
            Long resourceId,
            String permissionType,
            LocalDateTime expireTime,
            String remark,
            Long grantedBy) {

        // 检查是否已存在相同的权限
        LambdaQueryWrapper<UserResourcePermission> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(UserResourcePermission::getUserId, userId)
               .eq(UserResourcePermission::getResourceType, resourceType)
               .eq(UserResourcePermission::getResourceId, resourceId)
               .eq(UserResourcePermission::getPermissionType, permissionType)
               .eq(UserResourcePermission::getStatus, 1);

        UserResourcePermission existingPermission = getOne(wrapper);
        if (existingPermission != null) {
            // 如果权限已存在，更新过期时间和备注
            existingPermission.setExpireTime(expireTime);
            existingPermission.setRemark(remark);
            existingPermission.setGrantedBy(grantedBy);
            existingPermission.setGrantedTime(LocalDateTime.now());
            return updateById(existingPermission);
        }

        // 创建新权限
        UserResourcePermission permission = new UserResourcePermission();
        permission.setUserId(userId);
        permission.setResourceType(resourceType);
        permission.setResourceId(resourceId);
        permission.setPermissionType(permissionType);
        permission.setGrantedBy(grantedBy);
        permission.setGrantedTime(LocalDateTime.now());
        permission.setExpireTime(expireTime);
        permission.setStatus(1);
        permission.setRemark(remark);

        return save(permission);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean grantPermissionsBatch(
            Long userId,
            String resourceType,
            List<Long> resourceIds,
            String permissionType,
            LocalDateTime expireTime,
            String remark,
            Long grantedBy) {

        if (CollectionUtils.isEmpty(resourceIds)) {
            throw BusinessException.validateFailed("资源ID列表不能为空");
        }

        boolean success = true;
        for (Long resourceId : resourceIds) {
            try {
                success &= grantPermission(userId, resourceType, resourceId, permissionType, expireTime, remark, grantedBy);
            } catch (Exception e) {
                log.error("批量授权失败 - 用户ID: {}, 资源ID: {}, 权限类型: {}", userId, resourceId, permissionType, e);
                success = false;
            }
        }

        return success;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean revokePermission(Long permissionId, Long revokedBy) {
        UserResourcePermission permission = getById(permissionId);
        if (permission == null) {
            throw BusinessException.dataNotFound("权限记录不存在");
        }

        permission.setStatus(0);
        permission.setRemark(permission.getRemark() + " [已撤销]");
        return updateById(permission);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int revokePermissionsBatch(Long userId, String resourceType, Long resourceId, Long revokedBy) {
        return userResourcePermissionMapper.deleteByConditions(userId, resourceType, resourceId);
    }

    @Override
    public boolean hasPermission(Long userId, String resourceType, Long resourceId, String permissionType) {
        return userResourcePermissionMapper.checkUserPermission(userId, resourceType, resourceId, permissionType) > 0;
    }

    @Override
    public List<Long> getUserAccessibleResourceIds(Long userId, String resourceType, String permissionType) {
        return userResourcePermissionMapper.selectUserAccessibleResourceIds(userId, resourceType, permissionType);
    }

    @Override
    public int countPermissions(Long userId, String resourceType) {
        return userResourcePermissionMapper.countPermissions(userId, resourceType, 1);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean updatePermissionStatus(Long permissionId, Integer status, Long updatedBy) {
        UserResourcePermission permission = getById(permissionId);
        if (permission == null) {
            throw BusinessException.dataNotFound("权限记录不存在");
        }

        permission.setStatus(status);
        return updateById(permission);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean extendPermission(Long permissionId, LocalDateTime newExpireTime, Long updatedBy) {
        UserResourcePermission permission = getById(permissionId);
        if (permission == null) {
            throw BusinessException.dataNotFound("权限记录不存在");
        }

        permission.setExpireTime(newExpireTime);
        return updateById(permission);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int cleanExpiredPermissions() {
        LambdaQueryWrapper<UserResourcePermission> wrapper = new LambdaQueryWrapper<>();
        wrapper.lt(UserResourcePermission::getExpireTime, LocalDateTime.now())
               .eq(UserResourcePermission::getStatus, 1);

        List<UserResourcePermission> expiredPermissions = list(wrapper);
        int count = 0;

        for (UserResourcePermission permission : expiredPermissions) {
            permission.setStatus(0);
            permission.setRemark(permission.getRemark() + " [已过期自动禁用]");
            if (updateById(permission)) {
                count++;
            }
        }

        log.info("清理过期权限完成，共处理 {} 条记录", count);
        return count;
    }

    @Override
    public List<UserResourcePermission> getExpiringPermissions(Integer days) {
        if (days == null) {
            days = 7;
        }

        LocalDateTime threshold = LocalDateTime.now().plusDays(days);

        LambdaQueryWrapper<UserResourcePermission> wrapper = new LambdaQueryWrapper<>();
        wrapper.gt(UserResourcePermission::getExpireTime, LocalDateTime.now())
               .lt(UserResourcePermission::getExpireTime, threshold)
               .eq(UserResourcePermission::getStatus, 1)
               .orderByAsc(UserResourcePermission::getExpireTime);

        return list(wrapper);
    }
}