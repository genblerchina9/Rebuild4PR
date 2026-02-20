package com.mallmanagesystem.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.mallmanagesystem.entity.MerchantRenovation;

import java.util.Map;

/**
 * 装修管理服务接口
 *
 * @author system
 * @since 2026-02-15
 */
public interface IRenovationService extends IService<MerchantRenovation> {

    /**
     * 分页查询装修记录（含关联信息）
     *
     * @param page 分页参数
     * @param query 查询条件实体
     * @param keyword 关键字搜索
     * @return 分页结果
     */
    IPage<MerchantRenovation> selectPage(Page<MerchantRenovation> page, MerchantRenovation query, String keyword);

    /**
     * 创建装修申请
     *
     * @param renovation 装修实体
     */
    void createRenovation(MerchantRenovation renovation);

    /**
     * 许可装修（APPLIED -> PERMITTED）
     *
     * @param id 装修记录ID
     * @param permitBy 许可人
     */
    void permit(Long id, String permitBy);

    /**
     * 开始施工（PERMITTED -> IN_PROGRESS）
     *
     * @param id 装修记录ID
     */
    void startWork(Long id);

    /**
     * 完成施工（IN_PROGRESS -> COMPLETED）
     *
     * @param id 装修记录ID
     */
    void completeWork(Long id);

    /**
     * 验收（COMPLETED -> ACCEPTED 或 REJECTED）
     *
     * @param id 装修记录ID
     * @param acceptanceBy 验收人
     * @param result 验收结果：PASSED / FAILED
     * @param remark 验收备注
     */
    void accept(Long id, String acceptanceBy, String result, String remark);

    /**
     * 获取按状态分组的统计数据
     *
     * @return 状态 -> 数量 的映射
     */
    Map<String, Long> getStatistics();
}
