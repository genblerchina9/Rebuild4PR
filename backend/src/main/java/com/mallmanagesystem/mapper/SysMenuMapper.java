package com.mallmanagesystem.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mallmanagesystem.entity.SysMenu;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 系统菜单Mapper接口
 *
 * @author system
 * @version 1.0.0
 * @since 2025-10-26
 */
@Mapper
public interface SysMenuMapper extends BaseMapper<SysMenu> {

    /**
     * 根据用户ID查询菜单列表
     *
     * @param userId 用户ID
     * @return 菜单列表
     */
    List<SysMenu> selectMenusByUserId(@Param("userId") Long userId);

    /**
     * 根据角色ID查询菜单列表
     *
     * @param roleId 角色ID
     * @return 菜单列表
     */
    List<SysMenu> selectMenusByRoleId(@Param("roleId") Long roleId);

    /**
     * 根据父菜单ID查询子菜单列表
     *
     * @param parentId 父菜单ID
     * @return 子菜单列表
     */
    List<SysMenu> selectMenusByParentId(@Param("parentId") Long parentId);

    /**
     * 查询所有正常状态的菜单
     *
     * @return 菜单列表
     */
    List<SysMenu> selectAllNormalMenus();

    /**
     * 查询菜单树结构
     *
     * @return 菜单树列表
     */
    List<SysMenu> selectMenuTree();

    /**
     * 根据用户ID查询菜单树
     *
     * @param userId 用户ID
     * @return 菜单树列表
     */
    List<SysMenu> selectMenuTreeByUserId(@Param("userId") Long userId);

    /**
     * 检查菜单名称是否唯一
     *
     * @param menuName 菜单名称
     * @param parentId 父菜单ID
     * @param excludeMenuId 排除的菜单ID
     * @return 数量
     */
    int checkMenuNameUnique(@Param("menuName") String menuName,
                           @Param("parentId") Long parentId,
                           @Param("excludeMenuId") Long excludeMenuId);

    /**
     * 检查是否存在子菜单
     *
     * @param menuId 菜单ID
     * @return 数量
     */
    int hasChildByMenuId(@Param("menuId") Long menuId);

    /**
     * 检查菜单是否被角色使用
     *
     * @param menuId 菜单ID
     * @return 数量
     */
    int checkMenuExistRole(@Param("menuId") Long menuId);

    /**
     * 批量删除菜单
     *
     * @param menuIds 菜单ID列表
     * @return 删除数量
     */
    int deleteMenusByIds(@Param("menuIds") List<Long> menuIds);

    /**
     * 更新菜单状态
     *
     * @param menuId 菜单ID
     * @param status 状态
     * @return 更新数量
     */
    int updateMenuStatus(@Param("menuId") Long menuId, @Param("status") Integer status);
}