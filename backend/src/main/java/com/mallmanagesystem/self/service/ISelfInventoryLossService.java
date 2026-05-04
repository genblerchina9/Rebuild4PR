package com.mallmanagesystem.self.service;

import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.self.dto.SelfInventoryLossDTO;
import com.mallmanagesystem.self.dto.SelfInventoryLossQueryDTO;
import com.mallmanagesystem.self.vo.SelfInventoryLossVO;

/**
 * 自营库存损溢管理 Service 接口
 *
 * @author system
 * @since 2026-05-04
 */
public interface ISelfInventoryLossService {

    /**
     * 创建损溢单
     *
     * @param dto 损溢单 DTO
     * @return 损溢单ID
     */
    Result<Long> create(SelfInventoryLossDTO dto);

    /**
     * 查询损溢单详情
     *
     * @param id 损溢单ID
     * @return 损溢单VO
     */
    Result<SelfInventoryLossVO> detail(Long id);

    /**
     * 分页查询损溢单
     *
     * @param dto 查询条件
     * @return 分页结果
     */
    Result<PageResult<SelfInventoryLossVO>> page(SelfInventoryLossQueryDTO dto);

    /**
     * 确认损溢单（触发库存增减）
     *
     * @param id 损溢单ID
     * @return 操作结果
     */
    Result<Void> confirm(Long id);

    /**
     * 删除损溢单（仅草稿状态）
     *
     * @param id 损溢单ID
     * @return 操作结果
     */
    Result<Void> delete(Long id);
}
