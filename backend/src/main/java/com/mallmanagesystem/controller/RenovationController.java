package com.mallmanagesystem.controller;

import com.mallmanagesystem.annotation.Log;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.entity.MerchantRenovation;
import com.mallmanagesystem.entity.RenovationFee;
import com.mallmanagesystem.entity.RenovationProgress;
import com.mallmanagesystem.service.IRenovationService;
import com.mallmanagesystem.service.IRenovationFeeService;
import com.mallmanagesystem.service.IRenovationProgressService;
import com.mallmanagesystem.util.SecurityUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import javax.validation.constraints.NotNull;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * 开业筹备管理Controller
 *
 * 状态流转：PENDING_ENTRY → RENOVATING → PENDING_OPENING → OPENED
 *
 * @author system
 * @since 2026-02-15
 */
@Slf4j
@RestController
@RequestMapping("/api/operation/renovation")
@RequiredArgsConstructor
@Validated
public class RenovationController {

    private final IRenovationService renovationService;
    private final IRenovationFeeService renovationFeeService;
    private final IRenovationProgressService renovationProgressService;

    /**
     * 分页查询开业筹备记录
     */
    @GetMapping("/page")
    @PreAuthorize("hasAuthority('operation:renovation:list')")
    public Result<IPage<MerchantRenovation>> getPage(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "20") Integer pageSize,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Long shopId,
            @RequestParam(required = false) Long merchantId,
            @RequestParam(required = false) Long brandId,
            @RequestParam(required = false) String keyword) {
        try {
            Page<MerchantRenovation> page = new Page<>(pageNum, pageSize);
            MerchantRenovation query = new MerchantRenovation();
            query.setStatus(status);
            query.setShopId(shopId);
            query.setMerchantId(merchantId);
            query.setBrandId(brandId);

            IPage<MerchantRenovation> result = renovationService.selectPage(page, query, keyword);
            return Result.success(result);
        } catch (Exception e) {
            log.error("查询开业筹备记录失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 获取开业筹备记录详情
     */
    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('operation:renovation:query')")
    public Result<MerchantRenovation> getById(@PathVariable @NotNull Long id) {
        try {
            MerchantRenovation renovation = renovationService.getByIdWithDetails(id);
            if (renovation == null) {
                return Result.error("记录不存在");
            }
            return Result.success(renovation);
        } catch (Exception e) {
            log.error("查询开业筹备详情失败, id={}", id, e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 创建开业筹备记录
     */
    @PostMapping("/create")
    @PreAuthorize("hasAuthority('operation:renovation:add')")
    @Log(module = "开业筹备", function = "创建筹备记录", description = "创建开业筹备记录", businessType = Log.BusinessType.INSERT, operationType = "ADD")
    public Result<Void> create(@RequestBody MerchantRenovation renovation) {
        try {
            renovationService.createRenovation(renovation);
            return Result.success();
        } catch (Exception e) {
            log.error("创建开业筹备记录失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 更新开业筹备记录
     */
    @PutMapping("/update")
    @PreAuthorize("hasAuthority('operation:renovation:edit')")
    @Log(module = "开业筹备", function = "修改筹备记录", description = "修改开业筹备记录", businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> update(@RequestBody MerchantRenovation renovation) {
        try {
            if (renovation.getId() == null) {
                return Result.error("记录ID不能为空");
            }
            boolean result = renovationService.updateById(renovation);
            if (result) {
                return Result.success();
            } else {
                return Result.error("更新失败");
            }
        } catch (Exception e) {
            log.error("更新开业筹备记录失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 提交审图（PENDING_ENTRY/REVIEW_REJECTED → PENDING_REVIEW）
     */
    @PutMapping("/{id}/submit-blueprint")
    @PreAuthorize("hasAuthority('operation:renovation:blueprint:submit')")
    @Log(module = "开业筹备", function = "提交审图", description = "提交装修图纸审核", businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> submitBlueprint(@PathVariable @NotNull Long id,
                                        @RequestBody Map<String, String> body) {
        try {
            String submitBy = SecurityUtils.getCurrentUsername();
            String blueprintAttachments = body.get("blueprintAttachments");
            renovationService.submitBlueprint(id, submitBy, blueprintAttachments);
            return Result.success();
        } catch (Exception e) {
            log.error("提交审图失败, id={}", id, e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 审图审批（PENDING_REVIEW → REVIEW_APPROVED/REVIEW_REJECTED）
     */
    @PutMapping("/{id}/review-blueprint")
    @PreAuthorize("hasAuthority('operation:renovation:blueprint:review')")
    @Log(module = "开业筹备", function = "审图审批", description = "审核装修图纸", businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> reviewBlueprint(@PathVariable @NotNull Long id,
                                        @RequestBody Map<String, String> body) {
        try {
            String reviewBy = SecurityUtils.getCurrentUsername();
            String result = body.get("result");
            String rejectReason = body.get("rejectReason");
            String reviewRemark = body.get("reviewRemark");
            renovationService.reviewBlueprint(id, reviewBy, result, rejectReason, reviewRemark);
            return Result.success();
        } catch (Exception e) {
            log.error("审图审批失败, id={}", id, e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 核准进场（REVIEW_APPROVED → RENOVATING）
     */
    @PutMapping("/{id}/approve-entry")
    @PreAuthorize("hasAuthority('operation:renovation:entry')")
    @Log(module = "开业筹备", function = "核准进场", description = "核准进场", businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> approveEntry(@PathVariable @NotNull Long id,
                                     @RequestBody(required = false) MerchantRenovation entryInfo) {
        try {
            String entryBy = SecurityUtils.getCurrentUsername();
            renovationService.approveEntry(id, entryBy, entryInfo);
            return Result.success();
        } catch (Exception e) {
            log.error("核准进场失败, id={}", id, e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 完工验收（RENOVATING → PENDING_OPENING 或驳回保持 RENOVATING）
     */
    @PutMapping("/{id}/complete-accept")
    @PreAuthorize("hasAuthority('operation:renovation:accept')")
    @Log(module = "开业筹备", function = "完工验收", description = "完工验收", businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> completeAndAccept(@PathVariable @NotNull Long id,
                                          @RequestBody Map<String, Object> body) {
        try {
            String acceptBy = SecurityUtils.getCurrentUsername();
            String result = (String) body.get("result");
            String rejectReason = (String) body.get("rejectReason");

            // 从 body 中提取额外信息
            MerchantRenovation extraInfo = new MerchantRenovation();
            if (body.get("attachments") != null) {
                extraInfo.setAttachments((String) body.get("attachments"));
            }
            if (body.get("acceptanceChecklist") != null) {
                extraInfo.setAcceptanceChecklist((String) body.get("acceptanceChecklist"));
            }
            if (body.get("acceptanceRemark") != null) {
                extraInfo.setAcceptanceRemark((String) body.get("acceptanceRemark"));
            }
            if (body.get("rectificationDeadline") != null) {
                extraInfo.setRectificationDeadline(LocalDate.parse((String) body.get("rectificationDeadline")));
            }

            renovationService.completeAndAccept(id, acceptBy, result, rejectReason, extraInfo);
            return Result.success();
        } catch (Exception e) {
            log.error("完工验收失败, id={}", id, e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 确认开业（PENDING_OPENING → OPENED）
     * 联动：回写合同开业日期 + 更新铺位状态
     */
    @PutMapping("/{id}/confirm-opening")
    @PreAuthorize("hasAuthority('operation:renovation:opening')")
    @Log(module = "开业筹备", function = "确认开业", description = "确认开业", businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> confirmOpening(@PathVariable @NotNull Long id,
                                       @RequestBody Map<String, String> body) {
        try {
            String openingBy = SecurityUtils.getCurrentUsername();
            String openingDateStr = body.get("openingDate");
            LocalDate openingDate = openingDateStr != null ? LocalDate.parse(openingDateStr) : null;

            MerchantRenovation extraInfo = new MerchantRenovation();
            if (body.get("licenseChecklist") != null) {
                extraInfo.setLicenseChecklist(body.get("licenseChecklist"));
            }
            if (body.get("openingRemark") != null) {
                extraInfo.setOpeningRemark(body.get("openingRemark"));
            }

            renovationService.confirmOpening(id, openingBy, openingDate, extraInfo);
            return Result.success();
        } catch (Exception e) {
            log.error("确认开业失败, id={}", id, e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 删除开业筹备记录
     */
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('operation:renovation:delete')")
    @Log(module = "开业筹备", function = "删除筹备记录", description = "删除开业筹备记录", businessType = Log.BusinessType.DELETE, operationType = "DELETE")
    public Result<Void> delete(@PathVariable @NotNull Long id) {
        try {
            boolean result = renovationService.removeById(id);
            if (result) {
                return Result.success();
            } else {
                return Result.error("删除失败");
            }
        } catch (Exception e) {
            log.error("删除开业筹备记录失败, id={}", id, e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 获取统计数据（按状态分组）
     */
    @GetMapping("/statistics")
    @PreAuthorize("hasAuthority('operation:renovation:list')")
    public Result<Map<String, Long>> getStatistics() {
        try {
            Map<String, Long> statistics = renovationService.getStatistics();
            return Result.success(statistics);
        } catch (Exception e) {
            log.error("查询统计数据失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 查询已有开业筹备记录的合同ID列表（前端下拉框过滤用）
     */
    @GetMapping("/existing-contract-ids")
    @PreAuthorize("hasAnyAuthority('operation:renovation:list','operation:renovation:add')")
    public Result<List<Long>> getExistingContractIds() {
        try {
            List<Long> ids = renovationService.getExistingContractIds();
            return Result.success(ids);
        } catch (Exception e) {
            log.error("查询已有筹备记录的合同ID列表失败", e);
            return Result.error(e.getMessage());
        }
    }

    // ===== 装修费用管理 =====

    /**
     * 查询费用列表
     */
    @GetMapping("/{renovationId}/fees")
    @PreAuthorize("hasAnyAuthority('operation:renovation:query','operation:renovation:list')")
    public Result<List<RenovationFee>> getFees(@PathVariable @NotNull Long renovationId) {
        try {
            List<RenovationFee> fees = renovationFeeService.getByRenovationId(renovationId);
            return Result.success(fees);
        } catch (Exception e) {
            log.error("查询装修费用失败, renovationId={}", renovationId, e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 批量保存/更新费用记录
     */
    @PostMapping("/{renovationId}/fees")
    @PreAuthorize("hasAnyAuthority('operation:renovation:entry','operation:renovation:edit')")
    @Log(module = "开业筹备", function = "保存装修费用", description = "保存装修费用记录", businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> saveFees(@PathVariable @NotNull Long renovationId,
                                 @RequestBody List<RenovationFee> fees) {
        try {
            renovationFeeService.saveOrUpdateFees(renovationId, fees);
            return Result.success();
        } catch (Exception e) {
            log.error("保存装修费用失败, renovationId={}", renovationId, e);
            return Result.error(e.getMessage());
        }
    }

    // ===== 施工进度管理 =====

    /**
     * 查询进度记录列表
     */
    @GetMapping("/{renovationId}/progress")
    @PreAuthorize("hasAnyAuthority('operation:renovation:query','operation:renovation:list')")
    public Result<List<RenovationProgress>> getProgressList(@PathVariable @NotNull Long renovationId) {
        try {
            List<RenovationProgress> list = renovationProgressService.getByRenovationId(renovationId);
            return Result.success(list);
        } catch (Exception e) {
            log.error("查询施工进度失败, renovationId={}", renovationId, e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 添加施工进度记录
     */
    @PostMapping("/{renovationId}/progress")
    @PreAuthorize("hasAuthority('operation:renovation:edit')")
    @Log(module = "开业筹备", function = "添加施工进度", description = "添加施工进度记录", businessType = Log.BusinessType.INSERT, operationType = "ADD")
    public Result<Void> addProgress(@PathVariable @NotNull Long renovationId,
                                    @RequestBody RenovationProgress progress) {
        try {
            progress.setRenovationId(renovationId);
            renovationProgressService.addProgress(progress);
            return Result.success();
        } catch (Exception e) {
            log.error("添加施工进度失败, renovationId={}", renovationId, e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 发送整改通知
     */
    @PostMapping("/{renovationId}/rectification")
    @PreAuthorize("hasAuthority('operation:renovation:edit')")
    @Log(module = "开业筹备", function = "发送整改通知", description = "发送整改通知", businessType = Log.BusinessType.INSERT, operationType = "ADD")
    public Result<Void> addRectification(@PathVariable @NotNull Long renovationId,
                                         @RequestBody RenovationProgress rectification) {
        try {
            rectification.setRenovationId(renovationId);
            renovationProgressService.addRectification(rectification);
            return Result.success();
        } catch (Exception e) {
            log.error("发送整改通知失败, renovationId={}", renovationId, e);
            return Result.error(e.getMessage());
        }
    }
}
