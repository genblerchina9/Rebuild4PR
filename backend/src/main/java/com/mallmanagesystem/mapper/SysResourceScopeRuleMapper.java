package com.mallmanagesystem.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mallmanagesystem.entity.SysResourceScopeRule;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 资源权限范围规则Mapper接口
 *
 * @author system
 * @version 1.0.0
 * @since 2025-10-31
 */
@Mapper
public interface SysResourceScopeRuleMapper extends BaseMapper<SysResourceScopeRule> {

    /**
     * 根据资源类型和权限范围类型查询规则
     *
     * @param resourceType 资源类型
     * @param scopeType 权限范围类型
     * @return 权限规则列表
     */
    @Select("SELECT * FROM sys_resource_scope_rule WHERE " +
            "resource_type = #{resourceType} AND scope_type = #{scopeType} AND status = 1 " +
            "ORDER BY priority DESC")
    List<SysResourceScopeRule> selectByResourceTypeAndScope(@Param("resourceType") String resourceType,
                                                          @Param("scopeType") Integer scopeType);

    /**
     * 根据资源类型查询所有规则
     *
     * @param resourceType 资源类型
     * @return 权限规则列表
     */
    @Select("SELECT * FROM sys_resource_scope_rule WHERE " +
            "resource_type = #{resourceType} AND status = 1 " +
            "ORDER BY scope_type, priority DESC")
    List<SysResourceScopeRule> selectByResourceType(@Param("resourceType") String resourceType);

    /**
     * 查询所有启用的规则
     *
     * @return 权限规则列表
     */
    @Select("SELECT * FROM sys_resource_scope_rule WHERE status = 1 ORDER BY resource_type, scope_type, priority DESC")
    List<SysResourceScopeRule> selectAllEnabled();

    /**
     * 根据优先级查询最高优先级的规则
     *
     * @param resourceType 资源类型
     * @param scopeType 权限范围类型
     * @return 权限规则
     */
    @Select("SELECT * FROM sys_resource_scope_rule WHERE " +
            "resource_type = #{resourceType} AND scope_type = #{scopeType} AND status = 1 " +
            "ORDER BY priority DESC LIMIT 1")
    SysResourceScopeRule selectHighestPriorityRule(@Param("resourceType") String resourceType,
                                                     @Param("scopeType") Integer scopeType);

    /**
     * 查询系统规则
     *
     * @return 系统规则列表
     */
    @Select("SELECT * FROM sys_resource_scope_rule WHERE is_system_rule = 1 AND status = 1")
    List<SysResourceScopeRule> selectSystemRules();

    /**
     * 查询自定义规则
     *
     * @return 自定义规则列表
     */
    @Select("SELECT * FROM sys_resource_scope_rule WHERE is_system_rule = 0 AND status = 1")
    List<SysResourceScopeRule> selectCustomRules();

    /**
     * 检查规则是否存在
     *
     * @param resourceType 资源类型
     * @param scopeType 权限范围类型
     * @return 是否存在
     */
    @Select("SELECT COUNT(1) FROM sys_resource_scope_rule WHERE " +
            "resource_type = #{resourceType} AND scope_type = #{scopeType} AND status = 1")
    int checkRuleExists(@Param("resourceType") String resourceType,
                       @Param("scopeType") Integer scopeType);

    /**
     * 根据资源类型获取所有支持的权限范围类型
     *
     * @param resourceType 资源类型
     * @return 权限范围类型列表
     */
    @Select("SELECT DISTINCT scope_type FROM sys_resource_scope_rule WHERE " +
            "resource_type = #{resourceType} AND status = 1 ORDER BY scope_type")
    List<Integer> selectSupportedScopeTypes(@Param("resourceType") String resourceType);
}