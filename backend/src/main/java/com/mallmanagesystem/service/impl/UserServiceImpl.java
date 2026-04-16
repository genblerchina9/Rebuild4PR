package com.mallmanagesystem.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.mallmanagesystem.entity.SysUser;
import com.mallmanagesystem.entity.SysUserLoginOrg;
import com.mallmanagesystem.mapper.SysUserLoginOrgMapper;
import com.mallmanagesystem.mapper.SysUserMapper;
import com.mallmanagesystem.notification.RoleUserCache;
import com.mallmanagesystem.service.ICodeRuleService;
import com.mallmanagesystem.service.IUserService;
import com.mallmanagesystem.exception.BusinessException;
import lombok.extern.slf4j.Slf4j;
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
@Slf4j
@Service
public class UserServiceImpl extends ServiceImpl<SysUserMapper, SysUser> implements IUserService {

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private SysUserLoginOrgMapper userLoginOrgMapper;

    @Autowired
    private ICodeRuleService codeRuleService;

    @Autowired
    private RoleUserCache roleUserCache;

    @Override
    public SysUser getByUsername(String username) {
        return lambdaQuery().eq(SysUser::getUsername, username).one();
    }

    @Override
    @Transactional
    public boolean createUser(SysUser user, Long[] roleIds) {
        // 处理用户编码
        if (user.getUserCode() == null || user.getUserCode().isEmpty()) {
            // 尝试自动生成（仅AUTO模式会成功）
            try {
                user.setUserCode(codeRuleService.generateNextCode("USER"));
            } catch (Exception e) {
                throw new BusinessException("用户编码不能为空，请手动输入用户编码");
            }
        }
        boolean saved = save(user);
        if (saved) {
            // 分配角色
            if (roleIds != null && roleIds.length > 0) {
                assignUserRoles(user.getId(), roleIds);
            }
            // 自动创建组织登录权限（根据用户所属组织）
            if (user.getOrgId() != null) {
                SysUserLoginOrg loginOrg = new SysUserLoginOrg();
                loginOrg.setUserId(user.getId());
                loginOrg.setOrgId(user.getOrgId());
                loginOrg.setIsDefault(1);
                userLoginOrgMapper.insert(loginOrg);
                log.info("自动创建用户组织登录权限: userId={}, orgId={}", user.getId(), user.getOrgId());
            }
            // 用户与角色关系变动，清空通知角色缓存
            roleUserCache.invalidateAll();
        }
        return saved;
    }

    @Override
    @Transactional
    public boolean updateUser(SysUser user, Long[] roleIds) {
        boolean updated = updateById(user);
        if (updated) {
            // 先删除旧角色,再分配新角色
            if (roleIds != null) {
                baseMapper.deleteUserRoles(user.getId());
                if (roleIds.length > 0) {
                    assignUserRoles(user.getId(), roleIds);
                }
                // 角色分配变动，清空通知角色缓存
                roleUserCache.invalidateAll();
            }
            // 同步组织登录权限：确保用户所属组织在登录权限表中
            if (user.getOrgId() != null) {
                LambdaQueryWrapper<SysUserLoginOrg> qw = new LambdaQueryWrapper<>();
                qw.eq(SysUserLoginOrg::getUserId, user.getId())
                  .eq(SysUserLoginOrg::getOrgId, user.getOrgId());
                Long count = userLoginOrgMapper.selectCount(qw);
                if (count == 0) {
                    SysUserLoginOrg loginOrg = new SysUserLoginOrg();
                    loginOrg.setUserId(user.getId());
                    loginOrg.setOrgId(user.getOrgId());
                    loginOrg.setIsDefault(1);
                    userLoginOrgMapper.insert(loginOrg);
                    log.info("自动补充用户组织登录权限: userId={}, orgId={}", user.getId(), user.getOrgId());
                }
            }
        }
        return updated;
    }

    @Override
    public boolean deleteUser(Long userId) {
        boolean removed = removeById(userId);
        if (removed) {
            roleUserCache.invalidateAll();
        }
        return removed;
    }

    @Override
    public boolean deleteUsers(List<Long> userIds) {
        boolean removed = removeByIds(userIds);
        if (removed) {
            roleUserCache.invalidateAll();
        }
        return removed;
    }

    @Override
    public boolean updateUserStatus(Long userId, Integer status) {
        SysUser user = new SysUser();
        user.setId(userId);
        user.setStatus(status);
        boolean updated = updateById(user);
        if (updated) {
            // 状态变化会影响 selectUsersByRoleId 的结果（通常只返回启用用户）
            roleUserCache.invalidateAll();
        }
        return updated;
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
        boolean ok = baseMapper.batchInsertUserRoles(userId, roleIdList) > 0;
        if (ok) {
            roleUserCache.invalidateAll();
        }
        return ok;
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

    @Override
    public boolean updateProfile(Long userId, SysUser partial) {
        if (userId == null) {
            return false;
        }
        SysUser update = new SysUser();
        update.setId(userId);
        if (partial.getRealname() != null) {
            update.setRealname(partial.getRealname());
        }
        if (partial.getEmail() != null) {
            update.setEmail(partial.getEmail());
        }
        if (partial.getPhone() != null) {
            update.setPhone(partial.getPhone());
        }
        if (partial.getSex() != null) {
            update.setSex(partial.getSex());
        }
        if (partial.getAvatar() != null) {
            update.setAvatar(partial.getAvatar());
        }
        return updateById(update);
    }

    @Override
    public boolean changePassword(Long userId, String oldPassword, String newPassword) {
        if (userId == null) {
            throw new RuntimeException("用户ID不能为空");
        }
        SysUser user = getById(userId);
        if (user == null) {
            throw new RuntimeException("用户不存在");
        }
        if (!passwordEncoder.matches(oldPassword, user.getPassword())) {
            throw new RuntimeException("旧密码不正确");
        }
        com.mallmanagesystem.util.PasswordValidator.ValidationResult validation =
                com.mallmanagesystem.util.PasswordValidator.validatePassword(newPassword);
        if (!validation.isSuccess()) {
            throw new RuntimeException(validation.getMessage());
        }
        SysUser update = new SysUser();
        update.setId(userId);
        update.setPassword(passwordEncoder.encode(newPassword));
        return updateById(update);
    }
}
