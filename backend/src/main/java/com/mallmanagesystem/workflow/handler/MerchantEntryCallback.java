package com.mallmanagesystem.workflow.handler;

import com.mallmanagesystem.service.IAssetShopService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * 商户进场 工作流回调
 *
 * 审批通过后将铺位状态更新为RENTED
 *
 * @author system
 * @version 1.0.0
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class MerchantEntryCallback implements WorkflowBusinessCallback {

    private final IAssetShopService assetShopService;

    @Override
    public String getBusinessType() {
        return "MERCHANT_ENTRY";
    }

    @Override
    public void onApproved(Long businessId, String comment, Map<String, Object> variables) {
        log.info("【商户进场审批通过】assetId={}, comment={}", businessId, comment);
        assetShopService.updateShopStatus(businessId, "RENTED");
        log.info("铺位状态已更新为RENTED, assetId={}", businessId);
    }

    @Override
    public void onRejected(Long businessId, String comment, Map<String, Object> variables) {
        log.info("【商户进场审批驳回】assetId={}, reason={}", businessId, comment);
        // 驳回后铺位保持原状态，不做额外处理
    }

    @Override
    public void onProcessStart(Long businessId, Long processInstanceId) {
        log.info("【商户进场流程启动】assetId={}, processInstanceId={}", businessId, processInstanceId);
    }

    @Override
    public String getBusinessTitle(Long businessId) {
        return "商户进场-铺位" + businessId;
    }

    @Override
    public String getBusinessUrl(Long businessId) {
        return "/merchant/workbench";
    }
}
