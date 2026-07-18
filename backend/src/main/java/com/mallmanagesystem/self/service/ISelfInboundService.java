package com.mallmanagesystem.self.service;

import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.self.dto.SelfInboundDTO;
import com.mallmanagesystem.self.dto.SelfInboundQueryDTO;
import com.mallmanagesystem.self.vo.SelfInboundVO;

/**
 * 自营采购入库 Service 接口
 *
 * @author system
 * @since 2026-05-04
 */
public interface ISelfInboundService {

    /**
     * 创建入库单
     */
    Result<Long> create(SelfInboundDTO dto);

    /**
     * 修改入库单
     */
    Result<Void> update(SelfInboundDTO dto);

    /**
     * 删除入库单
     */
    Result<Void> delete(Long id);

    /**
     * 入库单详情
     */
    Result<SelfInboundVO> detail(Long id);

    /**
     * 入库单分页查询
     */
    Result<PageResult<SelfInboundVO>> page(SelfInboundQueryDTO dto);

    /**
     * 确认入库（触发库存更新、批次生成、应付账单生成）
     */
    Result<Void> confirm(Long id);

    /**
     * 提交审核（DRAFT → APPROVED）
     */
    Result<Void> submit(Long id);

    /**
     * 取消入库（APPROVED → CANCELLED）
     */
    Result<Void> cancel(Long id);
}
