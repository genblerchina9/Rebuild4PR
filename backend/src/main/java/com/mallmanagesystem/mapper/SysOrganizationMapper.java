package com.mallmanagesystem.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mallmanagesystem.entity.SysOrganization;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 组织架构Mapper接口
 *
 * @author system
 * @version 1.0.0
 * @since 2025-10-28
 */
@Mapper
public interface SysOrganizationMapper extends BaseMapper<SysOrganization> {

    /**
     * 根据父组织ID查询子组织
     */
    List<SysOrganization> selectChildrenByParentId(@Param("parentId") Long parentId);

    /**
     * 根据组织路径查询组织
     */
    List<SysOrganization> selectByOrgPath(@Param("orgPath") String orgPath);

    /**
     * 根据组织层级查询组织
     */
    List<SysOrganization> selectByOrgLevel(@Param("orgLevel") Integer orgLevel);

    /**
     * 统计组织层级数量
     */
    List<SysOrganization> selectOrgLevelStatistics();

    /**
     * 递归查询所有子组织ID
     */
    List<Long> selectAllChildOrgIds(@Param("orgId") Long orgId);

    /**
     * 检查组织是否存在子组织
     */
    int countChildrenByParentId(@Param("parentId") Long parentId);

    /**
     * 检查组织编码是否存在
     */
    int countByOrgCode(@Param("orgCode") String orgCode, @Param("excludeId") Long excludeId);

    /**
     * 检查组织名称是否存在（在同一父组织下）
     */
    int countByOrgName(@Param("orgName") String orgName, @Param("parentId") Long parentId, @Param("excludeId") Long excludeId);

    /**
     * 批量更新组织状态
     */
    int updateStatusBatch(@Param("orgIds") List<Long> orgIds, @Param("status") Integer status);

    /**
     * 根据用户ID查询可访问的组织
     */
    List<SysOrganization> selectOrgsByUserId(@Param("userId") Long userId);

    /**
     * 查询指定组织下的用户数量
     */
    int countUsersByOrgId(@Param("orgId") Long orgId);
}