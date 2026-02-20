package com.mallmanagesystem.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.mallmanagesystem.entity.OrgBusinessRatio;

import java.util.List;
import java.util.Map;

/**
 * 项目业态配比Service接口
 *
 * @author system
 * @version 1.0.0
 * @since 2026-02-14
 */
public interface IOrgBusinessRatioService extends IService<OrgBusinessRatio> {

    /**
     * 获取项目业态配比列表
     *
     * @param orgId 项目ID
     * @param year  年度（可选）
     * @return 配比列表
     */
    List<OrgBusinessRatio> getRatiosByOrgId(Long orgId, Integer year);

    /**
     * 获取配比详情
     *
     * @param id 配比ID
     * @return 配比信息
     */
    OrgBusinessRatio getRatioById(Long id);

    /**
     * 创建业态配比
     *
     * @param ratio 配比信息
     * @return 是否成功
     */
    boolean createRatio(OrgBusinessRatio ratio);

    /**
     * 更新业态配比
     *
     * @param ratio 配比信息
     * @return 是否成功
     */
    boolean updateRatio(OrgBusinessRatio ratio);

    /**
     * 删除业态配比
     *
     * @param id 配比ID
     * @return 是否成功
     */
    boolean deleteRatio(Long id);

    /**
     * 批量保存业态配比
     *
     * @param orgId  项目ID
     * @param year   年度
     * @param ratios 配比列表
     * @return 是否成功
     */
    boolean batchSaveRatios(Long orgId, Integer year, List<OrgBusinessRatio> ratios);

    /**
     * 初始化项目业态配比（根据一级业态类型创建默认配比）
     *
     * @param orgId 项目ID
     * @param year  年度
     * @return 是否成功
     */
    boolean initRatiosForOrg(Long orgId, Integer year);

    /**
     * 更新实际占比统计
     *
     * @param orgId 项目ID
     * @param year  年度
     * @return 是否成功
     */
    boolean updateCurrentRatios(Long orgId, Integer year);

    /**
     * 获取项目下所有铺位的汇总统计（总面积、总数量）
     *
     * @param orgId 项目ID
     * @return 包含 totalArea 和 totalCount 的 Map
     */
    Map<String, Object> getShopSummary(Long orgId);
}
