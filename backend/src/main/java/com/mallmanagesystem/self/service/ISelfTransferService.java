package com.mallmanagesystem.self.service;

import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.self.dto.SelfTransferDTO;
import com.mallmanagesystem.self.dto.SelfTransferQueryDTO;
import com.mallmanagesystem.self.vo.SelfTransferVO;

/**
 * 自营库存调拨 Service 接口
 *
 * @author system
 * @since 2026-05-04
 */
public interface ISelfTransferService {

    /**
     * 创建调拨单
     *
     * @param dto 调拨单DTO
     * @return 调拨单ID
     */
    Result<Long> create(SelfTransferDTO dto);

    /**
     * 修改调拨单
     *
     * @param dto 调拨单DTO
     * @return 无返回
     */
    Result<Void> update(SelfTransferDTO dto);

    /**
     * 删除调拨单
     *
     * @param id 调拨单ID
     * @return 无返回
     */
    Result<Void> delete(Long id);

    /**
     * 调拨单详情
     *
     * @param id 调拨单ID
     * @return 调拨单VO
     */
    Result<SelfTransferVO> detail(Long id);

    /**
     * 分页查询调拨单
     *
     * @param dto 查询条件
     * @return 分页结果
     */
    Result<PageResult<SelfTransferVO>> page(SelfTransferQueryDTO dto);

    /**
     * 确认调拨单（出库）
     *
     * @param id 调拨单ID
     * @return 无返回
     */
    Result<Void> confirm(Long id);

    /**
     * 发运调拨单（在途）
     *
     * @param id 调拨单ID
     * @return 无返回
     */
    Result<Void> ship(Long id);

    /**
     * 接收调拨单（入库）
     *
     * @param id 调拨单ID
     * @return 无返回
     */
    Result<Void> receive(Long id);

    /**
     * 取消调拨单
     *
     * @param id 调拨单ID
     * @return 无返回
     */
    Result<Void> cancel(Long id);
}
