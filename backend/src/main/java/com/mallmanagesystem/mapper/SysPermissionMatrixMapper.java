package com.mallmanagesystem.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mallmanagesystem.entity.SysPermissionMatrix;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 权限矩阵Mapper接口
 *
 * @author system
 * @version 1.0.0
 * @since 2025-10-31
 */
@Mapper
public interface SysPermissionMatrixMapper extends BaseMapper<SysPermissionMatrix> {

    /**
     * 根据用户ID查询权限矩阵配置
     *
     * @param userId 用户ID
     * @return 权限矩阵配置列表
     */
    @Select("SELECT * FROM sys_permission_matrix WHERE subject_type = 'USER' AND subject_id = #{userId} AND status = 1")
    List<SysPermissionMatrix> selectByUserId(@Param("userId") Long userId);

    /**
     * 根据角色ID查询权限矩阵配置
     *
     * @param roleId 角色ID
     * @return 权限矩阵配置列表
     */
    @Select("SELECT * FROM sys_permission_matrix WHERE subject_type = 'ROLE' AND subject_id = #{roleId} AND status = 1")
    List<SysPermissionMatrix> selectByRoleId(@Param("roleId") Long roleId);

    /**
     * 根据用户ID和角色ID列表查询权限矩阵配置
     *
     * @param userId 用户ID
     * @param roleIds 角色ID列表
     * @return 权限矩阵配置列表
     */
    @Select("<script>" +
            "SELECT * FROM sys_permission_matrix WHERE " +
            "(subject_type = 'USER' AND subject_id = #{userId}) OR " +
            "(subject_type = 'ROLE' AND subject_id IN " +
            "<foreach collection='roleIds' item='roleId' open='(' separator=',' close=')'>" +
            "#{roleId}" +
            "</foreach>" +
            ") AND status = 1" +
            "</script>")
    List<SysPermissionMatrix> selectByUserIdAndRoleIds(@Param("userId") Long userId, @Param("roleIds") List<Long> roleIds);

    /**
     * 根据用户ID、资源类型和操作类型查询权限配置
     *
     * @param userId 用户ID
     * @param roleIds 角色ID列表
     * @param resourceType 资源类型
     * @param operationType 操作类型
     * @return 权限矩阵配置列表
     */
    @Select("<script>" +
            "SELECT * FROM sys_permission_matrix WHERE " +
            "(subject_type = 'USER' AND subject_id = #{userId}) OR " +
            "(subject_type = 'ROLE' AND subject_id IN " +
            "<foreach collection='roleIds' item='roleId' open='(' separator=',' close=')'>" +
            "#{roleId}" +
            "</foreach>" +
            ") AND resource_type = #{resourceType} " +
            "AND operation_type = #{operationType} " +
            "AND status = 1 " +
            "ORDER BY " +
            "CASE subject_type " +
            "WHEN 'USER' THEN 1 " +
            "WHEN 'ROLE' THEN 2 " +
            "ELSE 3 END" +
            "</script>")
    List<SysPermissionMatrix> selectByUserAndResourceOperation(@Param("userId") Long userId,
                                                           @Param("roleIds") List<Long> roleIds,
                                                           @Param("resourceType") String resourceType,
                                                           @Param("operationType") String operationType);

    /**
     * 批量删除用户权限矩阵配置
     *
     * @param userId 用户ID
     * @return 删除数量
     */
    @Select("DELETE FROM sys_permission_matrix WHERE subject_type = 'USER' AND subject_id = #{userId}")
    int deleteByUserId(@Param("userId") Long userId);

    /**
     * 批量删除角色权限矩阵配置
     *
     * @param roleId 角色ID
     * @return 删除数量
     */
    @Select("DELETE FROM sys_permission_matrix WHERE subject_type = 'ROLE' AND subject_id = #{roleId}")
    int deleteByRoleId(@Param("roleId") Long roleId);

    /**
     * 检查权限矩阵配置是否存在
     *
     * @param subjectType 主体类型
     * @param subjectId 主体ID
     * @param resourceType 资源类型
     * @param operationType 操作类型
     * @return 是否存在
     */
    @Select("SELECT COUNT(1) FROM sys_permission_matrix WHERE " +
            "subject_type = #{subjectType} AND subject_id = #{subjectId} " +
            "AND resource_type = #{resourceType} AND operation_type = #{operationType} AND status = 1")
    int checkPermissionExists(@Param("subjectType") String subjectType,
                              @Param("subjectId") Long subjectId,
                              @Param("resourceType") String resourceType,
                              @Param("operationType") String operationType);

    /**
     * 根据资源类型查询所有启用的权限配置
     *
     * @param resourceType 资源类型
     * @return 权限矩阵配置列表
     */
    @Select("SELECT * FROM sys_permission_matrix WHERE resource_type = #{resourceType} AND status = 1")
    List<SysPermissionMatrix> selectByResourceType(@Param("resourceType") String resourceType);
}