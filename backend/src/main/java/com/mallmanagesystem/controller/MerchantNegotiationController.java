package com.mallmanagesystem.controller;

import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.entity.MerchantNegotiation;
import com.mallmanagesystem.service.IMerchantNegotiationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import javax.validation.constraints.NotNull;
import java.util.List;
import java.util.Map;

/**
 * 商户洽谈记录管理控制器
 *
 * @author system
 * @version 1.0.0
 * @since 2025-01-11
 */
@Slf4j
@RestController
@RequestMapping("/merchant/negotiation")
@RequiredArgsConstructor
@Validated
public class MerchantNegotiationController {

    private final IMerchantNegotiationService merchantNegotiationService;

    @GetMapping("/page")
    @PreAuthorize("hasAuthority('merchant:negotiation:list')")
    public Result<PageResult<MerchantNegotiation>> getNegotiationPage(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "20") Integer size,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Long merchantId,
            @RequestParam(required = false) String brandId,
            @RequestParam(required = false) Long assetId,
            @RequestParam(required = false) String negotiationType,
            @RequestParam(required = false) String result) {
        try {
            PageResult<MerchantNegotiation> pageResult = merchantNegotiationService.getNegotiationPage(page, size, keyword, merchantId, brandId, assetId, negotiationType, result);
            return Result.success(pageResult);
        } catch (Exception e) {
            log.error("分页查询洽谈记录列表失败", e);
            return Result.error("查询洽谈记录列表失败");
        }
    }

    @GetMapping("/list")
    @PreAuthorize("hasAuthority('merchant:negotiation:list')")
    public Result<List<MerchantNegotiation>> getAllNegotiations() {
        try {
            List<MerchantNegotiation> negotiations = merchantNegotiationService.getAllNegotiations();
            return Result.success(negotiations);
        } catch (Exception e) {
            log.error("获取所有洽谈记录列表失败", e);
            return Result.error("获取洽谈记录列表失败");
        }
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('merchant:negotiation:query')")
    public Result<MerchantNegotiation> getNegotiationById(@PathVariable @NotNull Long id) {
        try {
            MerchantNegotiation negotiation = merchantNegotiationService.getNegotiationById(id);
            return Result.success(negotiation);
        } catch (Exception e) {
            log.error("根据ID获取洽谈记录详情失败, id: {}", id, e);
            return Result.error(e.getMessage());
        }
    }

    @PostMapping("/create")
    @PreAuthorize("hasAuthority('merchant:negotiation:add')")
    public Result<Void> createNegotiation(@Valid @RequestBody MerchantNegotiation negotiation) {
        try {
            boolean result = merchantNegotiationService.createNegotiation(negotiation);
            if (result) {
                return Result.success();
            } else {
                return Result.error("创建洽谈记录失败");
            }
        } catch (Exception e) {
            log.error("创建洽谈记录失败", e);
            return Result.error(e.getMessage());
        }
    }

    @PutMapping("/update")
    @PreAuthorize("hasAuthority('merchant:negotiation:edit')")
    public Result<Void> updateNegotiation(@Valid @RequestBody MerchantNegotiation negotiation) {
        try {
            boolean result = merchantNegotiationService.updateNegotiation(negotiation);
            if (result) {
                return Result.success();
            } else {
                return Result.error("更新洽谈记录失败");
            }
        } catch (Exception e) {
            log.error("更新洽谈记录失败", e);
            return Result.error(e.getMessage());
        }
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('merchant:negotiation:remove')")
    public Result<Void> deleteNegotiation(@PathVariable @NotNull Long id) {
        try {
            boolean result = merchantNegotiationService.deleteNegotiation(id);
            if (result) {
                return Result.success();
            } else {
                return Result.error("删除洽谈记录失败");
            }
        } catch (Exception e) {
            log.error("删除洽谈记录失败, id: {}", id, e);
            return Result.error(e.getMessage());
        }
    }

    @DeleteMapping("/batch")
    @PreAuthorize("hasAuthority('merchant:negotiation:remove')")
    public Result<Void> deleteNegotiations(@RequestBody List<Long> ids) {
        try {
            boolean result = merchantNegotiationService.deleteNegotiations(ids);
            if (result) {
                return Result.success();
            } else {
                return Result.error("批量删除洽谈记录失败");
            }
        } catch (Exception e) {
            log.error("批量删除洽谈记录失败", e);
            return Result.error(e.getMessage());
        }
    }

    @PutMapping("/{id}/status/{status}")
    @PreAuthorize("hasAuthority('merchant:negotiation:edit')")
    public Result<Void> updateNegotiationStatus(
            @PathVariable @NotNull Long id,
            @PathVariable @NotNull Integer status) {
        try {
            boolean result = merchantNegotiationService.updateNegotiationStatus(id, status);
            if (result) {
                return Result.success();
            } else {
                return Result.error("更新洽谈记录状态失败");
            }
        } catch (Exception e) {
            log.error("更新洽谈记录状态失败, id: {}, status: {}", id, status, e);
            return Result.error(e.getMessage());
        }
    }

    @GetMapping("/merchant/{merchantId}")
    @PreAuthorize("hasAuthority('merchant:negotiation:list')")
    public Result<List<MerchantNegotiation>> getNegotiationsByMerchantId(@PathVariable @NotNull Long merchantId) {
        try {
            List<MerchantNegotiation> negotiations = merchantNegotiationService.getNegotiationsByMerchantId(merchantId);
            return Result.success(negotiations);
        } catch (Exception e) {
            log.error("根据商户ID获取洽谈记录列表失败, merchantId: {}", merchantId, e);
            return Result.error("获取洽谈记录列表失败");
        }
    }

    @GetMapping("/task/{taskId}")
    @PreAuthorize("hasAuthority('merchant:negotiation:list')")
    public Result<List<MerchantNegotiation>> getNegotiationsByTaskId(@PathVariable @NotNull Long taskId) {
        try {
            List<MerchantNegotiation> negotiations = merchantNegotiationService.getNegotiationsByTaskId(taskId);
            return Result.success(negotiations);
        } catch (Exception e) {
            log.error("根据任务ID获取洽谈记录列表失败, taskId: {}", taskId, e);
            return Result.error("获取洽谈记录列表失败");
        }
    }

    @GetMapping("/intention/{intentionId}")
    @PreAuthorize("hasAuthority('merchant:negotiation:list')")
    public Result<List<MerchantNegotiation>> getNegotiationsByIntentionId(@PathVariable @NotNull Long intentionId) {
        try {
            List<MerchantNegotiation> negotiations = merchantNegotiationService.getNegotiationsByIntentionId(intentionId);
            return Result.success(negotiations);
        } catch (Exception e) {
            log.error("根据意向ID获取洽谈记录列表失败, intentionId: {}", intentionId, e);
            return Result.error("获取洽谈记录列表失败");
        }
    }

    @GetMapping("/result/{result}")
    @PreAuthorize("hasAuthority('merchant:negotiation:list')")
    public Result<List<MerchantNegotiation>> getNegotiationsByResult(@PathVariable String result) {
        try {
            List<MerchantNegotiation> negotiations = merchantNegotiationService.getNegotiationsByResult(result);
            return Result.success(negotiations);
        } catch (Exception e) {
            log.error("根据洽谈结果获取记录列表失败, result: {}", result, e);
            return Result.error("获取洽谈记录列表失败");
        }
    }

    @GetMapping("/negotiator/{negotiator}")
    @PreAuthorize("hasAuthority('merchant:negotiation:list')")
    public Result<List<MerchantNegotiation>> getNegotiationsByNegotiator(@PathVariable String negotiator) {
        try {
            List<MerchantNegotiation> negotiations = merchantNegotiationService.getNegotiationsByNegotiator(negotiator);
            return Result.success(negotiations);
        } catch (Exception e) {
            log.error("根据洽谈负责人获取记录列表失败, negotiator: {}", negotiator, e);
            return Result.error("获取洽谈记录列表失败");
        }
    }

    @GetMapping("/pending-follow-ups")
    @PreAuthorize("hasAuthority('merchant:negotiation:list')")
    public Result<List<MerchantNegotiation>> getPendingFollowUps() {
        try {
            List<MerchantNegotiation> negotiations = merchantNegotiationService.getPendingFollowUps();
            return Result.success(negotiations);
        } catch (Exception e) {
            log.error("获取需要跟进的洽谈记录失败", e);
            return Result.error("获取需要跟进的洽谈记录失败");
        }
    }

    @GetMapping("/recent")
    @PreAuthorize("hasAuthority('merchant:negotiation:list')")
    public Result<List<MerchantNegotiation>> getRecentNegotiations(@RequestParam(defaultValue = "10") int limit) {
        try {
            List<MerchantNegotiation> negotiations = merchantNegotiationService.getRecentNegotiations(limit);
            return Result.success(negotiations);
        } catch (Exception e) {
            log.error("获取最近的洽谈记录失败, limit: {}", limit, e);
            return Result.error("获取最近洽谈记录失败");
        }
    }

    @GetMapping("/statistics")
    @PreAuthorize("hasAuthority('merchant:negotiation:list')")
    public Result<Map<String, Object>> getNegotiationStatistics() {
        try {
            Map<String, Object> statistics = merchantNegotiationService.getNegotiationStatistics();
            return Result.success(statistics);
        } catch (Exception e) {
            log.error("获取洽谈记录统计信息失败", e);
            return Result.error("获取统计信息失败");
        }
    }
}
