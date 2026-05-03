package com.mallmanagesystem.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.mallmanagesystem.common.BusinessException;
import com.mallmanagesystem.entity.MerchantContract;
import com.mallmanagesystem.entity.MerchantRenovation;
import com.mallmanagesystem.mapper.MerchantContractMapper;
import com.mallmanagesystem.mapper.MerchantRenovationMapper;
import com.mallmanagesystem.mapper.AssetShopMapper;
import com.mallmanagesystem.notification.NotificationHelper;
import com.mallmanagesystem.service.IMerchantAccountService;
import com.mallmanagesystem.service.IRenovationService;
import com.mallmanagesystem.util.DataScopeHelper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.*;

/**
 * 开业筹备管理服务实现
 *
 * 状态流转：PENDING_ENTRY → PENDING_REVIEW → REVIEW_APPROVED → RENOVATING → PENDING_OPENING → OPENED
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RenovationServiceImpl extends ServiceImpl<MerchantRenovationMapper, MerchantRenovation>
        implements IRenovationService {

    private final MerchantRenovationMapper renovationMapper;
    private final MerchantContractMapper contractMapper;
    private final AssetShopMapper shopMapper;
    private final NotificationHelper notificationHelper;
    private final IMerchantAccountService merchantAccountService;
    private final DataScopeHelper dataScopeHelper;

    private static final Map<String, List<String>> ALLOWED_TRANSITIONS = new HashMap<>();
    static {
        ALLOWED_TRANSITIONS.put("PENDING_ENTRY", Collections.singletonList("PENDING_REVIEW"));
        ALLOWED_TRANSITIONS.put("PENDING_REVIEW", Arrays.asList("REVIEW_APPROVED", "REVIEW_REJECTED"));
        ALLOWED_TRANSITIONS.put("REVIEW_REJECTED", Collections.singletonList("PENDING_REVIEW"));
        ALLOWED_TRANSITIONS.put("REVIEW_APPROVED", Collections.singletonList("RENOVATING"));
        ALLOWED_TRANSITIONS.put("RENOVATING", Collections.singletonList("PENDING_OPENING"));
        ALLOWED_TRANSITIONS.put("PENDING_OPENING", Collections.singletonList("OPENED"));
    }

    @Override
    public IPage<MerchantRenovation> selectPage(Page<MerchantRenovation> page, MerchantRenovation query, String keyword) {
        String dataScopeSql = dataScopeHelper.buildSqlSnippet("r.org_id", null, "r.create_by");
        return renovationMapper.selectRenovationPage(page, query, keyword, dataScopeSql);
    }

    @Override
    public MerchantRenovation getByIdWithDetails(Long id) {
        return renovationMapper.selectRenovationById(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void createRenovation(MerchantRenovation renovation) {
        if (renovation.getShopId() == null) {
            throw BusinessException.badRequest("铺位不能为空");
        }
        renovation.setStatus("PENDING_ENTRY");
        if (renovation.getStatusFlag() == null) {
            renovation.setStatusFlag(1);
        }
        if (renovation.getApplyDate() == null) {
            renovation.setApplyDate(LocalDate.now());
        }
        boolean result = this.save(renovation);
        if (!result) {
            throw BusinessException.systemError("创建开业筹备记录失败");
        }
        log.info("创建开业筹备成功, id={}, shopId={}", renovation.getId(), renovation.getShopId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void createFromContract(MerchantContract contract) {
        if (contract == null || contract.getId() == null) {
            log.warn("合同为空，跳过创建开业筹备记录");
            return;
        }
        // 幂等：同一合同不重复创建
        LambdaQueryWrapper<MerchantRenovation> wrapper = new LambdaQueryWrapper<MerchantRenovation>();
        wrapper.eq(MerchantRenovation::getContractId, contract.getId());
        long existing = this.count(wrapper);
        if (existing > 0) {
            log.info("合同已有开业筹备记录，跳过创建, contractId={}", contract.getId());
            return;
        }

        MerchantRenovation renovation = new MerchantRenovation();
        renovation.setContractId(contract.getId());
        renovation.setShopId(contract.getAssetId());
        renovation.setMerchantId(contract.getMerchantId());
        renovation.setBrandId(contract.getBrandId());
        renovation.setApplyDate(LocalDate.now());
        renovation.setStatus("PENDING_ENTRY");
        renovation.setStatusFlag(1);
        renovation.setCreateBy(contract.getCreateBy() != null ? contract.getCreateBy() : "system");
        this.save(renovation);
        log.info("合同生效，自动创建开业筹备记录, contractId={}, renovationId={}", contract.getId(), renovation.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void submitBlueprint(Long id, String submitBy, String blueprintAttachments) {
        MerchantRenovation renovation = this.getById(id);
        if (renovation == null) {
            throw BusinessException.notFound("记录不存在");
        }
        String currentStatus = renovation.getStatus();
        if (!"PENDING_ENTRY".equals(currentStatus) && !"REVIEW_REJECTED".equals(currentStatus)) {
            throw BusinessException.badRequest(
                    String.format("当前状态 %s 不允许提交审图", currentStatus));
        }
        if (blueprintAttachments == null || blueprintAttachments.trim().isEmpty() || "[]".equals(blueprintAttachments.trim())) {
            throw BusinessException.badRequest("请上传图纸附件");
        }

        renovation.setStatus("PENDING_REVIEW");
        renovation.setBlueprintAttachments(blueprintAttachments);
        renovation.setBlueprintSubmitDate(LocalDate.now());
        renovation.setBlueprintSubmitBy(submitBy);
        Integer count = renovation.getBlueprintSubmissionCount();
        renovation.setBlueprintSubmissionCount(count != null ? count + 1 : 1);
        // 重新提交时清除旧审核结果
        renovation.setBlueprintReviewDate(null);
        renovation.setBlueprintReviewBy(null);
        renovation.setBlueprintReviewResult(null);
        renovation.setBlueprintRejectReason(null);
        renovation.setBlueprintReviewRemark(null);

        if (!this.updateById(renovation)) {
            throw BusinessException.systemError("提交审图失败");
        }
        log.info("提交审图成功, id={}, submitBy={}, count={}", id, submitBy, renovation.getBlueprintSubmissionCount());

        String shopLabel = renovation.getShopName() != null ? renovation.getShopName() : String.valueOf(id);
        notificationHelper.notify("RENOVATION_BLUEPRINT_SUBMITTED", id, shopLabel);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void reviewBlueprint(Long id, String reviewBy, String result, String rejectReason, String reviewRemark) {
        MerchantRenovation renovation = this.getById(id);
        if (renovation == null) {
            throw BusinessException.notFound("记录不存在");
        }
        if (!"PENDING_REVIEW".equals(renovation.getStatus())) {
            throw BusinessException.badRequest("当前状态不允许执行审图审批");
        }
        if (!"APPROVED".equals(result) && !"REJECTED".equals(result)) {
            throw BusinessException.badRequest("审图结果必须为 APPROVED 或 REJECTED");
        }

        renovation.setBlueprintReviewDate(LocalDate.now());
        renovation.setBlueprintReviewBy(reviewBy);
        renovation.setBlueprintReviewResult(result);
        renovation.setBlueprintReviewRemark(reviewRemark);

        if ("APPROVED".equals(result)) {
            renovation.setStatus("REVIEW_APPROVED");
            renovation.setBlueprintRejectReason(null);
            log.info("审图通过, id={}", id);
        } else {
            if (rejectReason == null || rejectReason.trim().isEmpty()) {
                throw BusinessException.badRequest("驳回原因不能为空");
            }
            renovation.setStatus("REVIEW_REJECTED");
            renovation.setBlueprintRejectReason(rejectReason);
            log.info("审图驳回, id={}, reason={}", id, rejectReason);
        }

        if (!this.updateById(renovation)) {
            throw BusinessException.systemError("审图审批操作失败");
        }

        String shopLabel = renovation.getShopName() != null ? renovation.getShopName() : String.valueOf(id);
        if ("APPROVED".equals(result)) {
            notificationHelper.notify("RENOVATION_BLUEPRINT_APPROVED", id, shopLabel, renovation.getCreateBy());
        } else {
            notificationHelper.notify("RENOVATION_BLUEPRINT_REJECTED", id, shopLabel, renovation.getCreateBy());
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void approveEntry(Long id, String entryBy, MerchantRenovation entryInfo) {
        MerchantRenovation renovation = this.getById(id);
        if (renovation == null) {
            throw BusinessException.notFound("记录不存在");
        }
        validateTransition(renovation.getStatus(), "RENOVATING");

        renovation.setStatus("RENOVATING");
        renovation.setPermitDate(LocalDate.now());
        renovation.setPermitBy(entryBy);
        if (entryInfo != null) {
            if (entryInfo.getRenovationManager() != null) {
                renovation.setRenovationManager(entryInfo.getRenovationManager());
            }
            if (entryInfo.getRenovationManagerPhone() != null) {
                renovation.setRenovationManagerPhone(entryInfo.getRenovationManagerPhone());
            }
            if (entryInfo.getRenovationCompany() != null) {
                renovation.setRenovationCompany(entryInfo.getRenovationCompany());
            }
            if (entryInfo.getConstructionPermit() != null) {
                renovation.setConstructionPermit(entryInfo.getConstructionPermit());
            }
            if (entryInfo.getEntryNoticeConfirmed() != null) {
                renovation.setEntryNoticeConfirmed(entryInfo.getEntryNoticeConfirmed());
            }
            if (entryInfo.getEntryRemark() != null) {
                renovation.setEntryRemark(entryInfo.getEntryRemark());
            }
            if (entryInfo.getPlannedStartDate() != null) {
                renovation.setPlannedStartDate(entryInfo.getPlannedStartDate());
            }
            if (entryInfo.getPlannedEndDate() != null) {
                renovation.setPlannedEndDate(entryInfo.getPlannedEndDate());
            }
        }
        renovation.setActualStartDate(LocalDate.now());

        if (!this.updateById(renovation)) {
            throw BusinessException.systemError("核准进场失败");
        }
        log.info("核准进场成功, id={}, entryBy={}", id, entryBy);

        String shopLabel = renovation.getShopName() != null ? renovation.getShopName() : String.valueOf(id);
        notificationHelper.notify("RENOVATION_ENTRY_APPROVED", id, shopLabel);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void completeAndAccept(Long id, String acceptBy, String result, String rejectReason, MerchantRenovation extraInfo) {
        MerchantRenovation renovation = this.getById(id);
        if (renovation == null) {
            throw BusinessException.notFound("记录不存在");
        }
        if (!"RENOVATING".equals(renovation.getStatus())) {
            throw BusinessException.badRequest("当前状态不允许执行完工验收");
        }
        if (!"PASSED".equals(result) && !"FAILED".equals(result)) {
            throw BusinessException.badRequest("验收结果必须为 PASSED 或 FAILED");
        }

        renovation.setAcceptanceDate(LocalDate.now());
        renovation.setAcceptanceBy(acceptBy);
        renovation.setAcceptanceResult(result);
        renovation.setActualEndDate(LocalDate.now());

        if (extraInfo != null) {
            if (extraInfo.getAttachments() != null) {
                renovation.setAttachments(extraInfo.getAttachments());
            }
            if (extraInfo.getAcceptanceChecklist() != null) {
                renovation.setAcceptanceChecklist(extraInfo.getAcceptanceChecklist());
            }
            if (extraInfo.getAcceptanceRemark() != null) {
                renovation.setAcceptanceRemark(extraInfo.getAcceptanceRemark());
            }
        }

        if ("PASSED".equals(result)) {
            renovation.setStatus("PENDING_OPENING");
            renovation.setRejectReason(null);
            renovation.setRectificationDeadline(null);
            log.info("验收通过→待开业, id={}", id);
        } else {
            // 驳回：保持 RENOVATING 状态，允许重新装修后再次验收
            renovation.setStatus("RENOVATING");
            if (rejectReason == null || rejectReason.trim().isEmpty()) {
                throw BusinessException.badRequest("驳回原因不能为空");
            }
            renovation.setRejectReason(rejectReason);
            if (extraInfo != null && extraInfo.getRectificationDeadline() != null) {
                renovation.setRectificationDeadline(extraInfo.getRectificationDeadline());
            }
            log.info("验收驳回→继续装修, id={}, reason={}", id, rejectReason);
        }

        if (!this.updateById(renovation)) {
            throw BusinessException.systemError("完工验收操作失败");
        }

        String shopLabel = renovation.getShopName() != null ? renovation.getShopName() : String.valueOf(id);
        if ("PASSED".equals(result)) {
            notificationHelper.notify("RENOVATION_INSPECTION_PASSED", id, shopLabel);
        } else {
            notificationHelper.notify("RENOVATION_INSPECTION_FAILED", id, shopLabel);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void confirmOpening(Long id, String openingBy, LocalDate openingDate, MerchantRenovation extraInfo) {
        MerchantRenovation renovation = this.getById(id);
        if (renovation == null) {
            throw BusinessException.notFound("记录不存在");
        }
        validateTransition(renovation.getStatus(), "OPENED");

        if (openingDate == null) {
            throw BusinessException.badRequest("实际开业日期不能为空");
        }

        renovation.setStatus("OPENED");
        renovation.setOpeningDate(openingDate);
        renovation.setOpeningBy(openingBy);

        if (extraInfo != null) {
            if (extraInfo.getLicenseChecklist() != null) {
                renovation.setLicenseChecklist(extraInfo.getLicenseChecklist());
            }
            if (extraInfo.getOpeningRemark() != null) {
                renovation.setOpeningRemark(extraInfo.getOpeningRemark());
            }
        }

        if (!this.updateById(renovation)) {
            throw BusinessException.systemError("确认开业失败");
        }

        // 联动：回写合同开业日期
        if (renovation.getContractId() != null) {
            try {
                contractMapper.updateOpeningDate(renovation.getContractId(), openingDate);
                log.info("回写合同开业日期成功, contractId={}, openingDate={}", renovation.getContractId(), openingDate);
            } catch (Exception e) {
                log.warn("回写合同开业日期失败, contractId={}", renovation.getContractId(), e);
            }
        }

        // 联动：更新铺位状态
        if (renovation.getShopId() != null) {
            try {
                shopMapper.updateShopStatus(renovation.getShopId(), "OPERATING");
                log.info("更新铺位状态成功, shopId={}, status=OPERATING", renovation.getShopId());
            } catch (Exception e) {
                log.warn("更新铺位状态失败, shopId={}", renovation.getShopId(), e);
            }
        }

        log.info("确认开业成功, id={}, openingDate={}, openingBy={}", id, openingDate, openingBy);

        String shopLabel = renovation.getShopName() != null ? renovation.getShopName() : String.valueOf(id);
        notificationHelper.notify("RENOVATION_OPENED", id, shopLabel);

        // 通知商户：功能已解锁（开业完成）
        if (renovation.getMerchantId() != null) {
            try {
                List<Long> userIds = merchantAccountService.getUserIdsByMerchantId(renovation.getMerchantId());
                if (!userIds.isEmpty()) {
                    notificationHelper.notifyUsers("MERCHANT_FEATURE_UNLOCKED", userIds, id, shopLabel);
                }
            } catch (Exception e) {
                log.warn("通知商户功能解锁失败, renovationId={}", id, e);
            }
        }
    }

    @Override
    public Map<String, Long> getStatistics() {
        List<Map<String, Object>> rawData = renovationMapper.selectCountByStatus();
        Map<String, Long> statistics = new LinkedHashMap<>();
        statistics.put("PENDING_ENTRY", 0L);
        statistics.put("PENDING_REVIEW", 0L);
        statistics.put("REVIEW_REJECTED", 0L);
        statistics.put("REVIEW_APPROVED", 0L);
        statistics.put("RENOVATING", 0L);
        statistics.put("PENDING_OPENING", 0L);
        statistics.put("OPENED", 0L);
        for (Map<String, Object> row : rawData) {
            String status = (String) row.get("status");
            Number count = (Number) row.get("count");
            if (status != null && count != null) {
                statistics.put(status, count.longValue());
            }
        }
        return statistics;
    }

    @Override
    public List<Long> getExistingContractIds() {
        LambdaQueryWrapper<MerchantRenovation> wrapper = new LambdaQueryWrapper<MerchantRenovation>();
        wrapper.isNotNull(MerchantRenovation::getContractId)
                .select(MerchantRenovation::getContractId);
        List<MerchantRenovation> list = this.list(wrapper);
        List<Long> ids = new ArrayList<>();
        for (MerchantRenovation r : list) {
            if (r.getContractId() != null) {
                ids.add(r.getContractId());
            }
        }
        return ids;
    }

    private void validateTransition(String current, String target) {
        List<String> allowed = ALLOWED_TRANSITIONS.get(current);
        if (allowed == null || !allowed.contains(target)) {
            throw BusinessException.badRequest(
                    String.format("状态不允许从 %s 变更为 %s", current, target));
        }
    }
}
