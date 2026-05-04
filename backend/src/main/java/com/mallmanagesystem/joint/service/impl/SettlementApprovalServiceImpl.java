package com.mallmanagesystem.joint.service.impl;

import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.mallmanagesystem.common.BusinessException;
import com.mallmanagesystem.joint.entity.BusinessSettlement;
import com.mallmanagesystem.joint.mapper.BusinessSettlementMapper;
import com.mallmanagesystem.joint.service.ISettlementApprovalService;
import com.mallmanagesystem.workflow.dto.ProcessProgressDTO;
import com.mallmanagesystem.workflow.service.IWorkflowService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.HashMap;
import java.util.Map;

@Slf4j
@Service
public class SettlementApprovalServiceImpl implements ISettlementApprovalService {

    @Resource
    private BusinessSettlementMapper settlementMapper;

    @Resource
    private IWorkflowService workflowService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public BusinessSettlement submitSettlementApproval(Long settlementId) {
        if (settlementId == null) {
            throw BusinessException.badRequest("结算单ID不能为空");
        }

        BusinessSettlement s = settlementMapper.selectById(settlementId);
        if (s == null) {
            throw BusinessException.notFound("结算单不存在");
        }

        if (!"DRAFT".equals(s.getStatus())) {
            throw BusinessException.badRequest("只有草稿状态的结算单可以提交审批");
        }

        if (workflowService.hasRunningProcess("SETTLEMENT", settlementId)) {
            throw BusinessException.badRequest("该结算单已有进行中的审批流程");
        }

        Map<String, Object> variables = new HashMap<>();
        variables.put("settlementNo", s.getSettlementNo());
        variables.put("payableAmount", s.getPayableAmount());
        variables.put("merchantName", s.getMerchantName());

        Long instanceId = workflowService.startProcess(
                "SETTLEMENT_CONFIRM_TWO_LEVEL",
                "SETTLEMENT",
                settlementId,
                "联营结算审批-" + s.getSettlementNo(),
                variables,
                s.getMerchantId());

        if (instanceId == null) {
            throw new RuntimeException("启动审批流程失败");
        }

        LambdaUpdateWrapper<BusinessSettlement> wrapper = new LambdaUpdateWrapper<>();
        wrapper.eq(BusinessSettlement::getId, settlementId)
                .set(BusinessSettlement::getStatus, "REVIEWING")
                .set(BusinessSettlement::getApprovalStatus, "APPROVING")
                .set(BusinessSettlement::getApprovalInstanceId, instanceId);
        settlementMapper.update(null, wrapper);

        log.info("联营结算审批流程已启动: settlementId={}, settlementNo={}, processInstanceId={}",
                settlementId, s.getSettlementNo(), instanceId);

        return settlementMapper.selectById(settlementId);
    }

    @Override
    public boolean canSubmitApproval(Long settlementId) {
        if (settlementId == null) return false;
        BusinessSettlement s = settlementMapper.selectById(settlementId);
        if (s == null) return false;
        if (!"DRAFT".equals(s.getStatus())) return false;
        return !workflowService.hasRunningProcess("SETTLEMENT", settlementId);
    }

    @Override
    public ProcessProgressDTO getApprovalProgress(Long settlementId) {
        if (settlementId == null) return null;
        BusinessSettlement s = settlementMapper.selectById(settlementId);
        if (s == null || s.getApprovalInstanceId() == null) return null;
        return workflowService.getProcessProgress(s.getApprovalInstanceId());
    }

    @Override
    public boolean isInApproval(Long settlementId) {
        if (settlementId == null) return false;
        BusinessSettlement s = settlementMapper.selectById(settlementId);
        if (s == null) return false;
        return "APPROVING".equals(s.getApprovalStatus());
    }
}
