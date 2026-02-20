package com.mallmanagesystem.service;

/**
 * 合同审批服务 - 审批流程桩接口
 * 当前为桩实现，直接变更合同状态；后续对接工作流引擎时替换实现
 *
 * @author system
 * @version 1.0.0
 * @since 2026-02-15
 */
public interface IContractApprovalService {

    /**
     * 提交合同审批（DRAFT -> PENDING）
     *
     * @param contractId  合同ID
     * @param submitterId 提交人ID
     * @return 是否提交成功
     */
    boolean submitForApproval(Long contractId, Long submitterId);

    /**
     * 审批通过（PENDING -> ACTIVE）
     *
     * @param contractId 合同ID
     * @param approverId 审批人ID
     * @param remark     审批意见
     * @return 是否通过
     */
    boolean approve(Long contractId, Long approverId, String remark);

    /**
     * 审批驳回（PENDING -> DRAFT）
     *
     * @param contractId 合同ID
     * @param approverId 审批人ID
     * @param remark     驳回理由
     * @return 是否驳回
     */
    boolean reject(Long contractId, Long approverId, String remark);
}
