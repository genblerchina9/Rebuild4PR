package com.mallmanagesystem.self.service;

import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.self.dto.SelfPurchaseOrderDTO;
import com.mallmanagesystem.self.dto.SelfPurchaseOrderQueryDTO;
import com.mallmanagesystem.self.vo.SelfPurchaseOrderVO;

/**
 * 自营采购订单 Service 接口
 *
 * @author system
 * @since 2026-05-04
 */
public interface ISelfPurchaseOrderService {

    Result<Long> create(SelfPurchaseOrderDTO dto);

    Result<Void> update(SelfPurchaseOrderDTO dto);

    Result<Void> delete(Long id);

    Result<SelfPurchaseOrderVO> detail(Long id);

    Result<PageResult<SelfPurchaseOrderVO>> page(SelfPurchaseOrderQueryDTO dto);

    Result<Void> submit(Long id);

    Result<Void> approve(Long id);

    Result<Void> reject(Long id);
}
