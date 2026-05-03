package com.mallmanagesystem.controller;

import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.entity.MerchantPolicy;
import com.mallmanagesystem.service.IMerchantPolicyService;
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
 * 招商政策管理控制器
 *
 * <p>异常处理统一交由 GlobalExceptionHandler，方法体不再做冗余 try-catch。
 *
 * @author system
 * @version 2.0.0 - 大政策+资源政策重构
 * @since 2025-01-11
 */
@Slf4j
@RestController
@RequestMapping("/merchant/policy")
@RequiredArgsConstructor
@Validated
public class MerchantPolicyController {

    private final IMerchantPolicyService merchantPolicyService;

    @GetMapping("/page")
    @PreAuthorize("hasAuthority('merchant:policy:list')")
    public Result<PageResult<MerchantPolicy>> getPolicyPage(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "20") Integer size,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String policyType,
            @RequestParam(required = false) Long businessTypeId,
            @RequestParam(required = false) Long assetTypeId,
            @RequestParam(required = false) Integer policyLevel,
            @RequestParam(required = false) Integer year) {
        return Result.success(merchantPolicyService.getPolicyPage(page, size, keyword, policyType, businessTypeId, assetTypeId, policyLevel, year));
    }

    @GetMapping("/list")
    @PreAuthorize("hasAuthority('merchant:policy:list')")
    public Result<List<MerchantPolicy>> getAllPolicies() {
        return Result.success(merchantPolicyService.getAllPolicies());
    }

    @GetMapping("/active")
    @PreAuthorize("hasAuthority('merchant:policy:list')")
    public Result<List<MerchantPolicy>> getActivePolicies() {
        return Result.success(merchantPolicyService.getActivePolicies());
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('merchant:policy:query')")
    public Result<MerchantPolicy> getPolicyById(@PathVariable @NotNull Long id) {
        return Result.success(merchantPolicyService.getPolicyById(id));
    }

    @PostMapping("/create")
    @PreAuthorize("hasAuthority('merchant:policy:add')")
    public Result<Void> createPolicy(@Valid @RequestBody MerchantPolicy policy) {
        boolean result = merchantPolicyService.createPolicy(policy);
        return result ? Result.success() : Result.error("创建招商政策失败");
    }

    @PutMapping("/update")
    @PreAuthorize("hasAuthority('merchant:policy:edit')")
    public Result<Void> updatePolicy(@Valid @RequestBody MerchantPolicy policy) {
        boolean result = merchantPolicyService.updatePolicy(policy);
        return result ? Result.success() : Result.error("更新招商政策失败");
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('merchant:policy:remove')")
    public Result<Void> deletePolicy(@PathVariable @NotNull Long id) {
        boolean result = merchantPolicyService.deletePolicy(id);
        return result ? Result.success() : Result.error("删除招商政策失败");
    }

    @DeleteMapping("/batch")
    @PreAuthorize("hasAuthority('merchant:policy:remove')")
    public Result<Void> deletePolicies(@RequestBody List<Long> ids) {
        boolean result = merchantPolicyService.deletePolicies(ids);
        return result ? Result.success() : Result.error("批量删除招商政策失败");
    }

    @PutMapping("/{id}/status/{status}")
    @PreAuthorize("hasAuthority('merchant:policy:edit')")
    public Result<Void> updatePolicyStatus(
            @PathVariable @NotNull Long id,
            @PathVariable @NotNull Integer status) {
        boolean result = merchantPolicyService.updatePolicyStatus(id, status);
        return result ? Result.success() : Result.error("更新招商政策状态失败");
    }

    @GetMapping("/check-name")
    @PreAuthorize("hasAuthority('merchant:policy:list')")
    public Result<Boolean> checkPolicyNameExists(
            @RequestParam @NotBlank String policyName,
            @RequestParam(required = false) Long excludeId) {
        boolean exists = merchantPolicyService.checkPolicyNameExists(policyName, excludeId);
        return Result.success(!exists);
    }

    @GetMapping("/business-type/{businessTypeId}")
    @PreAuthorize("hasAuthority('merchant:policy:list')")
    public Result<List<MerchantPolicy>> getPoliciesByBusinessTypeId(@PathVariable @NotNull Long businessTypeId) {
        return Result.success(merchantPolicyService.getPoliciesByBusinessTypeId(businessTypeId));
    }

    @GetMapping("/effective")
    @PreAuthorize("hasAuthority('merchant:policy:list')")
    public Result<List<MerchantPolicy>> getEffectivePolicies() {
        return Result.success(merchantPolicyService.getEffectivePolicies());
    }

    @GetMapping("/type/{policyType}")
    @PreAuthorize("hasAuthority('merchant:policy:list')")
    public Result<List<MerchantPolicy>> getPoliciesByType(@PathVariable @NotBlank String policyType) {
        return Result.success(merchantPolicyService.getPoliciesByType(policyType));
    }

    @GetMapping("/statistics")
    @PreAuthorize("hasAuthority('merchant:policy:list')")
    public Result<Map<String, Object>> getPolicyStatistics() {
        return Result.success(merchantPolicyService.getPolicyStatistics());
    }

    // ========== 资源政策相关接口 ==========

    /**
     * 查询大政策下的资源政策列表
     */
    @GetMapping("/{parentId}/assets")
    @PreAuthorize("hasAuthority('merchant:policy:list')")
    public Result<List<MerchantPolicy>> getAssetPolicies(
            @PathVariable @NotNull Long parentId,
            @RequestParam(required = false) String keyword) {
        return Result.success(merchantPolicyService.getAssetPolicies(parentId, keyword));
    }

    /**
     * 从大政策快照创建资源政策
     */
    @PostMapping("/{parentId}/assets/create")
    @PreAuthorize("hasAuthority('merchant:policy:add')")
    public Result<MerchantPolicy> createAssetPolicy(
            @PathVariable @NotNull Long parentId,
            @RequestBody Map<String, Long> body) {
        Long assetId = body.get("assetId");
        return Result.success(merchantPolicyService.createAssetPolicy(parentId, assetId));
    }

    /**
     * 批量创建资源政策
     */
    @PostMapping("/{parentId}/assets/batch")
    @PreAuthorize("hasAuthority('merchant:policy:add')")
    public Result<Map<String, Object>> batchCreateAssetPolicies(
            @PathVariable @NotNull Long parentId,
            @RequestBody List<Long> assetIds) {
        int count = merchantPolicyService.batchCreateAssetPolicies(parentId, assetIds);
        Map<String, Object> data = new java.util.HashMap<>();
        data.put("created", count);
        data.put("total", assetIds.size());
        return Result.success(data);
    }

    /**
     * 查询可用资源列表（排除已绑定的）
     */
    @GetMapping("/{parentId}/available-assets")
    @PreAuthorize("hasAuthority('merchant:policy:list')")
    public Result<List<Map<String, Object>>> getAvailableAssets(
            @PathVariable @NotNull Long parentId,
            @RequestParam(required = false) Long assetTypeId,
            @RequestParam(required = false) Long buildingId,
            @RequestParam(required = false) Long floorId,
            @RequestParam(required = false) String shopType) {
        return Result.success(merchantPolicyService.getAvailableAssets(parentId, assetTypeId, buildingId, floorId, shopType));
    }
}
