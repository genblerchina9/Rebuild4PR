package com.mallmanagesystem.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.mallmanagesystem.entity.SysUser;
import com.mallmanagesystem.mapper.SysUserMapper;
import com.mallmanagesystem.service.IUserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 用户Service实现类
 */
@Service
public class UserServiceImpl extends ServiceImpl<SysUserMapper, SysUser> implements IUserService {

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Override
    public SysUser getByUsername(String username) {
        return lambdaQuery().eq(SysUser::getUsername, username).one();
    }

    @Override
    @Transactional
    public boolean createUser(SysUser user, Long[] roleIds) {
        boolean saved = save(user);
        if (saved && roleIds != null && roleIds.length > 0) {
            assignUserRoles(user.getId(), roleIds);
        }
        return saved;
    }

    @Override
    @Transactional
    public boolean updateUser(SysUser user, Long[] roleIds) {
        boolean updated = updateById(user);
        if (updated && roleIds != null) {
            // 先删除旧角色,再分配新角色
            baseMapper.deleteUserRoles(user.getId());
            if (roleIds.length > 0) {
                assignUserRoles(user.getId(), roleIds);
            }
        }
        return updated;
    }

    @Override
    public boolean deleteUser(Long userId) {
        return removeById(userId);
    }

    @Override
    public boolean deleteUsers(List<Long> userIds) {
        return removeByIds(userIds);
    }

    @Override
    public boolean updateUserStatus(Long userId, Integer status) {
        SysUser user = new SysUser();
        user.setId(userId);
        user.setStatus(status);
        return updateById(user);
    }

    @Override
    public boolean resetPassword(Long userId, String newPassword) {
        if (userId == null) {
            return false;
        }
        SysUser user = new SysUser();
        user.setId(userId);
        user.setPassword(passwordEncoder.encode(newPassword));
        return updateById(user);
    }

    @Override
    public boolean checkUsernameUnique(String username, Long excludeUserId) {
        return lambdaQuery()
                .eq(SysUser::getUsername, username)
                .ne(excludeUserId != null, SysUser::getId, excludeUserId)
                .count() == 0;
    }

    @Override
    public List<Long> getUserRoleIds(Long userId) {
        return baseMapper.selectRoleIdsByUserId(userId);
    }

    @Override
    @Transactional
    public boolean assignUserRoles(Long userId, Long[] roleIds) {
        if (userId == null || roleIds == null || roleIds.length == 0) {
            return false;
        }
        List<Long> roleIdList = Arrays.stream(roleIds).collect(Collectors.toList());
        return baseMapper.batchInsertUserRoles(userId, roleIdList) > 0;
    }

    @Override
    public List<SysUser> getUsersByDeptId(Long deptId) {
        return lambdaQuery().eq(SysUser::getDeptId, deptId).list();
    }

    @Override
    public List<SysUser> getUsersByRoleId(Long roleId) {
        // TODO: 需要关联查询sys_user_role表
        return java.util.Collections.emptyList();
    }

    @Override
    public boolean validatePassword(SysUser user, String password) {
        return passwordEncoder.matches(password, user.getPassword());
    }
}
