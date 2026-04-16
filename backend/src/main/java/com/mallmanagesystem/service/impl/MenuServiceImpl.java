package com.mallmanagesystem.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.mallmanagesystem.dto.MenuOrderRequest;
import com.mallmanagesystem.entity.SysMenu;
import com.mallmanagesystem.exception.BusinessException;
import com.mallmanagesystem.mapper.SysMenuMapper;
import com.mallmanagesystem.service.IMenuService;
import com.mallmanagesystem.sse.SseEmitterManager;
import com.mallmanagesystem.util.SecurityUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import com.alibaba.fastjson.JSON;
import com.mallmanagesystem.config.SseRedisConfig;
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
    private final SseEmitterManager sseEmitterManager;
    private final StringRedisTemplate redisTemplate;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    // admin角色的ID
    private static final Long ADMIN_ROLE_ID = 1L;

    @Override
    public List<SysMenu> listNormalMenus() {
        try {
            List<SysMenu> menus = menuMapper.selectAllNormalMenus();
            // 调试：检查前几个菜单的parentId
            for (int i = 0; i < Math.min(5, menus.size()); i++) {
                SysMenu m = menus.get(i);
                log.info("DEBUG menu[{}]: id={}, parentId={}, name={}", i, m.getId(), m.getParentId(), m.getMenuName());
            }
            return menus;
        } catch (Exception e) {
            log.error("获取所有正常菜单失败", e);
            throw new BusinessException("获取菜单列表失败：" + e.getMessage());
        }
    }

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
                menu.setVisible(1); // 默认显示（1=显示，0=隐藏）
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
                // 自动将新菜单分配给admin角色，确保超级管理员能看到所有菜单
                try {
                    jdbcTemplate.update(
                        "INSERT IGNORE INTO sys_role_menu (role_id, menu_id) VALUES (?, ?)",
                        ADMIN_ROLE_ID, menu.getId()
                    );
                    log.info("已将菜单[{}]分配给admin角色", menu.getMenuName());
                } catch (Exception e) {
                    log.warn("自动分配菜单给admin角色失败，菜单名称：{}，错误：{}", menu.getMenuName(), e.getMessage());
                }
                // 新增菜单不发通知：此时菜单尚未分配给其他角色/用户，
                // 只有 admin（通常就是操作人自己）能看到，没有通知目标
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
                // SSE + Redis 广播
                broadcastMenuUpdateSSE(menu.getId(), "UPDATE");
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

            // 检查菜单是否被角色使用（非admin用户不允许删除已分配角色的菜单）
            // admin作为超级管理员可以删除任何菜单
            if (!SecurityUtils.isSuperAdmin() && checkMenuExistRole(menuId)) {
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
                // SSE + Redis 广播
                broadcastMenuUpdateSSE(menuId, "DELETE");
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

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateMenuOrders(List<MenuOrderRequest> orders) {
        if (orders == null || orders.isEmpty()) {
            return;
        }
        try {
            for (MenuOrderRequest order : orders) {
                if (order.getId() == null) {
                    continue;
                }
                SysMenu menu = new SysMenu();
                menu.setId(order.getId());
                if (order.getParentId() != null) {
                    menu.setParentId(order.getParentId());
                }
                if (order.getOrderNum() != null) {
                    menu.setOrderNum(order.getOrderNum());
                }
                updateById(menu);
            }
            log.info("批量更新菜单排序成功，数量：{}", orders.size());
        } catch (Exception e) {
            log.error("批量更新菜单排序失败", e);
            throw new BusinessException("批量更新菜单排序失败：" + e.getMessage());
        }
    }

    /**
     * SSE + Redis 点对点推送菜单更新（仅通知有该菜单权限的用户）
     * - 不通知操作人自己
     * - 不通知没有该菜单权限的用户
     */
    private void broadcastMenuUpdateSSE(Long menuId, String operation) {
        try {
            // 获取当前操作人ID，用于排除自己
            Long currentUserId = SecurityUtils.getCurrentUserId();

            // 查询该菜单被分配的所有角色ID
            List<Long> roleIds = jdbcTemplate.queryForList(
                "SELECT DISTINCT role_id FROM sys_role_menu WHERE menu_id = ?",
                Long.class, menuId);

            if (roleIds.isEmpty()) {
                log.debug("菜单[{}]未分配给任何角色，跳过通知", menuId);
                return;
            }

            // 查询这些角色下的所有用户ID（去重）
            String roleIdsStr = roleIds.stream().map(String::valueOf).collect(Collectors.joining(","));
            List<Long> userIds = jdbcTemplate.queryForList(
                "SELECT DISTINCT user_id FROM sys_user_role WHERE role_id IN (" + roleIdsStr + ")",
                Long.class);

            if (userIds.isEmpty()) {
                log.debug("菜单[{}]关联角色下没有用户，跳过通知", menuId);
                return;
            }

            // 排除当前操作人
            userIds = userIds.stream()
                .filter(id -> !id.equals(currentUserId))
                .collect(Collectors.toList());

            if (userIds.isEmpty()) {
                log.debug("菜单[{}]通知用户列表为空（仅操作人），跳过通知", menuId);
                return;
            }

            Map<String, Object> data = new HashMap<String, Object>();
            data.put("menuId", String.valueOf(menuId));
            data.put("operation", operation);

            // SSE 本地点对点推送（仅本实例用户）
            int sentCount = 0;
            for (Long userId : userIds) {
                if (sseEmitterManager.sendToUser(userId, "MENU_UPDATE", data)) {
                    sentCount++;
                }
            }
            log.info("菜单[{}]更新通知已发送: operation={}, 发送数={}/在线={}",
                menuId, operation, sentCount, userIds.size());

            // Redis 跨实例广播（异步执行，避免阻塞）
            // 带上用户列表，其他实例只会推送给这些用户
            Map<String, Object> redisMsg = new HashMap<String, Object>();
            redisMsg.put("type", "MENU_UPDATE");
            redisMsg.put("data", data);
            redisMsg.put("targetUserIds", userIds); // 目标用户列表
            final String msgStr = JSON.toJSONString(redisMsg);
            new Thread(() -> {
                try {
                    redisTemplate.convertAndSend(SseRedisConfig.CHANNEL_BROADCAST, msgStr);
                } catch (Exception e) {
                    log.warn("Redis广播菜单更新失败: {}", e.getMessage());
                }
            }).start();

        } catch (Exception e) {
            log.warn("SSE推送菜单更新失败: {}", e.getMessage());
        }
    }
}