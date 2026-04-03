package com.mallmanagesystem.controller;

import com.mallmanagesystem.annotation.Log;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.entity.MerchantIntention;
import com.mallmanagesystem.service.IMerchantIntentionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import com.mallmanagesystem.util.SecurityUtils;

import java.util.List;
import java.util.Map;

/**
 * 意向管理控制器
 *
 * @author system
 * @version 1.0.0
 * @since 2025-01-11
 */
@Slf4j
@RestController
@RequestMapping("/merchant/intention")
@RequiredArgsConstructor
@Validated
public class MerchantIntentionController {

    private final IMerchantIntentionService merchantIntentionService;

    @GetMapping("/page")
    @PreAuthorize("hasAuthority('merchant:intention:list')")
    public Result<PageResult<MerchantIntention>> getIntentionPage(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "20") Integer size,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Long merchantId,
            @RequestParam(required = false) Long assetId,
            @RequestParam(required = false) String intentionStatus,
            @RequestParam(required = false) String confirmationStatus) {
        try {
            // 组织过滤：非总部用户只能查看本组织数据
            Long effectiveOrgId = null;
            Integer orgLevel = SecurityUtils.getCurrentOrgLevel();
            if (orgLevel != null && orgLevel != 1) {
                effectiveOrgId = SecurityUtils.getCurrentOrgId();
            }
            PageResult<MerchantIntention> pageResult = merchantIntentionService.getIntentionPage(page, size, keyword, merchantId, assetId, intentionStatus, confirmationStatus, effectiveOrgId);
            return Result.success(pageResult);
        } catch (Exception e) {
            log.error("分页查询意向列表失败", e);
            return Result.error("查询意向列表失败");
        }
    }

    @GetMapping("/list")
    @PreAuthorize("hasAuthority('merchant:intention:list')")
    public Result<List<MerchantIntention>> getAllIntentions() {
        try {
            Long effectiveOrgId = getEffectiveOrgId();
            List<MerchantIntention> intentions = merchantIntentionService.getAllIntentions(effectiveOrgId);
            return Result.success(intentions);
        } catch (Exception e) {
            log.error("获取所有意向列表失败", e);
            return Result.error("获取意向列表失败");
        }
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('merchant:intention:query')")
    public Result<MerchantIntention> getIntentionById(@PathVariable @NotNull Long id) {
        try {
            MerchantIntention intention = merchantIntentionService.getIntentionById(id);
            return Result.success(intention);
        } catch (Exception e) {
            log.error("根据ID获取意向详情失败, id: {}", id, e);
            return Result.error(e.getMessage());
        }
    }

    @PostMapping("/create")
    @PreAuthorize("hasAuthority('merchant:intention:create')")
    @Log(module = "招商意向", function = "创建意向", description = "创建招商意向记录",
         businessType = Log.BusinessType.INSERT, operationType = "ADD")
    public Result<Void> createIntention(@Valid @RequestBody MerchantIntention intention) {
        try {
            boolean result = merchantIntentionService.createIntention(intention);
            if (result) {
                return Result.success();
            } else {
                return Result.error("创建意向失败");
            }
        } catch (Exception e) {
            log.error("创建意向失败", e);
            return Result.error(e.getMessage());
        }
    }

    @PutMapping("/update")
    @PreAuthorize("hasAuthority('merchant:intention:update')")
    @Log(module = "招商意向", function = "更新意向", description = "更新招商意向记录",
         businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> updateIntention(@Valid @RequestBody MerchantIntention intention) {
        try {
            boolean result = merchantIntentionService.updateIntention(intention);
            if (result) {
                return Result.success();
            } else {
                return Result.error("更新意向失败");
            }
        } catch (Exception e) {
            log.error("更新意向失败", e);
            return Result.error(e.getMessage());
        }
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('merchant:intention:delete')")
    @Log(module = "招商意向", function = "删除意向", description = "删除招商意向记录",
         businessType = Log.BusinessType.DELETE, operationType = "DELETE")
    public Result<Void> deleteIntention(@PathVariable @NotNull Long id) {
        try {
            boolean result = merchantIntentionService.deleteIntention(id);
            if (result) {
                return Result.success();
            } else {
                return Result.error("删除意向失败");
            }
        } catch (Exception e) {
            log.error("删除意向失败, id: {}", id, e);
            return Result.error(e.getMessage());
        }
    }

    @DeleteMapping("/batch")
    @PreAuthorize("hasAuthority('merchant:intention:delete')")
    public Result<Void> deleteIntentions(@RequestBody List<Long> ids) {
        try {
            boolean result = merchantIntentionService.deleteIntentions(ids);
            if (result) {
                return Result.success();
            } else {
                return Result.error("批量删除意向失败");
            }
        } catch (Exception e) {
            log.error("批量删除意向失败", e);
            return Result.error(e.getMessage());
        }
    }

    @PutMapping("/{id}/status/{intentionStatus}")
    @PreAuthorize("hasAuthority('merchant:intention:update')")
    public Result<Void> updateIntentionStatus(
            @PathVariable @NotNull Long id,
            @PathVariable String intentionStatus) {
        try {
            boolean result = merchantIntentionService.updateIntentionStatus(id, intentionStatus);
            if (result) {
                return Result.success();
            } else {
                return Result.error("更新意向状态失败");
            }
        } catch (Exception e) {
            log.error("更新意向状态失败, id: {}, intentionStatus: {}", id, intentionStatus, e);
            return Result.error(e.getMessage());
        }
    }

    @GetMapping("/check-no")
    @PreAuthorize("hasAuthority('merchant:intention:list')")
    public Result<Boolean> checkIntentionNoExists(
            @RequestParam @NotBlank String intentionNo,
            @RequestParam(required = false) Long excludeId) {
        try {
            boolean exists = merchantIntentionService.checkIntentionNoExists(intentionNo, excludeId);
            return Result.success(!exists);
        } catch (Exception e) {
            log.error("检查意向书编号是否存在失败, intentionNo: {}, excludeId: {}", intentionNo, excludeId, e);
            return Result.error("检查意向书编号失败");
        }
    }

    @GetMapping("/merchant/{merchantId}")
    @PreAuthorize("hasAuthority('merchant:intention:list')")
    public Result<List<MerchantIntention>> getIntentionsByMerchantId(@PathVariable @NotNull Long merchantId) {
        try {
            Long effectiveOrgId = getEffectiveOrgId();
            List<MerchantIntention> intentions = merchantIntentionService.getIntentionsByMerchantId(merchantId, effectiveOrgId);
            return Result.success(intentions);
        } catch (Exception e) {
            log.error("根据商户ID获取意向列表失败, merchantId: {}", merchantId, e);
            return Result.error("获取意向列表失败");
        }
    }

    @GetMapping("/asset/{assetId}")
    @PreAuthorize("hasAuthority('merchant:intention:list')")
    public Result<List<MerchantIntention>> getIntentionsByAssetId(@PathVariable @NotNull Long assetId) {
        try {
            Long effectiveOrgId = getEffectiveOrgId();
            List<MerchantIntention> intentions = merchantIntentionService.getIntentionsByAssetId(assetId, effectiveOrgId);
            return Result.success(intentions);
        } catch (Exception e) {
            log.error("根据资产ID获取意向列表失败, assetId: {}", assetId, e);
            return Result.error("获取意向列表失败");
        }
    }

    @GetMapping("/status/{intentionStatus}")
    @PreAuthorize("hasAuthority('merchant:intention:list')")
    public Result<List<MerchantIntention>> getIntentionsByStatus(@PathVariable String intentionStatus) {
        try {
            Long effectiveOrgId = getEffectiveOrgId();
            List<MerchantIntention> intentions = merchantIntentionService.getIntentionsByStatus(intentionStatus, effectiveOrgId);
            return Result.success(intentions);
        } catch (Exception e) {
            log.error("根据意向状态获取意向列表失败, intentionStatus: {}", intentionStatus, e);
            return Result.error("获取意向列表失败");
        }
    }

    @GetMapping("/expiring")
    @PreAuthorize("hasAuthority('merchant:intention:list')")
    public Result<List<MerchantIntention>> getExpiringIntentions(@RequestParam(defaultValue = "30") int days) {
        try {
            Long effectiveOrgId = getEffectiveOrgId();
            List<MerchantIntention> intentions = merchantIntentionService.getExpiringIntentions(days, effectiveOrgId);
            return Result.success(intentions);
        } catch (Exception e) {
            log.error("获取即将到期的意向列表失败, days: {}", days, e);
            return Result.error("获取即将到期意向列表失败");
        }
    }

    @GetMapping("/contract/{contractId}")
    @PreAuthorize("hasAuthority('merchant:intention:list')")
    public Result<List<MerchantIntention>> getIntentionsByContractId(@PathVariable @NotNull Long contractId) {
        try {
            Long effectiveOrgId = getEffectiveOrgId();
            List<MerchantIntention> intentions = merchantIntentionService.getIntentionsByContractId(contractId, effectiveOrgId);
            return Result.success(intentions);
        } catch (Exception e) {
            log.error("根据合同ID获取意向列表失败, contractId: {}", contractId, e);
            return Result.error("获取意向列表失败");
        }
    }

    @GetMapping("/active")
    @PreAuthorize("hasAuthority('merchant:intention:list')")
    public Result<List<MerchantIntention>> getActiveIntentions() {
        try {
            Long effectiveOrgId = getEffectiveOrgId();
            List<MerchantIntention> intentions = merchantIntentionService.getActiveIntentions(effectiveOrgId);
            return Result.success(intentions);
        } catch (Exception e) {
            log.error("获取有效的意向列表失败", e);
            return Result.error("获取有效意向列表失败");
        }
    }

    @PutMapping("/{id}/convert")
    @PreAuthorize("hasAuthority('merchant:intention:update')")
    public Result<Void> convertToContract(
            @PathVariable @NotNull Long id,
            @RequestParam @NotNull Long contractId) {
        try {
            boolean result = merchantIntentionService.convertToContract(id, contractId);
            if (result) {
                return Result.success();
            } else {
                return Result.error("转意向为合同失败");
            }
        } catch (Exception e) {
            log.error("转意向为合同失败, id: {}, contractId: {}", id, contractId, e);
            return Result.error(e.getMessage());
        }
    }

    @PutMapping("/{id}/cancel")
    @PreAuthorize("hasAuthority('merchant:intention:update')")
    public Result<Void> cancelIntention(
            @PathVariable @NotNull Long id,
            @RequestParam(required = false) String reason) {
        try {
            boolean result = merchantIntentionService.cancelIntention(id, reason);
            if (result) {
                return Result.success();
            } else {
                return Result.error("取消意向失败");
            }
        } catch (Exception e) {
            log.error("取消意向失败, id: {}", id, e);
            return Result.error(e.getMessage());
        }
    }

    @GetMapping("/statistics")
    @PreAuthorize("hasAuthority('merchant:intention:list')")
    public Result<Map<String, Object>> getIntentionStatistics() {
        try {
            Long effectiveOrgId = getEffectiveOrgId();
            Map<String, Object> statistics = merchantIntentionService.getIntentionStatistics(effectiveOrgId);
            return Result.success(statistics);
        } catch (Exception e) {
            log.error("获取意向统计信息失败", e);
            return Result.error("获取统计信息失败");
        }
    }

    // ========================================
    // 意向确认相关接口
    // ========================================

    /**
     * 生成意向确认单编号
     */
    @GetMapping("/confirm/generate-no")
    @PreAuthorize("hasAuthority('merchant:intention:create')")
    public Result<String> generateConfirmNo() {
        try {
            String confirmNo = merchantIntentionService.generateConfirmNo();
            return Result.success(confirmNo);
        } catch (Exception e) {
            log.error("生成意向确认单编号失败", e);
            return Result.error("生成确认单编号失败");
        }
    }

    /**
     * 提交意向确认审核
     */
    @PutMapping("/{id}/confirm/submit")
    @PreAuthorize("hasAuthority('merchant:intention:update')")
    public Result<Void> submitConfirm(@PathVariable @NotNull Long id) {
        try {
            boolean result = merchantIntentionService.submitConfirm(id);
            if (result) {
                return Result.success();
            } else {
                return Result.error("提交审核失败");
            }
        } catch (Exception e) {
            log.error("提交意向确认审核失败, id: {}", id, e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 审核通过意向确认单
     */
    @PutMapping("/{id}/confirm/approve")
    @PreAuthorize("hasAuthority('merchant:intention:approve')")
    public Result<Void> approveConfirm(
            @PathVariable @NotNull Long id,
            @RequestParam(required = false) String remark) {
        try {
            boolean result = merchantIntentionService.approveConfirm(id, remark);
            if (result) {
                return Result.success();
            } else {
                return Result.error("审核失败");
            }
        } catch (Exception e) {
            log.error("审核通过意向确认单失败, id: {}", id, e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 拒绝意向确认单
     */
    @PutMapping("/{id}/confirm/reject")
    @PreAuthorize("hasAuthority('merchant:intention:approve')")
    public Result<Void> rejectConfirm(
            @PathVariable @NotNull Long id,
            @RequestParam @NotBlank String reason) {
        try {
            boolean result = merchantIntentionService.rejectConfirm(id, reason);
            if (result) {
                return Result.success();
            } else {
                return Result.error("拒绝失败");
            }
        } catch (Exception e) {
            log.error("拒绝意向确认单失败, id: {}", id, e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 品牌方确认
     */
    @PutMapping("/{id}/confirm/brand")
    @PreAuthorize("hasAuthority('merchant:intention:update')")
    public Result<Void> brandConfirm(
            @PathVariable @NotNull Long id,
            @RequestParam(required = false) String remark) {
        try {
            boolean result = merchantIntentionService.brandConfirm(id, remark);
            if (result) {
                return Result.success();
            } else {
                return Result.error("品牌确认失败");
            }
        } catch (Exception e) {
            log.error("品牌确认失败, id: {}", id, e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 作废意向确认单
     */
    @PutMapping("/{id}/confirm/void")
    @PreAuthorize("hasAuthority('merchant:intention:update')")
    public Result<Void> voidConfirm(
            @PathVariable @NotNull Long id,
            @RequestParam @NotBlank String reason) {
        try {
            boolean result = merchantIntentionService.voidConfirm(id, reason);
            if (result) {
                return Result.success();
            } else {
                return Result.error("作废失败");
            }
        } catch (Exception e) {
            log.error("作废意向确认单失败, id: {}", id, e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 检查意向确认单编号是否存在
     */
    @GetMapping("/confirm/check-no")
    @PreAuthorize("hasAuthority('merchant:intention:list')")
    public Result<Boolean> checkConfirmationNoExists(
            @RequestParam @NotBlank String confirmationNo,
            @RequestParam(required = false) Long excludeId) {
        try {
            boolean exists = merchantIntentionService.checkConfirmationNoExists(confirmationNo, excludeId);
            return Result.success(!exists);
        } catch (Exception e) {
            log.error("检查意向确认单编号是否存在失败, confirmationNo: {}, excludeId: {}", confirmationNo, excludeId, e);
            return Result.error("检查确认单编号失败");
        }
    }

    /**
     * 获取有效的组织ID：非总部用户只能查看本组织数据
     */
    private Long getEffectiveOrgId() {
        Integer orgLevel = SecurityUtils.getCurrentOrgLevel();
        if (orgLevel != null && orgLevel != 1) {
            return SecurityUtils.getCurrentOrgId();
        }
        return null;
    }
}
