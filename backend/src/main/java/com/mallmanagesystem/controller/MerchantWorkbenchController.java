package com.mallmanagesystem.controller;

import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.dto.BatchIntentionDTO;
import com.mallmanagesystem.dto.MerchantEntryDTO;
import com.mallmanagesystem.dto.MerchantExitDTO;
import com.mallmanagesystem.dto.QuickIntentionDTO;
import com.mallmanagesystem.service.IMerchantWorkbenchService;
import com.mallmanagesystem.vo.AssetArchiveVO;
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
     * 批量创建意向（多铺位）
     *
     * @param dto 批量创建意向DTO
     * @return 操作结果
     */
    @PostMapping("/intention/batch")
    @PreAuthorize("hasAuthority('merchant:workbench:quick:intention')")
    public Result<Void> batchCreateIntention(@Valid @RequestBody BatchIntentionDTO dto) {
        try {
            log.info("批量创建意向, assetIds: {}, merchantId: {}", dto.getAssetIds(), dto.getMerchantId());
            workbenchService.batchCreateIntention(dto);
            return Result.success();
        } catch (Exception e) {
            log.error("批量创建意向失败, dto: {}", dto, e);
            return Result.error("批量创建意向失败: " + e.getMessage());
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

    /**
     * 设置铺位关联政策
     *
     * @param assetId 资产ID
     * @param policyId 政策ID
     * @return 操作结果
     */
    @PostMapping("/asset/{assetId}/policy")
    @PreAuthorize("hasAuthority('merchant:policy:add')")
    public Result<Void> setAssetPolicy(
            @PathVariable @NotNull Long assetId,
            @RequestParam @NotNull Long policyId) {
        try {
            log.info("设置铺位政策, assetId: {}, policyId: {}", assetId, policyId);
            workbenchService.setAssetPolicy(assetId, policyId);
            return Result.success();
        } catch (Exception e) {
            log.error("设置铺位政策失败, assetId: {}, policyId: {}", assetId, policyId, e);
            return Result.error("设置政策失败: " + e.getMessage());
        }
    }

    /**
     * 设置铺位业态规划
     *
     * @param assetId 资产ID
     * @param businessTypeId 业态类型ID
     * @return 操作结果
     */
    @PostMapping("/asset/{assetId}/business-type")
    @PreAuthorize("hasAuthority('asset:shop:edit')")
    public Result<Void> setAssetBusinessType(
            @PathVariable @NotNull Long assetId,
            @RequestParam(required = false) Long businessTypeId) {
        try {
            log.info("设置铺位业态, assetId: {}, businessTypeId: {}", assetId, businessTypeId);
            workbenchService.setAssetBusinessType(assetId, businessTypeId);
            return Result.success();
        } catch (Exception e) {
            log.error("设置铺位业态失败, assetId: {}, businessTypeId: {}", assetId, businessTypeId, e);
            return Result.error("设置业态失败: " + e.getMessage());
        }
    }

    /**
     * 商户进场（直接执行，不走工作流时调用）
     *
     * @param dto 进场DTO
     * @return 操作结果
     */
    @PostMapping("/asset/enter")
    @PreAuthorize("hasAuthority('merchant:workbench:enter')")
    public Result<Void> merchantEntry(@Valid @RequestBody MerchantEntryDTO dto) {
        try {
            log.info("商户进场, assetId: {}", dto.getAssetId());
            workbenchService.merchantEntry(dto);
            return Result.success();
        } catch (Exception e) {
            log.error("商户进场失败, assetId: {}", dto.getAssetId(), e);
            return Result.error("商户进场失败: " + e.getMessage());
        }
    }

    /**
     * 商户退场（直接执行，不走工作流时调用）
     *
     * @param dto 退场DTO
     * @return 操作结果
     */
    @PostMapping("/asset/exit")
    @PreAuthorize("hasAuthority('merchant:workbench:exit')")
    public Result<Void> merchantExit(@Valid @RequestBody MerchantExitDTO dto) {
        try {
            log.info("商户退场, assetId: {}", dto.getAssetId());
            workbenchService.merchantExit(dto);
            return Result.success();
        } catch (Exception e) {
            log.error("商户退场失败, assetId: {}", dto.getAssetId(), e);
            return Result.error("商户退场失败: " + e.getMessage());
        }
    }

    /**
     * 获取铺位档案（完整历史时间线）
     *
     * @param assetId 资产ID
     * @return 铺位档案VO
     */
    @GetMapping("/asset/{assetId}/archive")
    @PreAuthorize("hasAuthority('merchant:workbench:view')")
    public Result<AssetArchiveVO> getAssetArchive(@PathVariable @NotNull Long assetId) {
        try {
            log.info("查询铺位档案, assetId: {}", assetId);
            AssetArchiveVO result = workbenchService.getAssetArchive(assetId);
            return Result.success(result);
        } catch (Exception e) {
            log.error("查询铺位档案失败, assetId: {}", assetId, e);
            return Result.error("查询铺位档案失败: " + e.getMessage());
        }
    }
}
