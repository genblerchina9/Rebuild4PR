package com.mallmanagesystem.self.service;

import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.self.dto.SelfPurchaseContractDTO;
import com.mallmanagesystem.self.dto.SelfPurchaseContractQueryDTO;
import com.mallmanagesystem.self.vo.SelfPurchaseContractVO;

/**
 * 自营采购合同 Service 接口
 *
 * @author system
 * @since 2026-05-04
 */
public interface ISelfPurchaseContractService {

    Result<Long> create(SelfPurchaseContractDTO dto);

    Result<Void> update(SelfPurchaseContractDTO dto);

    Result<Void> delete(Long id);

    Result<SelfPurchaseContractVO> detail(Long id);

    Result<PageResult<SelfPurchaseContractVO>> page(SelfPurchaseContractQueryDTO dto);

    Result<Void> submit(Long id);

    Result<Void> cancel(Long id);
}
