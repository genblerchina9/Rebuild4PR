package com.mallmanagesystem.workflow.handler;

import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.mallmanagesystem.self.entity.SelfStocktaking;
import com.mallmanagesystem.self.mapper.SelfStocktakingMapper;
import com.mallmanagesystem.self.service.ISelfStocktakingService;
import com.mallmanagesystem.util.SecurityUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * 库存盘点审批工作流回调
 *
 * <p>businessType = "SELF_INVENTORY_ADJUSTMENT"，处理库存盘点的审批流程回调。</p>
 *
 * @author system
 * @since 2026-05-04
 */
@Slf4j
@Component("selfStocktakingWorkflowCallback")
@RequiredArgsConstructor
public class SelfStocktakingWorkflowCallback implements WorkflowBusinessCallback {

    private final SelfStocktakingMapper stocktakingMapper;
    private final ISelfStocktakingService stocktakingService;

    @Override
    public String getBusinessType() {
        return "SELF_INVENTORY_ADJUSTMENT";
    }

    /**
     * 流程启动回调 - 将盘点单设为审批中状态
     */
    @Override
    public void onProcessStart(Long businessId, Long processInstanceId) {
        log.info("【库存盘点流程启动】stocktakingId={}, processInstanceId={}", businessId, processInstanceId);
        SelfStocktaking stocktaking = stocktakingMapper.selectById(businessId);
        if (stocktaking == null) {
            log.warn("库存盘点不存在, stocktakingId={}", businessId);
            return;
        }

        LambdaUpdateWrapper<SelfStocktaking> wrapper = new LambdaUpdateWrapper<>();
        wrapper.eq(SelfStocktaking::getId, businessId)
                .set(SelfStocktaking::getStatus, "PENDING_APPROVAL")
                .set(SelfStocktaking::getWorkflowInstanceId, processInstanceId)
                .set(SelfStocktaking::getUpdateBy, SecurityUtils.getCurrentUsername());
        stocktakingMapper.update(null, wrapper);
    }

    /**
     * 审批通过回调 - 标记为已审批并触发库存调整
     */
    @Override
    public void onApproved(Long businessId, String comment, Map<String, Object> variables) {
        log.info("【库存盘点审批通过】stocktakingId={}, comment={}", businessId, comment);
        SelfStocktaking stocktaking = stocktakingMapper.selectById(businessId);
        if (stocktaking == null) {
            log.warn("库存盘点不存在, stocktakingId={}", businessId);
            return;
        }

        // 先更新状态为已审批
        LambdaUpdateWrapper<SelfStocktaking> wrapper = new LambdaUpdateWrapper<>();
        wrapper.eq(SelfStocktaking::getId, businessId)
                .set(SelfStocktaking::getStatus, "APPROVED")
                .set(SelfStocktaking::getUpdateBy, SecurityUtils.getCurrentUsername());
        stocktakingMapper.update(null, wrapper);

        // 触发库存调整
        stocktakingService.adjustStock(businessId);
    }

    /**
     * 审批驳回回调 - 退回草稿（允许重新提交）
     */
    @Override
    public void onRejected(Long businessId, String comment, Map<String, Object> variables) {
        log.info("【库存盘点审批驳回】stocktakingId={}, reason={}", businessId, comment);
        SelfStocktaking stocktaking = stocktakingMapper.selectById(businessId);
        if (stocktaking == null) {
            log.warn("库存盘点不存在, stocktakingId={}", businessId);
            return;
        }

        LambdaUpdateWrapper<SelfStocktaking> wrapper = new LambdaUpdateWrapper<>();
        wrapper.eq(SelfStocktaking::getId, businessId)
                .set(SelfStocktaking::getStatus, "DRAFT")
                .set(SelfStocktaking::getWorkflowInstanceId, null)
                .set(SelfStocktaking::getUpdateBy, SecurityUtils.getCurrentUsername());
        stocktakingMapper.update(null, wrapper);
    }

    /**
     * 流程撤回回调 - 恢复为草稿
     */
    @Override
    public void onProcessWithdraw(Long businessId, String comment) {
        log.info("【库存盘点流程撤回】stocktakingId={}, reason={}", businessId, comment);
        SelfStocktaking stocktaking = stocktakingMapper.selectById(businessId);
        if (stocktaking == null) {
            log.warn("库存盘点不存在, stocktakingId={}", businessId);
            return;
        }

        LambdaUpdateWrapper<SelfStocktaking> wrapper = new LambdaUpdateWrapper<>();
        wrapper.eq(SelfStocktaking::getId, businessId)
                .set(SelfStocktaking::getStatus, "DRAFT")
                .set(SelfStocktaking::getWorkflowInstanceId, null)
                .set(SelfStocktaking::getUpdateBy, SecurityUtils.getCurrentUsername());
        stocktakingMapper.update(null, wrapper);
    }

    /**
     * 流程终止回调 - 恢复为草稿
     */
    @Override
    public void onProcessTerminate(Long businessId, String comment) {
        log.info("【库存盘点流程终止】stocktakingId={}, reason={}", businessId, comment);
        SelfStocktaking stocktaking = stocktakingMapper.selectById(businessId);
        if (stocktaking == null) {
            log.warn("库存盘点不存在, stocktakingId={}", businessId);
            return;
        }

        LambdaUpdateWrapper<SelfStocktaking> wrapper = new LambdaUpdateWrapper<>();
        wrapper.eq(SelfStocktaking::getId, businessId)
                .set(SelfStocktaking::getStatus, "DRAFT")
                .set(SelfStocktaking::getWorkflowInstanceId, null)
                .set(SelfStocktaking::getUpdateBy, SecurityUtils.getCurrentUsername());
        stocktakingMapper.update(null, wrapper);
    }

    @Override
    public void onTaskCreated(Long businessId, String nodeName, Long assigneeId, String assigneeName) {
        log.info("【库存盘点待办任务】stocktakingId={}, nodeName={}, assignee={}({})",
                businessId, nodeName, assigneeName, assigneeId);
    }

    @Override
    public String getBusinessTitle(Long businessId) {
        SelfStocktaking stocktaking = stocktakingMapper.selectById(businessId);
        if (stocktaking != null) {
            return "库存盘点 - " + stocktaking.getStocktakingNo();
        }
        return "库存盘点 - " + businessId;
    }

    @Override
    public String getBusinessUrl(Long businessId) {
        return "/self/stocktaking?id=" + businessId;
    }
}
