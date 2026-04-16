package com.mallmanagesystem.service.impl;

import com.mallmanagesystem.dto.RolePermissionDTO;
import com.mallmanagesystem.entity.SysRole;
import com.mallmanagesystem.entity.SysMenu;
import com.mallmanagesystem.mapper.SysRoleMapper;
import com.mallmanagesystem.mapper.SysMenuMapper;
import com.mallmanagesystem.notification.RoleUserCache;
import com.mallmanagesystem.service.RoleService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * 角色服务实现类
 *
 * @author system
 * @version 1.0.0
 * @since 2025-10-26
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RoleServiceImpl implements RoleService {

    private final SysRoleMapper roleMapper;
    private final SysMenuMapper menuMapper;
    private final RoleUserCache roleUserCache;

    @Override
    public List<SysRole> getAllRoles() {
        try {
            return roleMapper.selectAllNormalRoles();
        } catch (Exception e) {
            log.error("获取所有角色失败", e);
            return Collections.emptyList();
        }
    }

    @Override
    public List<SysRole> getRolesByUserId(Long userId) {
        if (userId == null) {
            log.warn("用户ID为空");
            return Collections.emptyList();
        }
        try {
            return roleMapper.selectRolesByUserId(userId);
        } catch (Exception e) {
            log.error("根据用户ID获取角色列表失败，用户ID：{}", userId, e);
            return Collections.emptyList();
        }
    }

    @Override
    public List<String> getPermissionsByRoleId(Long roleId) {
        if (roleId == null) {
            log.warn("角色ID为空");
            return Collections.emptyList();
        }
        try {
            return roleMapper.selectPermissionsByRoleId(roleId);
        } catch (Exception e) {
            log.error("根据角色ID获取权限列表失败，角色ID：{}", roleId, e);
            return Collections.emptyList();
        }
    }

    @Override
    public List<Long> getMenuIdsByRoleId(Long roleId) {
        if (roleId == null) {
            log.warn("角色ID为空");
            return Collections.emptyList();
        }
        try {
            return roleMapper.selectMenuIdsByRoleId(roleId);
        } catch (Exception e) {
            log.error("根据角色ID获取菜单ID列表失败，角色ID：{}", roleId, e);
            return Collections.emptyList();
        }
    }

    @Override
    public List<SysMenu> getPermissionTree() {
        try {
            // 获取所有正常状态的菜单
            List<SysMenu> allMenus = menuMapper.selectAllNormalMenus();
            if (CollectionUtils.isEmpty(allMenus)) {
                return Collections.emptyList();
            }

            // 构建菜单树
            return buildMenuTree(allMenus, 0L);
        } catch (Exception e) {
            log.error("获取权限树失败", e);
            return Collections.emptyList();
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean assignRolePermissions(Long roleId, RolePermissionDTO rolePermissionDTO) {
        if (roleId == null || rolePermissionDTO == null) {
            log.warn("角色ID或权限配置为空");
            return false;
        }

        try {
            // 1. 删除原有权限
            roleMapper.deleteRoleMenusByRoleId(roleId);

            // 2. 分配新权限
            List<Long> menuIds = rolePermissionDTO.getMenuIds();
            if (!CollectionUtils.isEmpty(menuIds)) {
                // 过滤掉重复和空的菜单ID
                List<Long> validMenuIds = new ArrayList<>();
                for (Long menuId : menuIds) {
                    if (menuId != null && !validMenuIds.contains(menuId)) {
                        validMenuIds.add(menuId);
                    }
                }

                if (!validMenuIds.isEmpty()) {
                    int result = roleMapper.insertRoleMenus(roleId, validMenuIds);
                    log.info("为角色 {} 分配了 {} 个权限", roleId, result);
                }
            }

            return true;
        } catch (Exception e) {
            log.error("分配角色权限失败，角色ID：{}，权限ID列表：{}", roleId, rolePermissionDTO.getMenuIds(), e);
            return false;
        }
    }

    @Override
    public SysRole getRoleById(Long roleId) {
        if (roleId == null) {
            log.warn("角色ID为空");
            return null;
        }
        try {
            return roleMapper.selectById(roleId);
        } catch (Exception e) {
            log.error("根据角色ID查询角色信息失败，角色ID：{}", roleId, e);
            return null;
        }
    }

    @Override
    public SysRole getRoleByName(String roleName) {
        if (roleName == null || roleName.trim().isEmpty()) {
            log.warn("角色名称为空");
            return null;
        }
        try {
            return roleMapper.selectRoleByName(roleName.trim());
        } catch (Exception e) {
            log.error("根据角色名称查询角色信息失败，角色名称：{}", roleName, e);
            return null;
        }
    }

    @Override
    public SysRole getRoleByKey(String roleKey) {
        if (roleKey == null || roleKey.trim().isEmpty()) {
            log.warn("角色键为空");
            return null;
        }
        try {
            return roleMapper.selectRoleByKey(roleKey.trim());
        } catch (Exception e) {
            log.error("根据角色键查询角色信息失败，角色键：{}", roleKey, e);
            return null;
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean createRole(SysRole role) {
        if (role == null || role.getRoleName() == null || role.getRoleKey() == null) {
            log.warn("角色信息不完整");
            return false;
        }

        try {
            // 检查角色名称和角色键是否唯一
            if (checkRoleNameUnique(role.getRoleName(), null) > 0) {
                log.warn("角色名称已存在：{}", role.getRoleName());
                return false;
            }
            if (checkRoleKeyUnique(role.getRoleKey(), null) > 0) {
                log.warn("角色键已存在：{}", role.getRoleKey());
                return false;
            }

            int result = roleMapper.insert(role);
            log.info("创建角色成功，角色ID：{}，角色名称：{}", role.getId(), role.getRoleName());
            return result > 0;
        } catch (Exception e) {
            log.error("创建角色失败，角色信息：{}", role, e);
            return false;
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean updateRole(SysRole role) {
        if (role == null || role.getId() == null) {
            log.warn("角色信息不完整");
            return false;
        }

        try {
            // 检查角色名称和角色键是否唯一
            if (checkRoleNameUnique(role.getRoleName(), role.getId()) > 0) {
                log.warn("角色名称已存在：{}", role.getRoleName());
                return false;
            }
            if (checkRoleKeyUnique(role.getRoleKey(), role.getId()) > 0) {
                log.warn("角色键已存在：{}", role.getRoleKey());
                return false;
            }

            int result = roleMapper.updateById(role);
            if (result > 0) {
                roleUserCache.invalidateAll();
            }
            log.info("更新角色成功，角色ID：{}，角色名称：{}", role.getId(), role.getRoleName());
            return result > 0;
        } catch (Exception e) {
            log.error("更新角色失败，角色信息：{}", role, e);
            return false;
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean updateRoleStatus(Long roleId, Integer status) {
        if (roleId == null || status == null) {
            log.warn("角色ID或状态为空");
            return false;
        }

        try {
            int result = roleMapper.updateRoleStatus(roleId, status);
            if (result > 0) {
                roleUserCache.invalidateAll();
            }
            log.info("更新角色状态成功，角色ID：{}，状态：{}", roleId, status);
            return result > 0;
        } catch (Exception e) {
            log.error("更新角色状态失败，角色ID：{}，状态：{}", roleId, status, e);
            return false;
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deleteRole(Long roleId) {
        if (roleId == null) {
            log.warn("角色ID为空");
            return false;
        }

        try {
            // 删除角色菜单权限
            roleMapper.deleteRoleMenusByRoleId(roleId);

            // 软删除角色
            int result = roleMapper.deleteById(roleId);
            if (result > 0) {
                roleUserCache.invalidateAll();
            }
            log.info("删除角色成功，角色ID：{}", roleId);
            return result > 0;
        } catch (Exception e) {
            log.error("删除角色失败，角色ID：{}", roleId, e);
            return false;
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int deleteRolesByIds(List<Long> roleIds) {
        if (CollectionUtils.isEmpty(roleIds)) {
            log.warn("角色ID列表为空");
            return 0;
        }

        try {
            // 删除角色菜单权限
            for (Long roleId : roleIds) {
                roleMapper.deleteRoleMenusByRoleId(roleId);
            }

            // 批量删除角色
            int result = roleMapper.deleteRolesByIds(roleIds);
            if (result > 0) {
                roleUserCache.invalidateAll();
            }
            log.info("批量删除角色成功，删除数量：{}", result);
            return result;
        } catch (Exception e) {
            log.error("批量删除角色失败，角色ID列表：{}", roleIds, e);
            return 0;
        }
    }

    @Override
    public int checkRoleNameUnique(String roleName, Long excludeRoleId) {
        if (roleName == null || roleName.trim().isEmpty()) {
            return 0;
        }
        try {
            return roleMapper.checkRoleNameUnique(roleName.trim(), excludeRoleId);
        } catch (Exception e) {
            log.error("检查角色名称唯一性失败，角色名称：{}", roleName, e);
            return 0;
        }
    }

    @Override
    public int checkRoleKeyUnique(String roleKey, Long excludeRoleId) {
        if (roleKey == null || roleKey.trim().isEmpty()) {
            return 0;
        }
        try {
            return roleMapper.checkRoleKeyUnique(roleKey.trim(), excludeRoleId);
        } catch (Exception e) {
            log.error("检查角色键唯一性失败，角色键：{}", roleKey, e);
            return 0;
        }
    }

    // ==================== 数据权限管理相关方法实现 ====================

    @Override
    public List<Long> getRoleDeptIds(Long roleId) {
        if (roleId == null) {
            log.warn("角色ID为空");
            return Collections.emptyList();
        }
        try {
            return roleMapper.selectRoleDeptIds(roleId);
        } catch (Exception e) {
            log.error("获取角色部门权限失败，角色ID：{}", roleId, e);
            return Collections.emptyList();
        }
    }

    @Override
    public boolean assignRoleDeptPermissions(Long roleId, List<Long> deptIds) {
        if (roleId == null) {
            log.warn("角色ID为空");
            return false;
        }
        if (CollectionUtils.isEmpty(deptIds)) {
            log.warn("部门ID列表为空");
            return false;
        }

        try {
            // 过滤掉重复和空的部门ID
            List<Long> validDeptIds = new ArrayList<>();
            for (Long deptId : deptIds) {
                if (deptId != null && !validDeptIds.contains(deptId)) {
                    validDeptIds.add(deptId);
                }
            }

            if (validDeptIds.isEmpty()) {
                log.warn("没有有效的部门ID");
                return true;
            }

            // 使用事务进行数据库操作
            return assignRoleDeptPermissionsInTransaction(roleId, validDeptIds);
        } catch (Exception e) {
            log.error("分配角色部门权限失败，角色ID：{}，部门ID列表：{}", roleId, deptIds, e);
            return false;
        }
    }

    /**
     * 在事务中执行角色部门权限分配
     */
    @Transactional(rollbackFor = Exception.class)
    protected boolean assignRoleDeptPermissionsInTransaction(Long roleId, List<Long> validDeptIds) {
        try {
            // 1. 删除原有的部门权限
            roleMapper.deleteRoleDeptPermissions(roleId);

            // 2. 分配新的部门权限
            int result = roleMapper.insertRoleDeptPermissions(roleId, validDeptIds);
            log.info("为角色 {} 分配了 {} 个部门权限", roleId, result);
            return result > 0;
        } catch (Exception e) {
            log.error("事务中分配角色部门权限失败，角色ID：{}，部门ID列表：{}", roleId, validDeptIds, e);
            throw e; // 重新抛出异常以触发事务回滚
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deleteRoleDeptPermissions(Long roleId) {
        if (roleId == null) {
            log.warn("角色ID为空");
            return false;
        }

        try {
            int result = roleMapper.deleteRoleDeptPermissions(roleId);
            log.info("删除角色 {} 的部门权限，删除数量：{}", roleId, result);
            return result >= 0; // 允许返回0，表示没有权限可删除
        } catch (Exception e) {
            log.error("删除角色部门权限失败，角色ID：{}", roleId, e);
            return false;
        }
    }

    /**
     * 构建菜单树
     *
     * @param allMenus 所有菜单列表
     * @param parentId 父菜单ID
     * @return 菜单树
     */
    private List<SysMenu> buildMenuTree(List<SysMenu> allMenus, Long parentId) {
        List<SysMenu> tree = new ArrayList<>();

        for (SysMenu menu : allMenus) {
            if (parentId.equals(menu.getParentId())) {
                // 递归构建子菜单
                List<SysMenu> children = buildMenuTree(allMenus, menu.getId());
                if (!CollectionUtils.isEmpty(children)) {
                    menu.setChildren(children);
                }
                tree.add(menu);
            }
        }

        return tree;
    }
}