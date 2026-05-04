package com.mallmanagesystem.joint.service;

import com.mallmanagesystem.joint.entity.BusinessSettlement;
import com.mallmanagesystem.workflow.dto.ProcessProgressDTO;

public interface ISettlementApprovalService {

    BusinessSettlement submitSettlementApproval(Long settlementId);

    boolean canSubmitApproval(Long settlementId);

    ProcessProgressDTO getApprovalProgress(Long settlementId);

    boolean isInApproval(Long settlementId);
}
