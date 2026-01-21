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
 * @version 1.0.0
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
            @RequestParam(required = false) Long businessTypeId) {
        try {
            PageResult<MerchantPolicy> result = merchantPolicyService.getPolicyPage(page, size, keyword, policyType, businessTypeId);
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
    @PreAuthorize("hasAuthority('merchant:policy:create')")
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
    @PreAuthorize("hasAuthority('merchant:policy:update')")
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
    @PreAuthorize("hasAuthority('merchant:policy:delete')")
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
    @PreAuthorize("hasAuthority('merchant:policy:delete')")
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
    @PreAuthorize("hasAuthority('merchant:policy:update')")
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
}
