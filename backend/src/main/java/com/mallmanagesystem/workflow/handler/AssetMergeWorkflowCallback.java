package com.mallmanagesystem.workflow.handler;

import com.mallmanagesystem.entity.AssetMergeOrder;
import com.mallmanagesystem.mapper.AssetMergeOrderMapper;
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
public class AssetMergeWorkflowCallback implements WorkflowBusinessCallback {

    @Resource
    private AssetMergeOrderMapper mergeOrderMapper;

    @Resource
    private NotificationHelper notificationHelper;

    @Resource
    private AssetChangeExecutor assetChangeExecutor;

    @Override
    public String getBusinessType() {
        return "ASSET_MERGE";
    }

    @Override
    public void onProcessStart(Long businessId, Long processInstanceId) {
        log.info("资产合并审批流程启动: businessId={}", businessId);
        AssetMergeOrder order = mergeOrderMapper.selectById(businessId);
        if (order != null) {
            order.setStatus("PENDING");
            mergeOrderMapper.updateById(order);
        }
    }

    @Override
    public void onApproved(Long businessId, String comment, Map<String, Object> variables) {
        log.info("资产合并审批通过: businessId={}", businessId);
        AssetMergeOrder order = mergeOrderMapper.selectById(businessId);
        if (order == null) {
            return;
        }

        order.setStatus("APPROVED");
        order.setApprovedTime(LocalDateTime.now());
        mergeOrderMapper.updateById(order);

        notificationHelper.notify("ASSET_MERGE_APPROVED", order.getId(), order.getOrderNo(), order.getCreateBy());

        if (!order.getEffectiveDate().isAfter(LocalDate.now())) {
            assetChangeExecutor.executeMergeOrder(order.getId());
        }
    }

    @Override
    public void onRejected(Long businessId, String comment, Map<String, Object> variables) {
        log.info("资产合并审批驳回: businessId={}", businessId);
        AssetMergeOrder order = mergeOrderMapper.selectById(businessId);
        if (order == null) {
            return;
        }

        order.setStatus("DRAFT");
        mergeOrderMapper.updateById(order);

        notificationHelper.notify("ASSET_MERGE_REJECTED", order.getId(), order.getOrderNo(), order.getCreateBy());
    }
}
