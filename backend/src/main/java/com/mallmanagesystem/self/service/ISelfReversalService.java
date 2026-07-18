package com.mallmanagesystem.self.service;

import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.self.vo.SelfInboundVO;

import java.util.Map;

/**
 * 采购入库冲红 Service 接口
 *
 * @author system
 * @since 2026-05-13
 */
public interface ISelfReversalService {

    /**
     * 分页查询可冲红的入库单（已确认、无冲红记录、批次完整）
     */
    Result<PageResult<SelfInboundVO>> pageReversible(Map<String, Object> params);

    /**
     * 分页查询冲红单列表
     */
    Result<PageResult<SelfInboundVO>> pageReversals(Map<String, Object> params);

    /**
     * 获取原始入库单详情（含批次校验信息）
     */
    Result<SelfInboundVO> getOriginalDetail(Long inboundId);

    /**
     * 创建冲红单（草稿）
     *
     * @param originalInboundId 原始入库单ID
     * @param reason            冲红原因
     * @return 冲红单ID
     */
    Result<Long> createReversal(Long originalInboundId, String reason);

    /**
     * 确认冲红（执行库存扣减、批次取消）
     */
    Result<Void> confirmReversal(Long reversalInboundId);

    /**
     * 取消冲红单
     */
    Result<Void> cancelReversal(Long reversalInboundId);
}
