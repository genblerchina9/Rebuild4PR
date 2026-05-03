package com.mallmanagesystem.joint.service;

import com.mallmanagesystem.joint.entity.JointSettlement;
import com.mallmanagesystem.workflow.dto.ProcessProgressDTO;

public interface ISettlementApprovalService {

    JointSettlement submitSettlementApproval(Long settlementId);

    boolean canSubmitApproval(Long settlementId);

    ProcessProgressDTO getApprovalProgress(Long settlementId);

    boolean isInApproval(Long settlementId);
}
