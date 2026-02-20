package com.mallmanagesystem.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mallmanagesystem.entity.OrgBusinessRatio;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

/**
 * 项目业态配比Mapper接口
 *
 * @author system
 * @version 1.0.0
 * @since 2026-02-14
 */
@Mapper
public interface OrgBusinessRatioMapper extends BaseMapper<OrgBusinessRatio> {

    /**
     * 获取项目业态配比列表（包含业态类型信息）
     *
     * @param orgId 项目ID
     * @param year  年度
     * @return 配比列表
     */
    List<OrgBusinessRatio> selectByOrgIdWithTypeInfo(@Param("orgId") Long orgId, @Param("year") Integer year);

    /**
     * 按业态统计项目下铺位面积和数量
     *
     * @param orgId 项目/门店ID（对应 asset_building.primary_dept_id）
     * @return 每条记录包含 businessTypeId, totalArea, totalCount
     */
    List<Map<String, Object>> selectShopStatsByOrg(@Param("orgId") Long orgId);

    /**
     * 统计项目下所有铺位的总面积和总数量
     */
    Map<String, Object> selectShopSummaryByOrg(@Param("orgId") Long orgId);

    /**
     * 物理删除指定项目和年度的配比记录（绕过逻辑删除，避免唯一索引冲突）
     */
    @Delete("DELETE FROM org_business_ratio WHERE org_id = #{orgId} AND year = #{year}")
    int physicalDeleteByOrgAndYear(@Param("orgId") Long orgId, @Param("year") Integer year);
}
