package com.mallmanagesystem.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mallmanagesystem.entity.ResourceDepartmentManager;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 资源管辖关系Mapper接口
 *
 * @author system
 * @version 1.0.0
 * @since 2025-01-29
 */
@Mapper
public interface ResourceDepartmentManagerMapper extends BaseMapper<ResourceDepartmentManager> {

    /**
     * 分页查询资源管辖关系
     */
    IPage<ResourceDepartmentManager> selectResourceDepartmentPage(Page<ResourceDepartmentManager> page,
                                                              @Param("resourceType") String resourceType,
                                                              @Param("resourceId") Long resourceId,
                                                              @Param("departmentId") Long departmentId,
                                                              @Param("status") Integer status);

    /**
     * 根据资源类型和资源ID获取管辖部门列表
     */
    @Select("SELECT rdm.*, d.dept_name, d.dept_code FROM resource_department_manager rdm " +
            "LEFT JOIN sys_dept d ON rdm.department_id = d.id " +
            "WHERE rdm.resource_type = #{resourceType} AND rdm.resource_id = #{resourceId} " +
            "AND rdm.status = 1 AND rdm.deleted = 0 " +
            "ORDER BY rdm.create_time DESC")
    List<ResourceDepartmentManager> selectDepartmentsByResource(@Param("resourceType") String resourceType,
                                                               @Param("resourceId") Long resourceId);

    /**
     * 根据部门ID获取管辖的资源列表
     */
    @Select("SELECT rdm.* FROM resource_department_manager rdm " +
            "WHERE rdm.department_id = #{departmentId} " +
            "AND (#{resourceType} IS NULL OR rdm.resource_type = #{resourceType}) " +
            "AND rdm.status = 1 AND rdm.deleted = 0 " +
            "ORDER BY rdm.resource_type, rdm.create_time DESC")
    List<ResourceDepartmentManager> selectResourcesByDepartment(@Param("departmentId") Long departmentId,
                                                               @Param("resourceType") String resourceType);

    /**
     * 检查管辖关系是否已存在
     */
    @Select("SELECT COUNT(1) FROM resource_department_manager " +
            "WHERE resource_type = #{resourceType} AND resource_id = #{resourceId} " +
            "AND department_id = #{departmentId} AND deleted = 0")
    int checkManagerExists(@Param("resourceType") String resourceType,
                           @Param("resourceId") Long resourceId,
                           @Param("departmentId") Long departmentId);

    /**
     * 获取用户可访问的资源ID列表
     */
    @Select("SELECT DISTINCT rdm.resource_id " +
            "FROM resource_department_manager rdm " +
            "JOIN sys_user u ON u.dept_id = rdm.department_id " +
            "WHERE u.id = #{userId} AND rdm.resource_type = #{resourceType} " +
            "AND rdm.status = 1 AND rdm.deleted = 0 " +
            "UNION " +
            "SELECT DISTINCT urp.resource_id " +
            "FROM user_resource_permission urp " +
            "WHERE urp.user_id = #{userId} AND urp.resource_type = #{resourceType} " +
            "AND urp.permission_type = #{permissionType} AND urp.status = 1")
    List<Long> selectUserAccessibleResources(@Param("userId") Long userId,
                                            @Param("resourceType") String resourceType,
                                            @Param("permissionType") String permissionType);

    /**
     * 获取部门管辖统计信息
     */
    @Select("SELECT " +
            "COUNT(*) as total_count, " +
            "SUM(CASE WHEN resource_type = 'BUILDING' THEN 1 ELSE 0 END) as building_count, " +
            "SUM(CASE WHEN resource_type = 'FLOOR' THEN 1 ELSE 0 END) as floor_count, " +
            "SUM(CASE WHEN resource_type = 'SHOP' THEN 1 ELSE 0 END) as shop_count, " +
            "SUM(CASE WHEN resource_type = 'ADVERTISING' THEN 1 ELSE 0 END) as advertising_count, " +
            "SUM(CASE WHEN resource_type = 'SHARED_SPACE' THEN 1 ELSE 0 END) as shared_space_count " +
            "FROM resource_department_manager " +
            "WHERE department_id = #{departmentId} AND status = 1 AND deleted = 0")
    java.util.Map<String, Object> selectDepartmentManageStats(@Param("departmentId") Long departmentId);
}