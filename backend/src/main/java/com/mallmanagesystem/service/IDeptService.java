package com.mallmanagesystem.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.mallmanagesystem.entity.SysDept;

import java.util.List;

/**
 * 部门管理服务接口
 *
 * @author system
 * @version 1.0.0
 * @since 2025-10-27
 */
public interface IDeptService extends IService<SysDept> {

    /**
     * 查询部门列表
     *
     * @return 部门列表
     */
    List<SysDept> listDepts();

    /**
     * 查询部门树形结构
     *
     * @return 部门树形结构列表
     */
    List<SysDept> listDeptTree();

    /**
     * 根据部门ID查询部门信息
     *
     * @param deptId 部门ID
     * @return 部门信息
     */
    SysDept getDeptById(Long deptId);

    /**
     * 根据父部门ID查询子部门列表
     *
     * @param parentId 父部门ID
     * @return 子部门列表
     */
    List<SysDept> listChildrenByParentId(Long parentId);

    /**
     * 新增部门
     *
     * @param dept 部门信息
     * @return 是否成功
     */
    boolean createDept(SysDept dept);

    /**
     * 修改部门
     *
     * @param dept 部门信息
     * @return 是否成功
     */
    boolean updateDept(SysDept dept);

    /**
     * 删除部门
     *
     * @param deptId 部门ID
     * @return 是否成功
     */
    boolean deleteDeptById(Long deptId);

    /**
     * 批量删除部门
     *
     * @param deptIds 部门ID列表
     * @return 成功删除数量
     */
    int deleteDeptsByIds(List<Long> deptIds);

    /**
     * 更新部门状态
     *
     * @param deptId 部门ID
     * @param status 状态
     * @return 是否成功
     */
    boolean updateDeptStatus(Long deptId, Integer status);

    /**
     * 检查部门名称是否唯一
     *
     * @param deptName 部门名称
     * @param parentId 父部门ID
     * @param deptId 排除的部门ID
     * @return 是否唯一（true=唯一，false=不唯一）
     */
    boolean checkDeptNameUnique(String deptName, Long parentId, Long deptId);

    /**
     * 检查部门编码是否唯一
     *
     * @param deptCode 部门编码
     * @param deptId 排除的部门ID
     * @return 是否唯一（true=唯一，false=不唯一）
     */
    boolean checkDeptCodeUnique(String deptCode, Long deptId);

    /**
     * 检查是否存在子部门
     *
     * @param deptId 部门ID
     * @return 是否存在子部门
     */
    boolean hasChildren(Long deptId);

    /**
     * 检查部门下是否存在用户
     *
     * @param deptId 部门ID
     * @return 是否存在用户
     */
    boolean checkDeptExistUser(Long deptId);

    /**
     * 根据角色ID查询部门列表
     *
     * @param roleId 角色ID
     * @return 部门列表
     */
    List<SysDept> listDeptsByRoleId(Long roleId);

    /**
     * 根据用户ID查询部门信息
     *
     * @param userId 用户ID
     * @return 部门信息
     */
    SysDept getDeptByUserId(Long userId);

    /**
     * 根据组织ID查询部门树形结构
     *
     * @param orgId 组织ID
     * @return 该组织下的部门树形结构
     */
    List<SysDept> listDeptTreeByOrgId(Long orgId);

    /**
     * 构建部门树形结构
     *
     * @param depts 部门列表
     * @return 部门树形结构
     */
    List<SysDept> buildDeptTree(List<SysDept> depts);
}