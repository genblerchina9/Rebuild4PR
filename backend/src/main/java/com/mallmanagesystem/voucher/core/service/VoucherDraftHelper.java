package com.mallmanagesystem.voucher.core.service;

import com.mallmanagesystem.voucher.core.entity.VcVoucherDef;
import com.mallmanagesystem.voucher.core.mapper.VcVoucherDefMapper;
import com.mallmanagesystem.voucher.core.model.VoucherData;
import com.mallmanagesystem.voucher.core.model.VoucherDraftParams;
import com.mallmanagesystem.voucher.core.model.VoucherEventType;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * 凭证草稿推送助手 —— 业务层一行代码入口
 * <p>
 * 用法：
 * <pre>
 *   voucherDraftHelper.pushDraft(VoucherEventType.SELF_PURCHASE_IN,
 *       VoucherDraftParams.builder().bizId(id).bizNo("PO-001").amount(bd).build());
 * </pre>
 * <p>
 * 与 NotificationHelper 模式一致：业务 Service 无需关心凭证定义查找、参数组装、ERP 推送细节。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class VoucherDraftHelper {

    private final VcVoucherDefMapper voucherDefMapper;
    private final IVoucherGenerateService voucherGenerateService;

    /**
     * 异步推送凭证草稿（不阻塞业务主流程）
     * <p>
     * 如果对应业务事件未配置凭证定义或定义未启用，静默跳过并记录日志。
     *
     * @param eventType 业务事件类型
     * @param params    凭证参数
     */
    @Async
    public void pushDraft(VoucherEventType eventType, VoucherDraftParams params) {
        try {
            VcVoucherDef def = voucherDefMapper.selectByBizEventType(eventType.name());
            if (def == null) {
                log.info("凭证草稿跳过：未找到启用的凭证定义，eventType={}", eventType.name());
                return;
            }
            voucherGenerateService.generateVoucher(def.getId(), params.toMap(), false);
            log.info("凭证草稿已生成，eventType={}, voucherDefId={}, bizId={}",
                    eventType.name(), def.getId(), params.toMap().get("pBizId"));
        } catch (Exception e) {
            log.error("凭证草稿推送失败，eventType=" + eventType.name(), e);
        }
    }

    /**
     * 同步预览凭证草稿（不保存、不上传，用于前台预览）
     *
     * @param eventType 业务事件类型
     * @param params    凭证参数
     * @return 凭证数据预览，如果未配置凭证定义则返回 null
     */
    public VoucherData previewDraft(VoucherEventType eventType, VoucherDraftParams params) {
        VcVoucherDef def = voucherDefMapper.selectByBizEventType(eventType.name());
        if (def == null) {
            log.info("凭证预览跳过：未找到启用的凭证定义，eventType={}", eventType.name());
            return null;
        }
        return voucherGenerateService.previewVoucher(def.getId(), params.toMap());
    }
}