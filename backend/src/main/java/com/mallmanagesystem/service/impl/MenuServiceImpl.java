package com.mallmanagesystem.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.mallmanagesystem.entity.SysMenu;
import com.mallmanagesystem.exception.BusinessException;
import com.mallmanagesystem.mapper.SysMenuMapper;
import com.mallmanagesystem.service.IMenuService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import com.mallmanagesystem.websocket.MenuWebSocketHandler;

import java.util.*;
import java.util.stream.Collectors;

/**
 * 菜单服务实现类
 *
 * @author system
 * @version 1.0.0
 * @since 2025-10-26
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MenuServiceImpl extends ServiceImpl<SysMenuMapper, SysMenu> implements IMenuService {

    private final SysMenuMapper menuMapper;
    private final MenuWebSocketHandler menuWebSocketHandler;

    @Override
    public List<SysMenu> getMenusByUserId(Long userId) {
        if (userId == null) {
            return new ArrayList<>();
        }

        try {
            return menuMapper.selectMenusByUserId(userId);
        } catch (Exception e) {
            log.error("根据用户ID查询菜单列表失败，用户ID：{}", userId, e);
            throw new BusinessException("查询用户菜单失败：" + e.getMessage());
        }
    }

    @Override
    public List<SysMenu> getMenusByRoleId(Long roleId) {
        if (roleId == null) {
            return new ArrayList<>();
        }

        try {
            return menuMapper.selectMenusByRoleId(roleId);
        } catch (Exception e) {
            log.error("根据角色ID查询菜单列表失败，角色ID：{}", roleId, e);
            throw new BusinessException("查询角色菜单失败：" + e.getMessage());
        }
    }

    @Override
    public List<SysMenu> buildMenuTree(List<SysMenu> menus) {
        if (CollectionUtils.isEmpty(menus)) {
            return new ArrayList<>();
        }

        try {
            // 按父菜单ID分组
            Map<Long, List<SysMenu>> menuMap = menus.stream()
                    .collect(Collectors.groupingBy(menu -> menu.getParentId() != null ? menu.getParentId() : 0L));

            // 递归构建树结构
            List<SysMenu> rootMenus = menuMap.getOrDefault(0L, new ArrayList<>());

            return buildMenuTreeRecursive(rootMenus, menuMap);
        } catch (Exception e) {
            log.error("构建菜单树失败", e);
            throw new BusinessException("构建菜单树失败：" + e.getMessage());
        }
    }

    /**
     * 递归构建菜单树
     */
    private List<SysMenu> buildMenuTreeRecursive(List<SysMenu> menus, Map<Long, List<SysMenu>> menuMap) {
        return buildMenuTreeRecursive(menus, menuMap, new HashSet<>());
    }

    /**
     * 递归构建菜单树（带循环检测）
     */
    private List<SysMenu> buildMenuTreeRecursive(List<SysMenu> menus, Map<Long, List<SysMenu>> menuMap, Set<Long> visitedIds) {
        if (CollectionUtils.isEmpty(menus)) {
            return new ArrayList<>();
        }

        for (SysMenu menu : menus) {
            // 检测循环引用
            if (visitedIds.contains(menu.getId())) {
                log.warn("检测到菜单循环引用，跳过菜单ID: {}", menu.getId());
                continue;
            }

            // 标记为已访问
            visitedIds.add(menu.getId());

            try {
                List<SysMenu> children = menuMap.get(menu.getId());
                if (!CollectionUtils.isEmpty(children)) {
                    // 按orderNum排序
                    children.sort(Comparator.comparing(SysMenu::getOrderNum, Comparator.nullsLast(Integer::compareTo)));
                    menu.setChildren(buildMenuTreeRecursive(children, menuMap, new HashSet<>(visitedIds)));
                }
            } finally {
                // 移除访问标记，允许在其他分支中使用
                visitedIds.remove(menu.getId());
            }
        }

        // 按orderNum排序当前层级的菜单
        menus.sort(Comparator.comparing(SysMenu::getOrderNum, Comparator.nullsLast(Integer::compareTo)));
        return menus;
    }

    @Override
    public List<SysMenu> getMenuTreeByUserId(Long userId) {
        try {
            List<SysMenu> menus = getMenusByUserId(userId);
            return buildMenuTree(menus);
        } catch (Exception e) {
            log.error("根据用户ID查询菜单树失败，用户ID：{}", userId, e);
            throw new BusinessException("查询用户菜单树失败：" + e.getMessage());
        }
    }

    @Override
    public List<SysMenu> getAllMenuTree() {
        try {
            List<SysMenu> menus = menuMapper.selectAllNormalMenus();
            return buildMenuTree(menus);
        } catch (Exception e) {
            log.error("查询所有菜单树失败", e);
            throw new BusinessException("查询菜单树失败：" + e.getMessage());
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean createMenu(SysMenu menu) {
        if (menu == null) {
            throw new BusinessException("菜单信息不能为空");
        }

        try {
            // 检查菜单名称是否唯一
            if (!checkMenuNameUnique(menu.getMenuName(), menu.getParentId(), null)) {
                throw new BusinessException("菜单名称已存在");
            }

            // 设置默认值
            if (menu.getStatus() == null) {
                menu.setStatus(1); // 默认正常状态
            }
            if (menu.getVisible() == null) {
                menu.setVisible(0); // 默认显示
            }
            if (menu.getParentId() == null) {
                menu.setParentId(0L); // 默认根菜单
            }
            if (menu.getOrderNum() == null) {
                menu.setOrderNum(0); // 默认排序
            }

            // 保存菜单
            boolean result = save(menu);

            if (result) {
                log.info("创建菜单成功，菜单名称：{}", menu.getMenuName());
                // 触发WebSocket推送
                try {
                    menuWebSocketHandler.broadcastMenuUpdate(menu.getId(), "CREATE");
                } catch (Exception e) {
                    log.warn("WebSocket推送菜单创建通知失败，不影响业务操作", e);
                }
            }
            return result;
        } catch (Exception e) {
            log.error("创建菜单失败，菜单名称：{}", menu.getMenuName(), e);
            throw new BusinessException("创建菜单失败：" + e.getMessage());
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean updateMenu(SysMenu menu) {
        if (menu == null || menu.getId() == null) {
            throw new BusinessException("菜单信息不能为空");
        }

        try {
            // 检查菜单是否存在
            SysMenu existingMenu = getById(menu.getId());
            if (existingMenu == null) {
                throw new BusinessException("菜单不存在");
            }

            // 检查菜单名称是否唯一
            if (!checkMenuNameUnique(menu.getMenuName(), menu.getParentId(), menu.getId())) {
                throw new BusinessException("菜单名称已存在");
            }

            // 如果父菜单修改为自己，则设置父菜单为根菜单
            if (menu.getParentId() != null && menu.getParentId().equals(menu.getId())) {
                menu.setParentId(0L);
            }

            // 更新菜单
            boolean result = updateById(menu);

            if (result) {
                log.info("更新菜单成功，菜单ID：{}", menu.getId());
                // 触发WebSocket推送
                try {
                    menuWebSocketHandler.broadcastMenuUpdate(menu.getId(), "UPDATE");
                } catch (Exception e) {
                    log.warn("WebSocket推送菜单更新通知失败，不影响业务操作", e);
                }
            }
            return result;
        } catch (Exception e) {
            log.error("更新菜单失败，菜单ID：{}", menu.getId(), e);
            throw new BusinessException("更新菜单失败：" + e.getMessage());
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deleteMenu(Long menuId) {
        if (menuId == null) {
            throw new BusinessException("菜单ID不能为空");
        }

        try {
            SysMenu menu = getById(menuId);
            if (menu == null) {
                throw new BusinessException("菜单不存在");
            }

            // 检查是否存在子菜单
            if (hasChildByMenuId(menuId)) {
                throw new BusinessException("存在子菜单，不允许删除");
            }

            // 检查菜单是否被角色使用
            if (checkMenuExistRole(menuId)) {
                throw new BusinessException("菜单已分配角色，不允许删除");
            }

            boolean result = removeById(menuId);

            if (result) {
                log.info("删除菜单成功，菜单ID：{}", menuId);
                // 触发WebSocket推送
                try {
                    menuWebSocketHandler.broadcastMenuUpdate(menuId, "DELETE");
                } catch (Exception e) {
                    log.warn("WebSocket推送菜单删除通知失败，不影响业务操作", e);
                }
            }
            return result;
        } catch (Exception e) {
            log.error("删除菜单失败，菜单ID：{}", menuId, e);
            throw new BusinessException("删除菜单失败：" + e.getMessage());
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deleteMenus(List<Long> menuIds) {
        if (CollectionUtils.isEmpty(menuIds)) {
            throw new BusinessException("菜单ID列表不能为空");
        }

        try {
            int count = 0;
            for (Long menuId : menuIds) {
                if (deleteMenu(menuId)) {
                    count++;
                }
            }

            log.info("批量删除菜单成功，删除数量：{}", count);
            return count > 0;
        } catch (Exception e) {
            log.error("批量删除菜单失败，菜单ID列表：{}", menuIds, e);
            throw new BusinessException("批量删除菜单失败：" + e.getMessage());
        }
    }

    @Override
    public boolean updateMenuStatus(Long menuId, Integer status) {
        if (menuId == null || status == null) {
            throw new BusinessException("菜单ID和状态不能为空");
        }

        SysMenu menu = getById(menuId);
        if (menu == null) {
            throw new BusinessException("菜单不存在");
        }

        try {
            menu.setStatus(status);
            boolean result = updateById(menu);

            if (result) {
                log.info("更新菜单状态成功，菜单ID：{}，新状态：{}", menuId, status);
            }
            return result;
        } catch (Exception e) {
            log.error("更新菜单状态失败，菜单ID：{}，状态：{}", menuId, status, e);
            throw new BusinessException("更新菜单状态失败：" + e.getMessage());
        }
    }

    @Override
    public boolean checkMenuNameUnique(String menuName, Long parentId, Long excludeMenuId) {
        if (!StringUtils.hasText(menuName)) {
            return false;
        }

        try {
            int count = menuMapper.checkMenuNameUnique(menuName, parentId, excludeMenuId);
            return count == 0;
        } catch (Exception e) {
            log.error("检查菜单名称唯一性失败，菜单名称：{}", menuName, e);
            throw new BusinessException("检查菜单名称唯一性失败：" + e.getMessage());
        }
    }

    @Override
    public boolean hasChildByMenuId(Long menuId) {
        if (menuId == null) {
            return false;
        }

        try {
            int count = menuMapper.hasChildByMenuId(menuId);
            return count > 0;
        } catch (Exception e) {
            log.error("检查子菜单失败，菜单ID：{}", menuId, e);
            throw new BusinessException("检查子菜单失败：" + e.getMessage());
        }
    }

    @Override
    public boolean checkMenuExistRole(Long menuId) {
        if (menuId == null) {
            return false;
        }

        try {
            int count = menuMapper.checkMenuExistRole(menuId);
            return count > 0;
        } catch (Exception e) {
            log.error("检查菜单角色关系失败，菜单ID：{}", menuId, e);
            throw new BusinessException("检查菜单角色关系失败：" + e.getMessage());
        }
    }

    @Override
    public int countChildrenByParentId(Long parentId) {
        if (parentId == null) {
            return 0;
        }

        try {
            List<SysMenu> children = menuMapper.selectMenusByParentId(parentId);
            return children != null ? children.size() : 0;
        } catch (Exception e) {
            log.error("统计子菜单数量失败，父菜单ID：{}", parentId, e);
            throw new BusinessException("统计子菜单数量失败：" + e.getMessage());
        }
    }
}