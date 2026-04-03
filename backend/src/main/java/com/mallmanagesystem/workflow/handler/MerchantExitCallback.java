package com.mallmanagesystem.workflow.handler;

import com.mallmanagesystem.entity.MerchantIntention;
import com.mallmanagesystem.service.IAssetShopService;
import com.mallmanagesystem.service.IMerchantIntentionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

/**
 * 商户退场 工作流回调
 *
 * 审批通过后将铺位状态更新为AVAILABLE，并关闭相关意向
 *
 * @author system
 * @version 1.0.0
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class MerchantExitCallback implements WorkflowBusinessCallback {

    private final IAssetShopService assetShopService;
    private final IMerchantIntentionService intentionService;

    @Override
    public String getBusinessType() {
        return "MERCHANT_EXIT";
    }

    @Override
    public void onApproved(Long businessId, String comment, Map<String, Object> variables) {
        log.info("【商户退场审批通过】assetId={}, comment={}", businessId, comment);
        // 1. 更新铺位状态为空置
        assetShopService.updateShopStatus(businessId, "AVAILABLE");
        log.info("铺位状态已更新为AVAILABLE, assetId={}", businessId);

        // 2. 关闭该铺位的所有活跃意向
        List<MerchantIntention> intentions = intentionService.getIntentionsByAssetId(businessId, null);
        for (MerchantIntention intention : intentions) {
            if ("ACTIVE".equals(intention.getIntentionStatus()) ||
                "CONVERTED".equals(intention.getIntentionStatus())) {
                intentionService.updateIntentionStatus(intention.getId(), "CANCELLED");
                log.info("已关闭意向, intentionId={}", intention.getId());
            }
        }
    }

    @Override
    public void onRejected(Long businessId, String comment, Map<String, Object> variables) {
        log.info("【商户退场审批驳回】assetId={}, reason={}", businessId, comment);
        // 驳回后铺位保持RENTED状态，不做额外处理
    }

    @Override
    public void onProcessStart(Long businessId, Long processInstanceId) {
        log.info("【商户退场流程启动】assetId={}, processInstanceId={}", businessId, processInstanceId);
    }

    @Override
    public String getBusinessTitle(Long businessId) {
        return "商户退场-铺位" + businessId;
    }

    @Override
    public String getBusinessUrl(Long businessId) {
        return "/merchant/workbench";
    }
}
