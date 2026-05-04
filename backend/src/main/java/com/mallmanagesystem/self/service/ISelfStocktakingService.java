package com.mallmanagesystem.self.service;

import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.self.dto.SelfStocktakingDTO;
import com.mallmanagesystem.self.dto.SelfStocktakingItemDTO;
import com.mallmanagesystem.self.dto.SelfStocktakingQueryDTO;
import com.mallmanagesystem.self.vo.SelfStocktakingVO;

import java.util.List;

/**
 * 自营库存盘点 Service 接口
 *
 * @author system
 * @since 2026-05-04
 */
public interface ISelfStocktakingService {

    /**
     * 创建盘点单
     *
     * @param dto 盘点单 DTO
     * @return 盘点单ID
     */
    Result<Long> create(SelfStocktakingDTO dto);

    /**
     * 修改盘点单（仅草稿状态）
     *
     * @param dto 盘点单 DTO
     * @return 操作结果
     */
    Result<Void> update(SelfStocktakingDTO dto);

    /**
     * 删除盘点单（仅草稿状态）
     *
     * @param id 盘点单ID
     * @return 操作结果
     */
    Result<Void> delete(Long id);

    /**
     * 查询盘点单详情
     *
     * @param id 盘点单ID
     * @return 盘点单VO
     */
    Result<SelfStocktakingVO> detail(Long id);

    /**
     * 分页查询盘点单
     *
     * @param dto 查询条件
     * @return 分页结果
     */
    Result<PageResult<SelfStocktakingVO>> page(SelfStocktakingQueryDTO dto);

    /**
     * 录入实盘数量
     *
     * @param id    盘点单ID
     * @param items 明细列表（包含实盘数量）
     * @return 操作结果
     */
    Result<Void> recordActual(Long id, List<SelfStocktakingItemDTO> items);

    /**
     * 提交盘点单（启动审批流程）
     *
     * @param id 盘点单ID
     * @return 操作结果
     */
    Result<Void> submit(Long id);

    /**
     * 调整库存（审批通过后调用）
     *
     * @param id 盘点单ID
     * @return 操作结果
     */
    Result<Void> adjustStock(Long id);

    /**
     * 取消盘点单
     *
     * @param id 盘点单ID
     * @return 操作结果
     */
    Result<Void> cancel(Long id);
}
