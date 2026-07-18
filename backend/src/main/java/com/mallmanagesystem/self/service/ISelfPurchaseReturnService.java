package com.mallmanagesystem.self.service;

import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.self.dto.SelfPurchaseReturnDTO;
import com.mallmanagesystem.self.dto.SelfPurchaseReturnQueryDTO;
import com.mallmanagesystem.self.vo.SelfPurchaseReturnVO;

/**
 * 自营采购退货 Service 接口
 *
 * @author system
 * @since 2026-05-04
 */
public interface ISelfPurchaseReturnService {

    /**
     * 创建退货单
     *
     * @param dto 退货单DTO
     * @return 退货单ID
     */
    Result<Long> create(SelfPurchaseReturnDTO dto);

    /**
     * 查询退货单详情
     *
     * @param id 退货单ID
     * @return 退货单详情VO
     */
    Result<SelfPurchaseReturnVO> detail(Long id);

    /**
     * 分页查询退货单
     *
     * @param dto 查询条件DTO
     * @return 分页结果
     */
    Result<PageResult<SelfPurchaseReturnVO>> page(SelfPurchaseReturnQueryDTO dto);

    /**
     * 确认退货（减少库存 + 生成红字应付账单）
     *
     * @param id 退货单ID
     * @return 操作结果
     */
    Result<Void> confirm(Long id);

    /**
     * 提交审核（DRAFT → APPROVED）
     */
    Result<Void> submit(Long id);

    /**
     * 取消退货单（APPROVED → CANCELLED）
     */
    Result<Void> cancel(Long id);

    /**
     * 删除退货单（仅草稿状态）
     *
     * @param id 退货单ID
     * @return 操作结果
     */
    Result<Void> delete(Long id);
}
