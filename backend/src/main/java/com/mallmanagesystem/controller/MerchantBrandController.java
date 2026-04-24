package com.mallmanagesystem.controller;

import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.entity.MerchantBrand;
import com.mallmanagesystem.service.IMerchantBrandService;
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
 * 品牌管理控制器
 *
 * @author system
 * @version 1.0.0
 * @since 2025-01-11
 */
@Slf4j
@RestController
@RequestMapping("/merchant/brand")
@RequiredArgsConstructor
@Validated
public class MerchantBrandController {

    private final IMerchantBrandService merchantBrandService;

    @GetMapping("/page")
    @PreAuthorize("hasAuthority('merchant:brand:list')")
    public Result<PageResult<MerchantBrand>> getBrandPage(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "20") Integer size,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String approvalStatus,
            @RequestParam(required = false) String cooperationStatus) {
        try {
            PageResult<MerchantBrand> result = merchantBrandService
                    .getBrandPage(page, size, keyword, approvalStatus, cooperationStatus);
            return Result.success(result);
        } catch (Exception e) {
            log.error("分页查询品牌列表失败", e);
            return Result.error("查询品牌列表失败");
        }
    }

    @GetMapping("/list")
    @PreAuthorize("hasAuthority('merchant:brand:list')")
    public Result<List<MerchantBrand>> getAllBrands() {
        try {
            List<MerchantBrand> brands = merchantBrandService.getAllBrands();
            return Result.success(brands);
        } catch (Exception e) {
            log.error("获取所有品牌列表失败", e);
            return Result.error("获取品牌列表失败");
        }
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('merchant:brand:query')")
    public Result<MerchantBrand> getBrandById(@PathVariable @NotNull Long id) {
        try {
            MerchantBrand brand = merchantBrandService.getBrandById(id);
            return Result.success(brand);
        } catch (Exception e) {
            log.error("根据ID获取品牌详情失败, id: {}", id, e);
            return Result.error(e.getMessage());
        }
    }

    @PostMapping("/create")
    @PreAuthorize("hasAuthority('merchant:brand:create')")
    public Result<MerchantBrand> createBrand(@Valid @RequestBody MerchantBrand brand) {
        try {
            boolean result = merchantBrandService.createBrand(brand);
            if (result) {
                return Result.success(brand);
            } else {
                return Result.error("创建品牌失败");
            }
        } catch (Exception e) {
            log.error("创建品牌失败", e);
            return Result.error(e.getMessage());
        }
    }

    @PutMapping("/update")
    @PreAuthorize("hasAuthority('merchant:brand:update')")
    public Result<Void> updateBrand(@Valid @RequestBody MerchantBrand brand) {
        try {
            boolean result = merchantBrandService.updateBrand(brand);
            if (result) {
                return Result.success();
            } else {
                return Result.error("更新品牌失败");
            }
        } catch (Exception e) {
            log.error("更新品牌失败", e);
            return Result.error(e.getMessage());
        }
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('merchant:brand:delete')")
    public Result<Void> deleteBrand(@PathVariable @NotNull Long id) {
        try {
            boolean result = merchantBrandService.deleteBrand(id);
            if (result) {
                return Result.success();
            } else {
                return Result.error("删除品牌失败");
            }
        } catch (Exception e) {
            log.error("删除品牌失败, id: {}", id, e);
            return Result.error(e.getMessage());
        }
    }

    @DeleteMapping("/batch")
    @PreAuthorize("hasAuthority('merchant:brand:delete')")
    public Result<Void> deleteBrands(@RequestBody List<Long> ids) {
        try {
            boolean result = merchantBrandService.deleteBrands(ids);
            if (result) {
                return Result.success();
            } else {
                return Result.error("批量删除品牌失败");
            }
        } catch (Exception e) {
            log.error("批量删除品牌失败", e);
            return Result.error("批量删除品牌失败");
        }
    }

    @PutMapping("/{id}/status/{status}")
    @PreAuthorize("hasAuthority('merchant:brand:update')")
    public Result<Void> updateBrandStatus(
            @PathVariable @NotNull Long id,
            @PathVariable @NotNull Integer status) {
        try {
            boolean result = merchantBrandService.updateBrandStatus(id, status);
            if (result) {
                return Result.success();
            } else {
                return Result.error("更新品牌状态失败");
            }
        } catch (Exception e) {
            log.error("更新品牌状态失败, id: {}, status: {}", id, status, e);
            return Result.error(e.getMessage());
        }
    }

    @GetMapping("/check-code")
    @PreAuthorize("hasAuthority('merchant:brand:list')")
    public Result<Boolean> checkBrandCodeExists(
            @RequestParam @NotBlank String brandCode,
            @RequestParam(required = false) Long excludeId) {
        try {
            boolean exists = merchantBrandService.checkBrandCodeExists(brandCode, excludeId);
            return Result.success(!exists);
        } catch (Exception e) {
            log.error("检查品牌编码是否存在失败, brandCode: {}, excludeId: {}", brandCode, excludeId, e);
            return Result.error("检查品牌编码失败");
        }
    }

    @GetMapping("/level/{brandLevel}")
    @PreAuthorize("hasAuthority('merchant:brand:list')")
    public Result<List<MerchantBrand>> getBrandsByLevel(@PathVariable @NotBlank String brandLevel) {
        try {
            List<MerchantBrand> brands = merchantBrandService.getBrandsByLevel(brandLevel);
            return Result.success(brands);
        } catch (Exception e) {
            log.error("根据品牌等级获取品牌列表失败, brandLevel: {}", brandLevel, e);
            return Result.error("获取品牌列表失败");
        }
    }

    @GetMapping("/industry/{industryId}")
    @PreAuthorize("hasAuthority('merchant:brand:list')")
    public Result<List<MerchantBrand>> getBrandsByIndustry(@PathVariable @NotNull Long industryId) {
        try {
            List<MerchantBrand> brands = merchantBrandService.getBrandsByIndustry(industryId);
            return Result.success(brands);
        } catch (Exception e) {
            log.error("根据行业ID获取品牌列表失败, industryId: {}", industryId, e);
            return Result.error("获取品牌列表失败");
        }
    }

    @GetMapping("/preferred")
    @PreAuthorize("hasAuthority('merchant:brand:list')")
    public Result<List<MerchantBrand>> getPreferredBrands() {
        try {
            List<MerchantBrand> brands = merchantBrandService.getPreferredBrands();
            return Result.success(brands);
        } catch (Exception e) {
            log.error("获取首选品牌列表失败", e);
            return Result.error("获取品牌列表失败");
        }
    }

    @GetMapping("/alternative")
    @PreAuthorize("hasAuthority('merchant:brand:list')")
    public Result<List<MerchantBrand>> getAlternativeBrands() {
        try {
            List<MerchantBrand> brands = merchantBrandService.getAlternativeBrands();
            return Result.success(brands);
        } catch (Exception e) {
            log.error("获取备选品牌列表失败", e);
            return Result.error("获取品牌列表失败");
        }
    }

    @GetMapping("/statistics")
    @PreAuthorize("hasAuthority('merchant:brand:list')")
    public Result<Map<String, Object>> getBrandStatistics() {
        try {
            Map<String, Object> statistics = merchantBrandService.getBrandStatistics();
            return Result.success(statistics);
        } catch (Exception e) {
            log.error("获取品牌统计信息失败", e);
            return Result.error("获取统计信息失败");
        }
    }

    @PutMapping("/batch-status")
    @PreAuthorize("hasAuthority('merchant:brand:update')")
    public Result<String> batchUpdateStatus(@RequestBody Long[] brandIds, @RequestParam Integer status) {
        try {
            int count = merchantBrandService.batchUpdateStatus(brandIds, status);
            return Result.success("批量更新品牌状态成功，共更新 " + count + " 个品牌");
        } catch (Exception e) {
            log.error("批量更新品牌状态失败", e);
            return Result.error("批量更新状态失败：" + e.getMessage());
        }
    }

    /**
     * 根据业务场景获取可选品牌列表
     * scene: PLANNING / INTENTION / CONTRACT / MERCHANT
     */
    @GetMapping("/scene/{scene}")
    @PreAuthorize("hasAuthority('merchant:brand:list')")
    public Result<List<MerchantBrand>> getBrandsByScene(@PathVariable String scene) {
        try {
            List<MerchantBrand> brands = merchantBrandService.getBrandsByScene(scene);
            return Result.success(brands);
        } catch (Exception e) {
            log.error("根据业务场景获取品牌列表失败, scene: {}", scene, e);
            return Result.error("获取品牌列表失败");
        }
    }

    /**
     * 更新品牌审核状态
     */
    @PutMapping("/{id}/approval/{approvalStatus}")
    @PreAuthorize("hasAuthority('merchant:brand:update')")
    public Result<Void> updateApprovalStatus(
            @PathVariable @NotNull Long id,
            @PathVariable String approvalStatus) {
        try {
            boolean result = merchantBrandService.updateApprovalStatus(id, approvalStatus);
            return result ? Result.success() : Result.error("更新审核状态失败");
        } catch (Exception e) {
            log.error("更新品牌审核状态失败, id: {}, approvalStatus: {}", id, approvalStatus, e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 更新品牌合作状态
     */
    @PutMapping("/{id}/cooperation/{cooperationStatus}")
    @PreAuthorize("hasAuthority('merchant:brand:update')")
    public Result<Void> updateCooperationStatus(
            @PathVariable @NotNull Long id,
            @PathVariable String cooperationStatus) {
        try {
            boolean result = merchantBrandService.updateCooperationStatus(id, cooperationStatus);
            return result ? Result.success() : Result.error("更新合作状态失败");
        } catch (Exception e) {
            log.error("更新品牌合作状态失败, id: {}, cooperationStatus: {}", id, cooperationStatus, e);
            return Result.error(e.getMessage());
        }
    }
}
