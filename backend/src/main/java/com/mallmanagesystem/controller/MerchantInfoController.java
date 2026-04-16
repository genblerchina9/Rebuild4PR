package com.mallmanagesystem.controller;

import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.entity.MerchantInfo;
import com.mallmanagesystem.service.IMerchantInfoService;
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
 * 商户信息管理控制器
 *
 * @author system
 * @version 1.0.0
 * @since 2025-01-11
 */
@Slf4j
@RestController
@RequestMapping("/merchant/info")
@RequiredArgsConstructor
@Validated
public class MerchantInfoController {

    private final IMerchantInfoService merchantInfoService;

    @GetMapping("/page")
    @PreAuthorize("hasAuthority('merchant:info:list')")
    public Result<PageResult<MerchantInfo>> getMerchantPage(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "20") Integer size,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String status) {
        try {
            PageResult<MerchantInfo> result = merchantInfoService.getMerchantPage(page, size, keyword, status);
            return Result.success(result);
        } catch (Exception e) {
            log.error("分页查询商户列表失败", e);
            return Result.error("查询商户列表失败");
        }
    }

    @GetMapping("/list")
    @PreAuthorize("hasAuthority('merchant:info:list')")
    public Result<List<MerchantInfo>> getAllMerchants() {
        try {
            List<MerchantInfo> merchants = merchantInfoService.getAllMerchants();
            return Result.success(merchants);
        } catch (Exception e) {
            log.error("获取所有商户列表失败", e);
            return Result.error("获取商户列表失败");
        }
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('merchant:info:query')")
    public Result<MerchantInfo> getMerchantById(@PathVariable @NotNull Long id) {
        try {
            MerchantInfo merchant = merchantInfoService.getMerchantById(id);
            return Result.success(merchant);
        } catch (Exception e) {
            log.error("根据ID获取商户详情失败, id: {}", id, e);
            return Result.error(e.getMessage());
        }
    }

    @PostMapping("/create")
    @PreAuthorize("hasAuthority('merchant:info:create')")
    public Result<MerchantInfo> createMerchant(@Valid @RequestBody MerchantInfo merchant) {
        try {
            boolean result = merchantInfoService.createMerchant(merchant);
            if (result) {
                return Result.success(merchant);
            } else {
                return Result.error("创建商户失败");
            }
        } catch (Exception e) {
            log.error("创建商户失败", e);
            return Result.error(e.getMessage());
        }
    }

    @PutMapping("/update")
    @PreAuthorize("hasAuthority('merchant:info:update')")
    public Result<Void> updateMerchant(@Valid @RequestBody MerchantInfo merchant) {
        try {
            boolean result = merchantInfoService.updateMerchant(merchant);
            if (result) {
                return Result.success();
            } else {
                return Result.error("更新商户失败");
            }
        } catch (Exception e) {
            log.error("更新商户失败", e);
            return Result.error(e.getMessage());
        }
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('merchant:info:delete')")
    public Result<Void> deleteMerchant(@PathVariable @NotNull Long id) {
        try {
            boolean result = merchantInfoService.deleteMerchant(id);
            if (result) {
                return Result.success();
            } else {
                return Result.error("删除商户失败");
            }
        } catch (Exception e) {
            log.error("删除商户失败, id: {}", id, e);
            return Result.error(e.getMessage());
        }
    }

    @DeleteMapping("/batch")
    @PreAuthorize("hasAuthority('merchant:info:delete')")
    public Result<Void> deleteMerchants(@RequestBody List<Long> ids) {
        try {
            boolean result = merchantInfoService.deleteMerchants(ids);
            if (result) {
                return Result.success();
            } else {
                return Result.error("批量删除商户失败");
            }
        } catch (Exception e) {
            log.error("批量删除商户失败", e);
            return Result.error("批量删除商户失败");
        }
    }

    @PutMapping("/{id}/status/{status}")
    @PreAuthorize("hasAuthority('merchant:info:update')")
    public Result<Void> updateMerchantStatus(
            @PathVariable @NotNull Long id,
            @PathVariable @NotNull Integer status) {
        try {
            boolean result = merchantInfoService.updateMerchantStatus(id, status);
            if (result) {
                return Result.success();
            } else {
                return Result.error("更新商户状态失败");
            }
        } catch (Exception e) {
            log.error("更新商户状态失败, id: {}, status: {}", id, status, e);
            return Result.error(e.getMessage());
        }
    }

    @PutMapping("/{id}/business-status/{merchantStatus}")
    @PreAuthorize("hasAuthority('merchant:info:update')")
    public Result<Void> updateMerchantBusinessStatus(
            @PathVariable @NotNull Long id,
            @PathVariable @NotBlank String merchantStatus) {
        try {
            boolean result = merchantInfoService.updateMerchantBusinessStatus(id, merchantStatus);
            if (result) {
                return Result.success();
            } else {
                return Result.error("更新商户业务状态失败");
            }
        } catch (Exception e) {
            log.error("更新商户业务状态失败, id: {}, status: {}", id, merchantStatus, e);
            return Result.error(e.getMessage());
        }
    }

    @GetMapping("/check-code")
    @PreAuthorize("hasAuthority('merchant:info:list')")
    public Result<Boolean> checkMerchantCodeExists(
            @RequestParam @NotBlank String merchantCode,
            @RequestParam(required = false) Long excludeId) {
        try {
            boolean exists = merchantInfoService.checkMerchantCodeExists(merchantCode, excludeId);
            return Result.success(!exists);
        } catch (Exception e) {
            log.error("检查商户编码是否存在失败, merchantCode: {}, excludeId: {}", merchantCode, excludeId, e);
            return Result.error("检查商户编码失败");
        }
    }

    @GetMapping("/status/{merchantStatus}")
    @PreAuthorize("hasAuthority('merchant:info:list')")
    public Result<List<MerchantInfo>> getMerchantsByStatus(@PathVariable @NotBlank String merchantStatus) {
        try {
            List<MerchantInfo> merchants = merchantInfoService.getMerchantsByStatus(merchantStatus);
            return Result.success(merchants);
        } catch (Exception e) {
            log.error("根据业务状态获取商户列表失败, merchantStatus: {}", merchantStatus, e);
            return Result.error("获取商户列表失败");
        }
    }

    @GetMapping("/brands/{merchantId}")
    @PreAuthorize("hasAuthority('merchant:info:list')")
    public Result<List<Long>> getBrandsByMerchant(@PathVariable @NotNull Long merchantId) {
        try {
            List<Long> brandIds = merchantInfoService.getBrandIdsByMerchantId(merchantId);
            return Result.success(brandIds);
        } catch (Exception e) {
            log.error("获取商户品牌列表失败, merchantId: {}", merchantId, e);
            return Result.error("获取商户品牌列表失败");
        }
    }

    @GetMapping("/brand/{brandId}")
    @PreAuthorize("hasAuthority('merchant:info:list')")
    public Result<List<MerchantInfo>> getMerchantsByBrand(@PathVariable @NotNull Long brandId) {
        try {
            List<MerchantInfo> merchants = merchantInfoService.getMerchantsByBrand(brandId);
            return Result.success(merchants);
        } catch (Exception e) {
            log.error("根据品牌ID获取商户列表失败, brandId: {}", brandId, e);
            return Result.error("获取商户列表失败");
        }
    }

    @GetMapping("/industry/{industryId}")
    @PreAuthorize("hasAuthority('merchant:info:list')")
    public Result<List<MerchantInfo>> getMerchantsByIndustry(@PathVariable @NotNull Long industryId) {
        try {
            List<MerchantInfo> merchants = merchantInfoService.getMerchantsByIndustry(industryId);
            return Result.success(merchants);
        } catch (Exception e) {
            log.error("根据行业ID获取商户列表失败, industryId: {}", industryId, e);
            return Result.error("获取商户列表失败");
        }
    }

    @GetMapping("/statistics")
    @PreAuthorize("hasAuthority('merchant:info:list')")
    public Result<Map<String, Object>> getMerchantStatistics() {
        try {
            Map<String, Object> statistics = merchantInfoService.getMerchantStatistics();
            return Result.success(statistics);
        } catch (Exception e) {
            log.error("获取商户统计信息失败", e);
            return Result.error("获取统计信息失败");
        }
    }

    @PutMapping("/batch-status")
    @PreAuthorize("hasAuthority('merchant:info:update')")
    public Result<String> batchUpdateStatus(@RequestBody Long[] merchantIds, @RequestParam Integer status) {
        try {
            int count = merchantInfoService.batchUpdateStatus(merchantIds, status);
            return Result.success("批量更新商户状态成功，共更新 " + count + " 个商户");
        } catch (Exception e) {
            log.error("批量更新商户状态失败", e);
            return Result.error("批量更新状态失败：" + e.getMessage());
        }
    }
}
