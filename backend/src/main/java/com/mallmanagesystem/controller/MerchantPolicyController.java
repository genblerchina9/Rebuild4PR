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
        try {
            PageResult<MerchantPolicy> result = merchantPolicyService.getPolicyPage(page, size, keyword, policyType, businessTypeId, assetTypeId, policyLevel, year);
            return Result.success(result);
        } catch (Exception e) {
            log.error("分页查询招商政策列表失败", e);
            return Result.error("查询招商政策列表失败");
        }
    }

    @GetMapping("/list")
    @PreAuthorize("hasAuthority('merchant:policy:list')")
    public Result<List<MerchantPolicy>> getAllPolicies() {
        try {
            List<MerchantPolicy> policies = merchantPolicyService.getAllPolicies();
            return Result.success(policies);
        } catch (Exception e) {
            log.error("获取所有招商政策列表失败", e);
            return Result.error("获取招商政策列表失败");
        }
    }

    @GetMapping("/active")
    @PreAuthorize("hasAuthority('merchant:policy:list')")
    public Result<List<MerchantPolicy>> getActivePolicies() {
        try {
            List<MerchantPolicy> policies = merchantPolicyService.getActivePolicies();
            return Result.success(policies);
        } catch (Exception e) {
            log.error("获取启用的大政策列表失败", e);
            return Result.error("获取启用的大政策列表失败");
        }
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('merchant:policy:query')")
    public Result<MerchantPolicy> getPolicyById(@PathVariable @NotNull Long id) {
        try {
            MerchantPolicy policy = merchantPolicyService.getPolicyById(id);
            return Result.success(policy);
        } catch (Exception e) {
            log.error("根据ID获取招商政策详情失败, id: {}", id, e);
            return Result.error(e.getMessage());
        }
    }

    @PostMapping("/create")
    @PreAuthorize("hasAuthority('merchant:policy:add')")
    public Result<Void> createPolicy(@Valid @RequestBody MerchantPolicy policy) {
        try {
            boolean result = merchantPolicyService.createPolicy(policy);
            if (result) {
                return Result.success();
            } else {
                return Result.error("创建招商政策失败");
            }
        } catch (Exception e) {
            log.error("创建招商政策失败", e);
            return Result.error(e.getMessage());
        }
    }

    @PutMapping("/update")
    @PreAuthorize("hasAuthority('merchant:policy:edit')")
    public Result<Void> updatePolicy(@Valid @RequestBody MerchantPolicy policy) {
        try {
            boolean result = merchantPolicyService.updatePolicy(policy);
            if (result) {
                return Result.success();
            } else {
                return Result.error("更新招商政策失败");
            }
        } catch (Exception e) {
            log.error("更新招商政策失败", e);
            return Result.error(e.getMessage());
        }
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('merchant:policy:remove')")
    public Result<Void> deletePolicy(@PathVariable @NotNull Long id) {
        try {
            boolean result = merchantPolicyService.deletePolicy(id);
            if (result) {
                return Result.success();
            } else {
                return Result.error("删除招商政策失败");
            }
        } catch (Exception e) {
            log.error("删除招商政策失败, id: {}", id, e);
            return Result.error(e.getMessage());
        }
    }

    @DeleteMapping("/batch")
    @PreAuthorize("hasAuthority('merchant:policy:remove')")
    public Result<Void> deletePolicies(@RequestBody List<Long> ids) {
        try {
            boolean result = merchantPolicyService.deletePolicies(ids);
            if (result) {
                return Result.success();
            } else {
                return Result.error("批量删除招商政策失败");
            }
        } catch (Exception e) {
            log.error("批量删除招商政策失败", e);
            return Result.error(e.getMessage());
        }
    }

    @PutMapping("/{id}/status/{status}")
    @PreAuthorize("hasAuthority('merchant:policy:edit')")
    public Result<Void> updatePolicyStatus(
            @PathVariable @NotNull Long id,
            @PathVariable @NotNull Integer status) {
        try {
            boolean result = merchantPolicyService.updatePolicyStatus(id, status);
            if (result) {
                return Result.success();
            } else {
                return Result.error("更新招商政策状态失败");
            }
        } catch (Exception e) {
            log.error("更新招商政策状态失败, id: {}, status: {}", id, status, e);
            return Result.error(e.getMessage());
        }
    }

    @GetMapping("/check-name")
    @PreAuthorize("hasAuthority('merchant:policy:list')")
    public Result<Boolean> checkPolicyNameExists(
            @RequestParam @NotBlank String policyName,
            @RequestParam(required = false) Long excludeId) {
        try {
            boolean exists = merchantPolicyService.checkPolicyNameExists(policyName, excludeId);
            return Result.success(!exists);
        } catch (Exception e) {
            log.error("检查政策名称是否存在失败, policyName: {}, excludeId: {}", policyName, excludeId, e);
            return Result.error("检查政策名称失败");
        }
    }

    @GetMapping("/business-type/{businessTypeId}")
    @PreAuthorize("hasAuthority('merchant:policy:list')")
    public Result<List<MerchantPolicy>> getPoliciesByBusinessTypeId(@PathVariable @NotNull Long businessTypeId) {
        try {
            List<MerchantPolicy> policies = merchantPolicyService.getPoliciesByBusinessTypeId(businessTypeId);
            return Result.success(policies);
        } catch (Exception e) {
            log.error("根据业态ID获取政策列表失败, businessTypeId: {}", businessTypeId, e);
            return Result.error("获取政策列表失败");
        }
    }

    @GetMapping("/effective")
    @PreAuthorize("hasAuthority('merchant:policy:list')")
    public Result<List<MerchantPolicy>> getEffectivePolicies() {
        try {
            List<MerchantPolicy> policies = merchantPolicyService.getEffectivePolicies();
            return Result.success(policies);
        } catch (Exception e) {
            log.error("获取有效期内的政策列表失败", e);
            return Result.error("获取有效政策列表失败");
        }
    }

    @GetMapping("/type/{policyType}")
    @PreAuthorize("hasAuthority('merchant:policy:list')")
    public Result<List<MerchantPolicy>> getPoliciesByType(@PathVariable @NotBlank String policyType) {
        try {
            List<MerchantPolicy> policies = merchantPolicyService.getPoliciesByType(policyType);
            return Result.success(policies);
        } catch (Exception e) {
            log.error("根据政策类型获取政策列表失败, policyType: {}", policyType, e);
            return Result.error("获取政策列表失败");
        }
    }

    @GetMapping("/statistics")
    @PreAuthorize("hasAuthority('merchant:policy:list')")
    public Result<Map<String, Object>> getPolicyStatistics() {
        try {
            Map<String, Object> statistics = merchantPolicyService.getPolicyStatistics();
            return Result.success(statistics);
        } catch (Exception e) {
            log.error("获取招商政策统计信息失败", e);
            return Result.error("获取统计信息失败");
        }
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
        try {
            List<MerchantPolicy> list = merchantPolicyService.getAssetPolicies(parentId, keyword);
            return Result.success(list);
        } catch (Exception e) {
            log.error("查询资源政策列表失败, parentId: {}", parentId, e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 从大政策快照创建资源政策
     */
    @PostMapping("/{parentId}/assets/create")
    @PreAuthorize("hasAuthority('merchant:policy:add')")
    public Result<MerchantPolicy> createAssetPolicy(
            @PathVariable @NotNull Long parentId,
            @RequestBody Map<String, Long> body) {
        try {
            Long assetId = body.get("assetId");
            MerchantPolicy result = merchantPolicyService.createAssetPolicy(parentId, assetId);
            return Result.success(result);
        } catch (Exception e) {
            log.error("创建资源政策失败, parentId: {}", parentId, e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 批量创建资源政策
     */
    @PostMapping("/{parentId}/assets/batch")
    @PreAuthorize("hasAuthority('merchant:policy:add')")
    public Result<Map<String, Object>> batchCreateAssetPolicies(
            @PathVariable @NotNull Long parentId,
            @RequestBody List<Long> assetIds) {
        try {
            int count = merchantPolicyService.batchCreateAssetPolicies(parentId, assetIds);
            Map<String, Object> data = new java.util.HashMap<>();
            data.put("created", count);
            data.put("total", assetIds.size());
            return Result.success(data);
        } catch (Exception e) {
            log.error("批量创建资源政策失败, parentId: {}", parentId, e);
            return Result.error(e.getMessage());
        }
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
        try {
            List<Map<String, Object>> list = merchantPolicyService.getAvailableAssets(parentId, assetTypeId, buildingId, floorId, shopType);
            return Result.success(list);
        } catch (Exception e) {
            log.error("查询可用资源列表失败, parentId: {}", parentId, e);
            return Result.error(e.getMessage());
        }
    }
}
