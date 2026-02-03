package com.mallmanagesystem.controller;

import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.dto.QuickIntentionDTO;
import com.mallmanagesystem.service.IMerchantWorkbenchService;
import com.mallmanagesystem.vo.AssetLifecycleVO;
import com.mallmanagesystem.vo.AssetMerchantDetailVO;
import com.mallmanagesystem.vo.MerchantStatisticsVO;
import com.mallmanagesystem.vo.MerchantWorkbenchFloorVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import javax.validation.constraints.NotNull;

/**
 * 招商工作台控制器
 *
 * @author system
 * @version 1.0.0
 * @since 2026-02-02
 */
@Slf4j
@RestController
@RequestMapping("/merchant/workbench")
@RequiredArgsConstructor
@Validated
public class MerchantWorkbenchController {

    private final IMerchantWorkbenchService workbenchService;

    /**
     * 获取楼层数据（带图层颜色）
     *
     * @param floorId 楼层ID
     * @param layerType 图层类型（BASIC/PLANNING/PROGRESS/OPERATION）
     * @return 楼层数据VO
     */
    @GetMapping("/floor/{floorId}")
    @PreAuthorize("hasAuthority('merchant:workbench:view')")
    public Result<MerchantWorkbenchFloorVO> getFloorData(
            @PathVariable @NotNull Long floorId,
            @RequestParam String layerType) {
        try {
            log.info("查询楼层数据, floorId: {}, layerType: {}", floorId, layerType);
            MerchantWorkbenchFloorVO result = workbenchService.getFloorDataByLayer(floorId, layerType);
            return Result.success(result);
        } catch (Exception e) {
            log.error("查询楼层数据失败, floorId: {}, layerType: {}", floorId, layerType, e);
            return Result.error("查询楼层数据失败: " + e.getMessage());
        }
    }

    /**
     * 获取资产详情
     *
     * @param assetId 资产ID
     * @return 资产商户详情VO
     */
    @GetMapping("/asset/{assetId}")
    @PreAuthorize("hasAuthority('merchant:workbench:view')")
    public Result<AssetMerchantDetailVO> getAssetDetail(@PathVariable @NotNull Long assetId) {
        try {
            log.info("查询资产详情, assetId: {}", assetId);
            AssetMerchantDetailVO result = workbenchService.getAssetDetail(assetId);
            return Result.success(result);
        } catch (Exception e) {
            log.error("查询资产详情失败, assetId: {}", assetId, e);
            return Result.error("查询资产详情失败: " + e.getMessage());
        }
    }

    /**
     * 获取生命周期数据
     *
     * @param assetId 资产ID
     * @return 生命周期VO
     */
    @GetMapping("/lifecycle/{assetId}")
    @PreAuthorize("hasAuthority('merchant:workbench:view')")
    public Result<AssetLifecycleVO> getLifecycleData(@PathVariable @NotNull Long assetId) {
        try {
            log.info("查询生命周期数据, assetId: {}", assetId);
            AssetLifecycleVO result = workbenchService.getLifecycleData(assetId);
            return Result.success(result);
        } catch (Exception e) {
            log.error("查询生命周期数据失败, assetId: {}", assetId, e);
            return Result.error("查询生命周期数据失败: " + e.getMessage());
        }
    }

    /**
     * 快速创建意向
     *
     * @param dto 快速创建意向DTO
     * @return 操作结果
     */
    @PostMapping("/intention/quick")
    @PreAuthorize("hasAuthority('merchant:workbench:quick:intention')")
    public Result<Void> quickCreateIntention(@Valid @RequestBody QuickIntentionDTO dto) {
        try {
            log.info("快速创建意向, assetId: {}, merchantId: {}", dto.getAssetId(), dto.getMerchantId());
            workbenchService.quickCreateIntention(dto);
            return Result.success();
        } catch (Exception e) {
            log.error("快速创建意向失败, dto: {}", dto, e);
            return Result.error("创建意向失败: " + e.getMessage());
        }
    }

    /**
     * 获取楼层统计数据
     *
     * @param floorId 楼层ID
     * @return 统计数据VO
     */
    @GetMapping("/statistics/{floorId}")
    @PreAuthorize("hasAuthority('merchant:workbench:view')")
    public Result<MerchantStatisticsVO> getStatistics(@PathVariable @NotNull Long floorId) {
        try {
            log.info("查询楼层统计数据, floorId: {}", floorId);
            MerchantStatisticsVO result = workbenchService.getStatistics(floorId);
            return Result.success(result);
        } catch (Exception e) {
            log.error("查询楼层统计数据失败, floorId: {}", floorId, e);
            return Result.error("查询统计数据失败: " + e.getMessage());
        }
    }
}
