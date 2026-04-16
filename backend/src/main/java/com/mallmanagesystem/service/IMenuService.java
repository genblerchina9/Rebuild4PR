package com.mallmanagesystem.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.mallmanagesystem.dto.MenuOrderRequest;
import com.mallmanagesystem.entity.SysMenu;

import java.util.List;

/**
 * 菜单Service接口
 *
 * @author system
 * @version 1.0.0
 * @since 2025-10-26
 */
public interface IMenuService extends IService<SysMenu> {

    /**
     * 根据用户ID查询菜单列表
     *
     * @param userId 用户ID
     * @return 菜单列表
     */
    List<SysMenu> getMenusByUserId(Long userId);

    /**
     * 获取所有正常状态的菜单（不走MP自动SQL，使用XML映射保证parentId正确）
     *
     * @return 菜单列表
     */
    List<SysMenu> listNormalMenus();

    /**
     * 根据角色ID查询菜单列表
     *
     * @param roleId 角色ID
     * @return 菜单列表
     */
    List<SysMenu> getMenusByRoleId(Long roleId);

    /**
     * 构建菜单树结构
     *
     * @param menus 菜单列表
     * @return 菜单树
     */
    List<SysMenu> buildMenuTree(List<SysMenu> menus);

    /**
     * 根据用户ID查询菜单树
     *
     * @param userId 用户ID
     * @return 菜单树
     */
    List<SysMenu> getMenuTreeByUserId(Long userId);

    /**
     * 查询所有菜单树
     *
     * @return 菜单树
     */
    List<SysMenu> getAllMenuTree();

    /**
     * 创建菜单
     *
     * @param menu 菜单信息
     * @return 是否成功
     */
    boolean createMenu(SysMenu menu);

    /**
     * 更新菜单信息
     *
     * @param menu 菜单信息
     * @return 是否成功
     */
    boolean updateMenu(SysMenu menu);

    /**
     * 删除菜单
     *
     * @param menuId 菜单ID
     * @return 是否成功
     */
    boolean deleteMenu(Long menuId);

    /**
     * 批量删除菜单
     *
     * @param menuIds 菜单ID列表
     * @return 是否成功
     */
    boolean deleteMenus(List<Long> menuIds);

    /**
     * 更新菜单状态
     *
     * @param menuId 菜单ID
     * @param status 状态
     * @return 是否成功
     */
    boolean updateMenuStatus(Long menuId, Integer status);

    /**
     * 检查菜单名称是否唯一
     *
     * @param menuName 菜单名称
     * @param parentId 父菜单ID
     * @param excludeMenuId 排除的菜单ID
     * @return 是否唯一
     */
    boolean checkMenuNameUnique(String menuName, Long parentId, Long excludeMenuId);

    /**
     * 检查是否存在子菜单
     *
     * @param menuId 菜单ID
     * @return 是否存在子菜单
     */
    boolean hasChildByMenuId(Long menuId);

    /**
     * 检查菜单是否被角色使用
     *
     * @param menuId 菜单ID
     * @return 是否被角色使用
     */
    boolean checkMenuExistRole(Long menuId);

    /**
     * 根据父菜单ID查询子菜单数量
     *
     * @param parentId 父菜单ID
     * @return 子菜单数量
     */
    int countChildrenByParentId(Long parentId);

    /**
     * 批量更新菜单排序
     *
     * @param orders 菜单排序更新列表
     */
    void updateMenuOrders(List<MenuOrderRequest> orders);
}