package com.mallmanagesystem.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mallmanagesystem.entity.SysDept;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 系统部门Mapper接口
 *
 * @author system
 * @version 1.0.0
 * @since 2025-10-27
 */
@Mapper
public interface SysDeptMapper extends BaseMapper<SysDept> {

    /**
     * 根据父部门ID查询子部门列表
     *
     * @param parentId 父部门ID
     * @return 子部门列表
     */
    List<SysDept> selectChildrenByParentId(@Param("parentId") Long parentId);

    /**
     * 查询部门树形结构
     *
     * @return 部门树形结构列表
     */
    List<SysDept> selectDeptTree();

    /**
     * 根据部门ID查询部门信息及其子部门
     *
     * @param deptId 部门ID
     * @return 部门信息及其子部门
     */
    SysDept selectDeptAndChildren(@Param("deptId") Long deptId);

    /**
     * 查询是否存在子部门
     *
     * @param deptId 部门ID
     * @return 子部门数量
     */
    int selectChildrenCount(@Param("deptId") Long deptId);

    /**
     * 检查部门名称是否唯一
     *
     * @param deptName 部门名称
     * @param parentId 父部门ID
     * @param deptId 排除的部门ID
     * @return 重复数量
     */
    int checkDeptNameUnique(@Param("deptName") String deptName,
                           @Param("parentId") Long parentId,
                           @Param("deptId") Long deptId);

    /**
     * 检查部门编码是否唯一
     *
     * @param deptCode 部门编码
     * @param deptId 排除的部门ID
     * @return 重复数量
     */
    int checkDeptCodeUnique(@Param("deptCode") String deptCode,
                           @Param("deptId") Long deptId);

    /**
     * 根据角色ID查询部门列表
     *
     * @param roleId 角色ID
     * @return 部门列表
     */
    List<SysDept> selectDeptsByRoleId(@Param("roleId") Long roleId);

    /**
     * 根据用户ID查询部门信息
     *
     * @param userId 用户ID
     * @return 部门信息
     */
    SysDept selectDeptByUserId(@Param("userId") Long userId);
}