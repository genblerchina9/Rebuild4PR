package com.mallmanagesystem.workflow.handler;

import com.mallmanagesystem.service.IAssetShopService;
import com.mallmanagesystem.service.IMerchantIntentionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * 意向签约转化 工作流回调
 *
 * 审批通过后将意向状态更新为CONVERTED，并更新铺位状态
 *
 * @author system
 * @version 1.0.0
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class IntentionConvertCallback implements WorkflowBusinessCallback {

    private final IMerchantIntentionService intentionService;
    private final IAssetShopService assetShopService;

    @Override
    public String getBusinessType() {
        return "INTENTION_CONVERT";
    }

    @Override
    public void onApproved(Long businessId, String comment, Map<String, Object> variables) {
        log.info("【意向签约转化审批通过】intentionId={}, comment={}", businessId, comment);
        // 更新意向状态为已转合同
        intentionService.convertToContract(businessId, null);
        // 如果variables中有assetId，更新铺位状态为已租
        Object assetIdObj = variables.get("assetId");
        if (assetIdObj != null) {
            Long assetId = Long.valueOf(assetIdObj.toString());
            assetShopService.updateShopStatus(assetId, "RENTED");
            log.info("铺位状态已更新为RENTED, assetId={}", assetId);
        }
    }

    @Override
    public void onRejected(Long businessId, String comment, Map<String, Object> variables) {
        log.info("【意向签约转化审批驳回】intentionId={}, reason={}", businessId, comment);
        // 驳回后意向保持ACTIVE状态，不做额外处理
    }

    @Override
    public void onProcessStart(Long businessId, Long processInstanceId) {
        log.info("【意向签约转化流程启动】intentionId={}, processInstanceId={}", businessId, processInstanceId);
    }

    @Override
    public String getBusinessTitle(Long businessId) {
        return "意向签约转化-" + businessId;
    }

    @Override
    public String getBusinessUrl(Long businessId) {
        return "/merchant/workbench";
    }
}
