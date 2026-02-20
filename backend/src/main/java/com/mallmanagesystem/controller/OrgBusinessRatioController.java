package com.mallmanagesystem.controller;

import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.entity.OrgBusinessRatio;
import com.mallmanagesystem.service.IOrgBusinessRatioService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import javax.validation.constraints.NotNull;
import java.time.Year;
import java.util.List;
import java.util.Map;

/**
 * 项目业态配比管理控制器
 *
 * @author system
 * @version 1.0.0
 * @since 2026-02-14
 */
@Slf4j
@RestController
@RequestMapping("/merchant/business-ratio")
@RequiredArgsConstructor
@Validated
public class OrgBusinessRatioController {

    private final IOrgBusinessRatioService ratioService;

    /**
     * 获取项目业态配比列表
     */
    @GetMapping("/list/{orgId}")
    @PreAuthorize("hasAuthority('merchant:businessRatio:list')")
    public Result<List<OrgBusinessRatio>> getRatiosByOrgId(
            @PathVariable @NotNull Long orgId,
            @RequestParam(required = false) Integer year) {
        try {
            if (year == null) {
                year = Year.now().getValue();
            }
            List<OrgBusinessRatio> ratios = ratioService.getRatiosByOrgId(orgId, year);
            return Result.success(ratios);
        } catch (Exception e) {
            log.error("获取业态配比列表失败, orgId: {}, year: {}", orgId, year, e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 获取配比详情
     */
    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('merchant:businessRatio:query')")
    public Result<OrgBusinessRatio> getRatioById(@PathVariable @NotNull Long id) {
        try {
            OrgBusinessRatio ratio = ratioService.getRatioById(id);
            return Result.success(ratio);
        } catch (Exception e) {
            log.error("获取业态配比详情失败, id: {}", id, e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 创建业态配比
     */
    @PostMapping("/create")
    @PreAuthorize("hasAuthority('merchant:businessRatio:add')")
    public Result<Void> createRatio(@RequestBody OrgBusinessRatio ratio) {
        try {
            boolean result = ratioService.createRatio(ratio);
            if (result) {
                return Result.success();
            } else {
                return Result.error("创建业态配比失败");
            }
        } catch (Exception e) {
            log.error("创建业态配比失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 更新业态配比
     */
    @PutMapping("/update")
    @PreAuthorize("hasAuthority('merchant:businessRatio:edit')")
    public Result<Void> updateRatio(@RequestBody OrgBusinessRatio ratio) {
        try {
            boolean result = ratioService.updateRatio(ratio);
            if (result) {
                return Result.success();
            } else {
                return Result.error("更新业态配比失败");
            }
        } catch (Exception e) {
            log.error("更新业态配比失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 删除业态配比
     */
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('merchant:businessRatio:delete')")
    public Result<Void> deleteRatio(@PathVariable @NotNull Long id) {
        try {
            boolean result = ratioService.deleteRatio(id);
            if (result) {
                return Result.success();
            } else {
                return Result.error("删除业态配比失败");
            }
        } catch (Exception e) {
            log.error("删除业态配比失败, id: {}", id, e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 批量保存业态配比
     */
    @PostMapping("/batch-save")
    @PreAuthorize("hasAuthority('merchant:businessRatio:edit')")
    public Result<Void> batchSaveRatios(
            @RequestParam @NotNull Long orgId,
            @RequestParam @NotNull Integer year,
            @RequestBody List<OrgBusinessRatio> ratios) {
        try {
            boolean result = ratioService.batchSaveRatios(orgId, year, ratios);
            if (result) {
                return Result.success();
            } else {
                return Result.error("批量保存业态配比失败");
            }
        } catch (Exception e) {
            log.error("批量保存业态配比失败, orgId: {}, year: {}", orgId, year, e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 初始化项目业态配比
     */
    @PostMapping("/init/{orgId}")
    @PreAuthorize("hasAuthority('merchant:businessRatio:add')")
    public Result<Void> initRatiosForOrg(
            @PathVariable @NotNull Long orgId,
            @RequestParam(required = false) Integer year) {
        try {
            if (year == null) {
                year = Year.now().getValue();
            }
            boolean result = ratioService.initRatiosForOrg(orgId, year);
            if (result) {
                return Result.success();
            } else {
                return Result.error("初始化业态配比失败");
            }
        } catch (Exception e) {
            log.error("初始化业态配比失败, orgId: {}, year: {}", orgId, year, e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 获取项目铺位汇总统计（总面积、总数量）
     */
    @GetMapping("/shop-summary/{orgId}")
    @PreAuthorize("hasAuthority('merchant:businessRatio:list')")
    public Result<Map<String, Object>> getShopSummary(@PathVariable @NotNull Long orgId) {
        try {
            Map<String, Object> summary = ratioService.getShopSummary(orgId);
            return Result.success(summary);
        } catch (Exception e) {
            log.error("获取铺位汇总统计失败, orgId: {}", orgId, e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 更新实际占比统计
     */
    @PostMapping("/refresh/{orgId}")
    @PreAuthorize("hasAuthority('merchant:businessRatio:edit')")
    public Result<Void> updateCurrentRatios(
            @PathVariable @NotNull Long orgId,
            @RequestParam(required = false) Integer year) {
        try {
            if (year == null) {
                year = Year.now().getValue();
            }
            boolean result = ratioService.updateCurrentRatios(orgId, year);
            if (result) {
                return Result.success();
            } else {
                return Result.error("更新实际占比失败");
            }
        } catch (Exception e) {
            log.error("更新实际占比失败, orgId: {}, year: {}", orgId, year, e);
            return Result.error(e.getMessage());
        }
    }
}
