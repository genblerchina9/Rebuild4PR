package com.mallmanagesystem.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.mallmanagesystem.entity.ResourceDepartmentManager;
import com.mallmanagesystem.common.PageResult;

import java.util.List;

/**
 * 资源管辖关系服务接口
 *
 * @author system
 * @version 1.0.0
 * @since 2025-01-29
 */
public interface IResourceDepartmentService extends IService<ResourceDepartmentManager> {

    /**
     * 分页查询资源管辖关系
     *
     * @param resourceType 资源类型
     * @param resourceId   资源ID
     * @param departmentId 部门ID
     * @param status        状态
     * @param page          页码
     * @param size          每页大小
     * @return 分页结果
     */
    PageResult<ResourceDepartmentManager> getResourceDepartmentPage(String resourceType, Long resourceId,
                                                                    Long departmentId, Integer status,
                                                                    Integer page, Integer size);

    /**
     * 根据资源类型和资源ID获取管辖部门列表
     *
     * @param resourceType 资源类型
     * @param resourceId   资源ID
     * @return 管辖部门列表
     */
    List<ResourceDepartmentManager> getDepartmentsByResource(String resourceType, Long resourceId);

    /**
     * 根据部门ID获取管辖的资源列表
     *
     * @param departmentId 部门ID
     * @param resourceType  资源类型（可选）
     * @return 管辖的资源列表
     */
    List<ResourceDepartmentManager> getResourcesByDepartment(Long departmentId, String resourceType);

    /**
     * 分配资源管辖权限
     *
     * @param manager 管辖关系
     * @return 是否成功
     */
    boolean assignResourceManager(ResourceDepartmentManager manager);

    /**
     * 批量分配资源管辖权限
     *
     * @param managers 管辖关系列表
     * @return 是否成功
     */
    boolean assignResourceManagersBatch(List<ResourceDepartmentManager> managers);

    /**
     * 取消资源管辖权限
     *
     * @param id 管辖关系ID
     * @return 是否成功
     */
    boolean cancelResourceManager(Long id);

    /**
     * 检查用户是否对资源有管辖权限
     *
     * @param userId       用户ID
     * @param resourceType 资源类型
     * @param resourceId   资源ID
     * @return 是否有权限
     */
    boolean hasResourcePermission(Long userId, String resourceType, Long resourceId);

    /**
     * 检查用户是否对资源有指定操作权限
     *
     * @param userId         用户ID
     * @param resourceType   资源类型
     * @param resourceId     资源ID
     * @param permissionType 权限类型
     * @return 是否有权限
     */
    boolean hasResourcePermission(Long userId, String resourceType, Long resourceId, String permissionType);

    /**
     * 获取用户可访问的资源ID列表
     *
     * @param userId       用户ID
     * @param resourceType 资源类型
     * @return 资源ID列表
     */
    List<Long> getUserAccessibleResources(Long userId, String resourceType);

    /**
     * 更新管辖状态
     *
     * @param id     管辖关系ID
     * @param status 状态
     * @return 是否成功
     */
    boolean updateManagerStatus(Long id, Integer status);

    /**
     * 获取部门管辖统计信息
     *
     * @param departmentId 部门ID
     * @return 统计信息
     */
    java.util.Map<String, Object> getDepartmentManageStats(Long departmentId);
}