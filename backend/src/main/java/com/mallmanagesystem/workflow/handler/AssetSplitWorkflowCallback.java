package com.mallmanagesystem.workflow.handler;

import com.mallmanagesystem.entity.AssetSplitOrder;
import com.mallmanagesystem.mapper.AssetSplitOrderMapper;
import com.mallmanagesystem.notification.NotificationHelper;
import com.mallmanagesystem.service.impl.AssetChangeExecutor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Map;

@Slf4j
@Component
public class AssetSplitWorkflowCallback implements WorkflowBusinessCallback {

    @Resource
    private AssetSplitOrderMapper splitOrderMapper;

    @Resource
    private NotificationHelper notificationHelper;

    @Resource
    private AssetChangeExecutor assetChangeExecutor;

    @Override
    public String getBusinessType() {
        return "ASSET_SPLIT";
    }

    @Override
    public void onProcessStart(Long businessId, Long processInstanceId) {
        log.info("资产拆分审批流程启动: businessId={}, processInstanceId={}", businessId, processInstanceId);
        AssetSplitOrder order = splitOrderMapper.selectById(businessId);
        if (order != null) {
            order.setStatus("PENDING");
            splitOrderMapper.updateById(order);
        }
    }

    @Override
    public void onApproved(Long businessId, String comment, Map<String, Object> variables) {
        log.info("资产拆分审批通过: businessId={}", businessId);
        AssetSplitOrder order = splitOrderMapper.selectById(businessId);
        if (order == null) {
            return;
        }

        order.setStatus("APPROVED");
        order.setApprovedTime(LocalDateTime.now());
        splitOrderMapper.updateById(order);

        notificationHelper.notify("ASSET_SPLIT_APPROVED", order.getId(), order.getOrderNo(), order.getCreateBy());

        if (!order.getEffectiveDate().isAfter(LocalDate.now())) {
            assetChangeExecutor.executeSplitOrder(order.getId());
        }
    }

    @Override
    public void onRejected(Long businessId, String comment, Map<String, Object> variables) {
        log.info("资产拆分审批驳回: businessId={}", businessId);
        AssetSplitOrder order = splitOrderMapper.selectById(businessId);
        if (order == null) {
            return;
        }

        order.setStatus("DRAFT");
        splitOrderMapper.updateById(order);

        notificationHelper.notify("ASSET_SPLIT_REJECTED", order.getId(), order.getOrderNo(), order.getCreateBy());
    }
}
