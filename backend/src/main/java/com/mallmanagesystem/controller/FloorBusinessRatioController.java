package com.mallmanagesystem.controller;

import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.entity.FloorBusinessRatio;
import com.mallmanagesystem.service.IFloorBusinessRatioService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import javax.validation.constraints.NotNull;
import java.util.List;

/**
 * 楼层业态配比Controller
 *
 * @author system
 * @version 1.0.0
 * @since 2026-02-14
 */
@Slf4j
@RestController
@RequestMapping("/merchant/floor-ratio")
@RequiredArgsConstructor
@Validated
public class FloorBusinessRatioController {

    private final IFloorBusinessRatioService floorBusinessRatioService;

    /**
     * 获取楼层业态配比列表
     */
    @GetMapping("/list/{floorId}")
    public Result<List<FloorBusinessRatio>> getList(
            @PathVariable @NotNull Long floorId,
            @RequestParam(required = false) Integer year) {
        try {
            List<FloorBusinessRatio> list = floorBusinessRatioService.getByFloorId(floorId, year);
            return Result.success(list);
        } catch (Exception e) {
            log.error("获取楼层业态配比失败, floorId: {}, year: {}", floorId, year, e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 获取楼层统计信息（铺位数、总面积等）
     */
    @GetMapping("/stats/{floorId}")
    public Result<java.util.Map<String, Object>> getFloorStats(@PathVariable @NotNull Long floorId) {
        try {
            java.util.Map<String, Object> stats = floorBusinessRatioService.getFloorStats(floorId);
            return Result.success(stats);
        } catch (Exception e) {
            log.error("获取楼层统计信息失败, floorId: {}", floorId, e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 批量保存楼层业态配比
     */
    @PostMapping("/batch-save")
    @PreAuthorize("hasAuthority('merchant:workbench:view')")
    public Result<Boolean> batchSave(@RequestBody List<FloorBusinessRatio> list) {
        try {
            boolean result = floorBusinessRatioService.batchSave(list);
            if (result) {
                return Result.success(true);
            } else {
                return Result.error("批量保存楼层业态配比失败");
            }
        } catch (Exception e) {
            log.error("批量保存楼层业态配比失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 初始化楼层业态配比
     */
    @PostMapping("/init/{floorId}")
    @PreAuthorize("hasAuthority('merchant:workbench:view')")
    public Result<List<FloorBusinessRatio>> initRatio(
            @PathVariable @NotNull Long floorId,
            @RequestParam(required = false) Long orgId,
            @RequestParam(defaultValue = "false") boolean copyFromOrg) {
        try {
            List<FloorBusinessRatio> list = floorBusinessRatioService.initFloorRatio(floorId, orgId, copyFromOrg);
            return Result.success(list);
        } catch (Exception e) {
            log.error("初始化楼层业态配比失败, floorId: {}", floorId, e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 刷新楼层业态实际占比
     */
    @PostMapping("/refresh/{floorId}")
    @PreAuthorize("hasAuthority('merchant:workbench:view')")
    public Result<Boolean> refreshRatio(@PathVariable @NotNull Long floorId) {
        try {
            boolean result = floorBusinessRatioService.refreshCurrentRatio(floorId);
            if (result) {
                return Result.success(true);
            } else {
                return Result.error("刷新实际占比失败");
            }
        } catch (Exception e) {
            log.error("刷新楼层业态实际占比失败, floorId: {}", floorId, e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 重置为平均分配
     */
    @PostMapping("/reset/{floorId}")
    @PreAuthorize("hasAuthority('merchant:workbench:view')")
    public Result<List<FloorBusinessRatio>> resetToAverage(@PathVariable @NotNull Long floorId) {
        try {
            List<FloorBusinessRatio> list = floorBusinessRatioService.resetToAverage(floorId);
            return Result.success(list);
        } catch (Exception e) {
            log.error("重置楼层业态配比失败, floorId: {}", floorId, e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 创建楼层业态配比
     */
    @PostMapping("/create")
    @PreAuthorize("hasAuthority('merchant:workbench:view')")
    public Result<Void> createRatio(@RequestBody FloorBusinessRatio ratio) {
        try {
            boolean result = floorBusinessRatioService.createRatio(ratio);
            if (result) {
                return Result.success();
            } else {
                return Result.error("创建楼层业态配比失败");
            }
        } catch (Exception e) {
            log.error("创建楼层业态配比失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 删除楼层业态配比
     */
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('merchant:workbench:view')")
    public Result<Void> deleteRatio(@PathVariable @NotNull Long id) {
        try {
            boolean result = floorBusinessRatioService.deleteRatio(id);
            if (result) {
                return Result.success();
            } else {
                return Result.error("删除楼层业态配比失败");
            }
        } catch (Exception e) {
            log.error("删除楼层业态配比失败, id: {}", id, e);
            return Result.error(e.getMessage());
        }
    }
}
