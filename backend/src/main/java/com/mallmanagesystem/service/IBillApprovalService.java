package com.mallmanagesystem.service;

import com.mallmanagesystem.common.Result;

import java.util.List;
import java.util.Map;

/**
 * 账单审批服务
 *
 * @author system
 * @version 1.0.0
 * @since 2026-03-12
 */
public interface IBillApprovalService {

    /**
     * 提交账单审批
     *
     * @param billIds 账单ID列表
     * @return 提交结果
     */
    Result<Void> submitForApproval(List<Long> billIds);

    /**
     * 获取审批历史
     *
     * @param billId 账单ID
     * @return 审批历史记录
     */
    Result<List<Map<String, Object>>> getApprovalHistory(Long billId);
}
