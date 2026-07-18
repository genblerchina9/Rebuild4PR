package com.mallmanagesystem.self.service;

import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.self.dto.SelfPurchaseContractDTO;
import com.mallmanagesystem.self.dto.SelfPurchaseContractQueryDTO;
import com.mallmanagesystem.self.dto.SelfPurchaseContractTerminateDTO;
import com.mallmanagesystem.self.entity.SelfPurchaseContractItem;
import com.mallmanagesystem.self.vo.SelfPurchaseContractItemVO;
import com.mallmanagesystem.self.vo.SelfPurchaseContractVO;
import com.mallmanagesystem.vo.ContractChainVO;

import java.util.List;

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

    Result<Void> withdraw(Long id);

    Result<List<SelfPurchaseContractItemVO>> getItemsByProduct(Long productId);

    List<SelfPurchaseContractItem> getItemsByContractId(Long contractId);

    Result<SelfPurchaseContractVO> renewContract(Long contractId);

    Result<SelfPurchaseContractVO> amendContract(Long contractId);

    Result<Void> terminateContract(Long contractId, SelfPurchaseContractTerminateDTO dto);

    Result<ContractChainVO> getContractChain(Long contractId);

    Result<List<SelfPurchaseContractVO>> getActiveContracts();
}
