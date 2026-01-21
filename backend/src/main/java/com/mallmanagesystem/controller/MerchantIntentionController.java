package com.mallmanagesystem.controller;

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
            @RequestParam(required = false) String intentionStatus) {
        try {
            PageResult<MerchantIntention> pageResult = merchantIntentionService.getIntentionPage(page, size, keyword, merchantId, assetId, intentionStatus);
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
            List<MerchantIntention> intentions = merchantIntentionService.getAllIntentions();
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
            List<MerchantIntention> intentions = merchantIntentionService.getIntentionsByMerchantId(merchantId);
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
            List<MerchantIntention> intentions = merchantIntentionService.getIntentionsByAssetId(assetId);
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
            List<MerchantIntention> intentions = merchantIntentionService.getIntentionsByStatus(intentionStatus);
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
            List<MerchantIntention> intentions = merchantIntentionService.getExpiringIntentions(days);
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
            List<MerchantIntention> intentions = merchantIntentionService.getIntentionsByContractId(contractId);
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
            List<MerchantIntention> intentions = merchantIntentionService.getActiveIntentions();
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
            Map<String, Object> statistics = merchantIntentionService.getIntentionStatistics();
            return Result.success(statistics);
        } catch (Exception e) {
            log.error("获取意向统计信息失败", e);
            return Result.error("获取统计信息失败");
        }
    }
}
