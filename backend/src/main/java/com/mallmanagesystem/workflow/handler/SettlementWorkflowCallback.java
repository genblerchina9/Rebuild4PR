package com.mallmanagesystem.workflow.handler;

import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.mallmanagesystem.joint.entity.BusinessSettlement;
import com.mallmanagesystem.joint.mapper.BusinessSettlementMapper;
import com.mallmanagesystem.workflow.entity.WfTask;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.Map;

@Slf4j
@Component
public class SettlementWorkflowCallback implements WorkflowBusinessCallback {

    @Resource
    private BusinessSettlementMapper settlementMapper;

    @Override
    public String getBusinessType() {
        return "SETTLEMENT";
    }

    @Override
    public void onProcessStart(Long businessId, Long processInstanceId) {
        log.info("联营结算审批流程开始: businessId={}, processInstanceId={}", businessId, processInstanceId);
        try {
            BusinessSettlement s = settlementMapper.selectById(businessId);
            if (s == null) {
                log.warn("结算单不存在: businessId={}", businessId);
                return;
            }
            LambdaUpdateWrapper<BusinessSettlement> wrapper = new LambdaUpdateWrapper<>();
            wrapper.eq(BusinessSettlement::getId, businessId)
                    .set(BusinessSettlement::getStatus, "REVIEWING")
                    .set(BusinessSettlement::getApprovalStatus, "APPROVING")
                    .set(BusinessSettlement::getApprovalInstanceId, processInstanceId);
            settlementMapper.update(null, wrapper);
        } catch (Exception e) {
            log.error("更新结算单审批状态失败: businessId={}, error={}", businessId, e.getMessage(), e);
        }
    }

    @Override
    public void onApproved(Long businessId, String comment, Map<String, Object> variables) {
        log.info("联营结算审批通过: businessId={}", businessId);
        try {
            BusinessSettlement s = settlementMapper.selectById(businessId);
            if (s == null) {
                log.warn("结算单不存在: businessId={}", businessId);
                return;
            }
            LambdaUpdateWrapper<BusinessSettlement> wrapper = new LambdaUpdateWrapper<>();
            wrapper.eq(BusinessSettlement::getId, businessId)
                    .set(BusinessSettlement::getStatus, "CONFIRMED")
                    .set(BusinessSettlement::getApprovalStatus, "APPROVED");
            settlementMapper.update(null, wrapper);

            // 注意：不再手动发送 SETTLEMENT_APPROVED 通知
            // WorkflowNotificationListener.onProcessCompleted 会自动发送审批通过通知给申请人
            // 节点通知由 node_properties 中的 notifyAssignee + templateKey 控制
        } catch (Exception e) {
            log.error("处理结算审批通过失败: businessId={}, error={}", businessId, e.getMessage(), e);
        }
    }

    @Override
    public void onRejected(Long businessId, String comment, Map<String, Object> variables) {
        log.info("联营结算审批驳回: businessId={}", businessId);
        try {
            BusinessSettlement s = settlementMapper.selectById(businessId);
            if (s == null) {
                log.warn("结算单不存在: businessId={}", businessId);
                return;
            }
            LambdaUpdateWrapper<BusinessSettlement> wrapper = new LambdaUpdateWrapper<>();
            wrapper.eq(BusinessSettlement::getId, businessId)
                    .set(BusinessSettlement::getStatus, "DRAFT")
                    .set(BusinessSettlement::getApprovalStatus, "REJECTED");
            settlementMapper.update(null, wrapper);

            // 注意：不再手动发送 SETTLEMENT_REJECTED 通知
            // WorkflowNotificationListener.onProcessCompleted 会自动发送驳回通知给申请人
        } catch (Exception e) {
            log.error("处理结算审批驳回失败: businessId={}, error={}", businessId, e.getMessage(), e);
        }
    }

    @Override
    public void onProcessWithdraw(Long businessId, String comment) {
        log.info("联营结算审批撤回: businessId={}", businessId);
        try {
            LambdaUpdateWrapper<BusinessSettlement> wrapper = new LambdaUpdateWrapper<>();
            wrapper.eq(BusinessSettlement::getId, businessId)
                    .set(BusinessSettlement::getStatus, "DRAFT")
                    .set(BusinessSettlement::getApprovalStatus, "PENDING")
                    .set(BusinessSettlement::getApprovalInstanceId, null);
            settlementMapper.update(null, wrapper);
        } catch (Exception e) {
            log.error("处理结算审批撤回失败: businessId={}, error={}", businessId, e.getMessage(), e);
        }
    }

    @Override
    public void onTaskComplete(Long businessId, WfTask task, String action) {
        log.info("联营结算审批任务完成: businessId={}, taskId={}, action={}", businessId, task.getId(), action);
    }

    @Override
    public String getBusinessTitle(Long businessId) {
        try {
            BusinessSettlement s = settlementMapper.selectById(businessId);
            if (s != null) {
                return "联营结算审批-" + s.getSettlementNo();
            }
        } catch (Exception e) {
            log.warn("获取结算单标题失败: businessId={}, error={}", businessId, e.getMessage());
        }
        return "联营结算审批-" + businessId;
    }

    @Override
    public String getBusinessUrl(Long businessId) {
        return "/payment/joint-settlement?id=" + businessId;
    }
}
