package com.mallmanagesystem.controller;

import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.dto.BatchPlacementDTO;
import com.mallmanagesystem.dto.MerchantPlacementDTO;
import com.mallmanagesystem.dto.PlacementApproveDTO;
import com.mallmanagesystem.dto.PlacementPositionDTO;
import com.mallmanagesystem.entity.AssetShop;
import com.mallmanagesystem.entity.MerchantBrand;
import com.mallmanagesystem.entity.MerchantPlacement;
import com.mallmanagesystem.service.IAssetShopService;
import com.mallmanagesystem.service.IMerchantBrandService;
import com.mallmanagesystem.service.IMerchantPlacementService;
import com.mallmanagesystem.vo.MerchantPlacementVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import javax.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 品牌落位控制器
 *
 * @author system
 * @version 1.0.0
 * @since 2026-02-18
 */
@Slf4j
@RestController
@RequestMapping("/merchant/placement")
@RequiredArgsConstructor
@Validated
public class PlacementController {

    private final IMerchantPlacementService merchantPlacementService;
    private final IMerchantBrandService merchantBrandService;
    private final IAssetShopService assetShopService;

    // ==================== 查询接口 ====================

    /**
     * 分页查询落位列表
     *
     * @param page            页码
     * @param size            每页大小
     * @param floorId         楼层ID
     * @param businessTypeId  业态ID
     * @param placementStatus 落位状态
     * @param approvalStatus  审批状态
     * @param placementType   落位类型
     * @param brandLevel      品牌等级
     * @param keyword         关键词
     * @return 分页结果
     */
    @GetMapping("/page")
    @PreAuthorize("hasAuthority('merchant:placement:list')")
    public Result<PageResult<MerchantPlacementVO>> getPlacementPage(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "20") Integer size,
            @RequestParam(required = false) Long floorId,
            @RequestParam(required = false) Long businessTypeId,
            @RequestParam(required = false) String placementStatus,
            @RequestParam(required = false) String approvalStatus,
            @RequestParam(required = false) String placementType,
            @RequestParam(required = false) String brandLevel,
            @RequestParam(required = false) String keyword) {
        try {
            log.info("分页查询落位列表, page: {}, size: {}, floorId: {}", page, size, floorId);

            PageResult<MerchantPlacement> pageResult = merchantPlacementService.getPlacementPage(
                    page, size, floorId, businessTypeId, placementStatus, approvalStatus, placementType, brandLevel, keyword);

            // 转换为VO
            List<MerchantPlacementVO> voList = pageResult.getRecords().stream()
                    .map(this::convertToVO)
                    .collect(Collectors.toList());

            PageResult<MerchantPlacementVO> result = PageResult.of(voList, pageResult.getTotal(), page, size);
            return Result.success(result);
        } catch (Exception e) {
            log.error("分页查询落位列表失败", e);
            return Result.error("查询落位列表失败: " + e.getMessage());
        }
    }

    /**
     * 根据ID获取落位详情
     *
     * @param id 落位ID
     * @return 落位详情
     */
    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('merchant:placement:query')")
    public Result<MerchantPlacementVO> getPlacementById(@PathVariable @NotNull Long id) {
        try {
            log.info("查询落位详情, id: {}", id);
            MerchantPlacement placement = merchantPlacementService.getPlacementById(id);
            return Result.success(convertToVO(placement));
        } catch (Exception e) {
            log.error("查询落位详情失败, id: {}", id, e);
            return Result.error("查询落位详情失败: " + e.getMessage());
        }
    }

    /**
     * 获取楼层落位概览统计
     *
     * @param floorId 楼层ID（可选）
     * @return 统计数据
     */
    @GetMapping("/overview")
    @PreAuthorize("hasAuthority('merchant:placement:list')")
    public Result<Map<String, Object>> getOverview(@RequestParam(required = false) Long floorId) {
        try {
            log.info("查询落位概览统计, floorId: {}", floorId);
            Map<String, Object> result = merchantPlacementService.getFloorPlacementOverview(floorId);
            return Result.success(result);
        } catch (Exception e) {
            log.error("查询落位概览统计失败, floorId: {}", floorId, e);
            return Result.error("查询落位概览统计失败: " + e.getMessage());
        }
    }

    /**
     * 按业态统计落位情况
     *
     * @param floorId 楼层ID（可选）
     * @return 各业态落位统计
     */
    @GetMapping("/by-business-type")
    @PreAuthorize("hasAuthority('merchant:placement:list')")
    public Result<List<Map<String, Object>>> getPlacementByBusinessType(
            @RequestParam(required = false) Long floorId) {
        try {
            log.info("按业态统计落位情况, floorId: {}", floorId);
            List<Map<String, Object>> result = merchantPlacementService.getPlacementByBusinessType(floorId);
            return Result.success(result);
        } catch (Exception e) {
            log.error("按业态统计落位情况失败, floorId: {}", floorId, e);
            return Result.error("统计落位情况失败: " + e.getMessage());
        }
    }

    /**
     * 获取铺位的所有有效落位（含品牌信息）
     *
     * @param shopId 铺位ID
     * @return 落位VO列表
     */
    @GetMapping("/shop/{shopId}/placements")
    @PreAuthorize("hasAuthority('merchant:placement:list')")
    public Result<List<MerchantPlacementVO>> getShopPlacements(@PathVariable @NotNull Long shopId) {
        try {
            log.info("查询铺位有效落位, shopId: {}", shopId);
            List<MerchantPlacement> placements = merchantPlacementService.getActivePlacementsByShopId(shopId);
            List<MerchantPlacementVO> voList = placements.stream()
                    .map(this::convertToVO)
                    .collect(Collectors.toList());
            return Result.success(voList);
        } catch (Exception e) {
            log.error("查询铺位有效落位失败, shopId: {}", shopId, e);
            return Result.error("查询铺位有效落位失败: " + e.getMessage());
        }
    }

    /**
     * 获取候选品牌列表
     *
     * @param shopId 铺位ID
     * @return 候选品牌列表
     */
    @GetMapping("/candidate-brands/{shopId}")
    @PreAuthorize("hasAuthority('merchant:placement:list')")
    public Result<List<MerchantBrand>> getCandidateBrands(@PathVariable @NotNull Long shopId) {
        try {
            log.info("获取候选品牌, shopId: {}", shopId);
            // 使用场景PLANNING获取可用品牌
            List<MerchantBrand> result = merchantBrandService.getBrandsByScene("PLANNING");
            return Result.success(result);
        } catch (Exception e) {
            log.error("获取候选品牌失败, shopId: {}", shopId, e);
            return Result.error("获取候选品牌失败: " + e.getMessage());
        }
    }

    // ==================== 操作接口 ====================

    /**
     * 创建落位
     *
     * @param dto 落位信息
     * @return 操作结果
     */
    @PostMapping
    @PreAuthorize("hasAuthority('merchant:placement:add')")
    public Result<Void> createPlacement(@Valid @RequestBody MerchantPlacementDTO dto) {
        try {
            log.info("创建落位, shopId: {}, brandId: {}, businessTypeId: {}",
                    dto.getShopId(), dto.getBrandId(), dto.getBusinessTypeId());

            MerchantPlacement placement = new MerchantPlacement();
            BeanUtils.copyProperties(dto, placement);

            boolean result = merchantPlacementService.createPlacement(placement);
            return result ? Result.success() : Result.error("创建落位失败");
        } catch (Exception e) {
            log.error("创建落位失败", e);
            return Result.error("创建落位失败: " + e.getMessage());
        }
    }

    /**
     * 更新落位
     *
     * @param dto 落位信息
     * @return 操作结果
     */
    @PutMapping
    @PreAuthorize("hasAuthority('merchant:placement:edit')")
    public Result<Void> updatePlacement(@Valid @RequestBody MerchantPlacementDTO dto) {
        try {
            if (dto.getId() == null) {
                return Result.error("落位ID不能为空");
            }

            log.info("更新落位, id: {}", dto.getId());

            MerchantPlacement placement = new MerchantPlacement();
            BeanUtils.copyProperties(dto, placement);

            boolean result = merchantPlacementService.updatePlacement(placement);
            return result ? Result.success() : Result.error("更新落位失败");
        } catch (Exception e) {
            log.error("更新落位失败", e);
            return Result.error("更新落位失败: " + e.getMessage());
        }
    }

    /**
     * 删除落位
     *
     * @param id 落位ID
     * @return 操作结果
     */
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('merchant:placement:delete')")
    public Result<Void> deletePlacement(@PathVariable @NotNull Long id) {
        try {
            log.info("删除落位, id: {}", id);
            boolean result = merchantPlacementService.deletePlacement(id);
            return result ? Result.success() : Result.error("删除落位失败");
        } catch (Exception e) {
            log.error("删除落位失败, id: {}", id, e);
            return Result.error("删除落位失败: " + e.getMessage());
        }
    }

    /**
     * 批量删除落位
     *
     * @param ids 落位ID列表
     * @return 操作结果
     */
    @DeleteMapping("/batch")
    @PreAuthorize("hasAuthority('merchant:placement:delete')")
    public Result<Void> deletePlacements(@RequestBody @NotNull List<Long> ids) {
        try {
            log.info("批量删除落位, ids: {}", ids);
            boolean result = merchantPlacementService.deletePlacements(ids);
            return result ? Result.success() : Result.error("批量删除落位失败");
        } catch (Exception e) {
            log.error("批量删除落位失败", e);
            return Result.error("批量删除落位失败: " + e.getMessage());
        }
    }

    /**
     * 分配落位
     *
     * @param dto 落位信息
     * @return 操作结果
     */
    @PostMapping("/assign")
    @PreAuthorize("hasAuthority('merchant:placement:add')")
    public Result<Void> assignPlacement(@Valid @RequestBody MerchantPlacementDTO dto) {
        try {
            log.info("分配落位, shopId: {}, brandId: {}, businessTypeId: {}",
                    dto.getShopId(), dto.getBrandId(), dto.getBusinessTypeId());

            boolean result = merchantPlacementService.assignPlacement(
                    dto.getShopId(), dto.getBrandId(), dto.getBusinessTypeId(),
                    dto.getMerchantId(), dto.getProposedRent(), dto.getPlacementArea(),
                    dto.getStartDate(), dto.getEndDate());

            return result ? Result.success() : Result.error("分配落位失败");
        } catch (Exception e) {
            log.error("分配落位失败", e);
            return Result.error("分配落位失败: " + e.getMessage());
        }
    }

    /**
     * 批量分配落位（多品牌落位）
     * 支持一个铺位分配多个品牌（首选、次选、备选）
     *
     * @param placements 落位列表
     * @return 操作结果
     */
    @PostMapping("/batch")
    @PreAuthorize("hasAuthority('merchant:placement:add')")
    public Result<Void> batchPlacement(@RequestBody List<MerchantPlacementDTO> placements) {
        try {
            if (placements == null || placements.isEmpty()) {
                return Result.error("落位数据不能为空");
            }

            log.info("批量分配落位, count: {}, shopId: {}", placements.size(),
                    placements.get(0).getShopId());

            // 验证并创建每个落位
            int successCount = 0;
            for (MerchantPlacementDTO dto : placements) {
                if (dto.getShopId() == null || dto.getBrandId() == null) {
                    continue;
                }

                MerchantPlacement placement = new MerchantPlacement();
                BeanUtils.copyProperties(dto, placement);

                // 如果业态ID为空，从铺位获取规划业态
                if (placement.getBusinessTypeId() == null && dto.getShopId() != null) {
                    AssetShop shop = assetShopService.getShopById(dto.getShopId());
                    if (shop != null && shop.getBusinessTypeId() != null) {
                        placement.setBusinessTypeId(shop.getBusinessTypeId());
                    }
                }

                // 根据优先级设置落位类型
                if (dto.getPriority() != null) {
                    switch (dto.getPriority()) {
                        case 1:
                            placement.setPlacementType("PRIMARY");
                            break;
                        case 2:
                            placement.setPlacementType("SECONDARY");
                            break;
                        case 3:
                            placement.setPlacementType("ALTERNATIVE");
                            break;
                        default:
                            placement.setPlacementType("PRIMARY");
                    }
                    placement.setPriority(dto.getPriority());
                }

                placement.setStatus("PLACED");

                try {
                    boolean result = merchantPlacementService.createPlacement(placement);
                    if (result) {
                        successCount++;
                    }
                } catch (Exception e) {
                    log.warn("创建落位失败, shopId: {}, brandId: {}, error: {}",
                            dto.getShopId(), dto.getBrandId(), e.getMessage());
                }
            }

            return successCount > 0
                    ? Result.success("成功分配" + successCount + "个落位")
                    : Result.error("落位失败：铺位未设置规划业态，请先在资产管理中设置铺位的规划业态");
        } catch (Exception e) {
            log.error("批量分配落位失败", e);
            return Result.error("批量分配落位失败: " + e.getMessage());
        }
    }

    /**
     * 替换落位
     *
     * @param dto 落位信息
     * @return 操作结果
     */
    @PutMapping("/replace")
    @PreAuthorize("hasAuthority('merchant:placement:edit')")
    public Result<Void> replacePlacement(@Valid @RequestBody MerchantPlacementDTO dto) {
        try {
            log.info("替换落位, shopId: {}, newBrandId: {}", dto.getShopId(), dto.getBrandId());

            boolean result = merchantPlacementService.replacePlacement(
                    dto.getShopId(), dto.getBrandId(), dto.getBusinessTypeId(),
                    dto.getMerchantId(), dto.getProposedRent(), dto.getPlacementArea());

            return result ? Result.success() : Result.error("替换落位失败");
        } catch (Exception e) {
            log.error("替换落位失败", e);
            return Result.error("替换落位失败: " + e.getMessage());
        }
    }

    /**
     * 清空落位
     *
     * @param shopId 铺位ID
     * @return 操作结果
     */
    @DeleteMapping("/clear/{shopId}")
    @PreAuthorize("hasAuthority('merchant:placement:delete')")
    public Result<Void> clearPlacement(@PathVariable @NotNull Long shopId) {
        try {
            log.info("清空落位, shopId: {}", shopId);
            boolean result = merchantPlacementService.clearPlacement(shopId);
            return result ? Result.success() : Result.error("清空落位失败");
        } catch (Exception e) {
            log.error("清空落位失败, shopId: {}", shopId, e);
            return Result.error("清空落位失败: " + e.getMessage());
        }
    }

    /**
     * 批量更新落位状态
     *
     * @param dto 批量操作DTO
     * @return 操作结果
     */
    @PutMapping("/batch-status")
    @PreAuthorize("hasAuthority('merchant:placement:edit')")
    public Result<Void> batchUpdateStatus(@Valid @RequestBody BatchPlacementDTO dto) {
        try {
            log.info("批量更新落位状态, ids: {}, status: {}", dto.getIds(), dto.getPlacementStatus());
            int count = merchantPlacementService.batchUpdateStatus(dto.getIds(), dto.getPlacementStatus());
            return Result.success("成功更新" + count + "条记录");
        } catch (Exception e) {
            log.error("批量更新落位状态失败", e);
            return Result.error("批量更新落位状态失败: " + e.getMessage());
        }
    }

    /**
     * 审批落位
     *
     * @param dto 审批信息
     * @return 操作结果
     */
    @PutMapping("/approve")
    @PreAuthorize("hasAuthority('merchant:placement:approve')")
    public Result<Void> approvePlacement(@Valid @RequestBody PlacementApproveDTO dto) {
        try {
            log.info("审批落位, id: {}, status: {}", dto.getId(), dto.getApprovalStatus());
            boolean result = merchantPlacementService.approvePlacement(
                    dto.getId(), dto.getApprovalStatus(), dto.getApprovalRemark());
            return result ? Result.success() : Result.error("审批落位失败");
        } catch (Exception e) {
            log.error("审批落位失败", e);
            return Result.error("审批落位失败: " + e.getMessage());
        }
    }

    /**
     * 从意向转换落位
     *
     * @param intentionId 意向ID
     * @return 操作结果
     */
    @PostMapping("/convert-from-intention/{intentionId}")
    @PreAuthorize("hasAuthority('merchant:placement:add')")
    public Result<Void> convertFromIntention(@PathVariable @NotNull Long intentionId) {
        try {
            log.info("从意向转换落位, intentionId: {}", intentionId);
            boolean result = merchantPlacementService.convertFromIntention(intentionId);
            return result ? Result.success() : Result.error("转换落位失败");
        } catch (Exception e) {
            log.error("从意向转换落位失败, intentionId: {}", intentionId, e);
            return Result.error("转换落位失败: " + e.getMessage());
        }
    }

    /**
     * 从合同生成落位
     *
     * @param contractId 合同ID
     * @return 操作结果
     */
    @PostMapping("/generate-from-contract/{contractId}")
    @PreAuthorize("hasAuthority('merchant:placement:add')")
    public Result<Void> generateFromContract(@PathVariable @NotNull Long contractId) {
        try {
            log.info("从合同生成落位, contractId: {}", contractId);
            boolean result = merchantPlacementService.generateFromContract(contractId);
            return result ? Result.success() : Result.error("生成落位失败");
        } catch (Exception e) {
            log.error("从合同生成落位失败, contractId: {}", contractId, e);
            return Result.error("生成落位失败: " + e.getMessage());
        }
    }

    /**
     * 更新可视化坐标
     *
     * @param dto 坐标信息
     * @return 操作结果
     */
    @PutMapping("/position")
    @PreAuthorize("hasAuthority('merchant:placement:edit')")
    public Result<Void> updatePosition(@Valid @RequestBody PlacementPositionDTO dto) {
        try {
            log.info("更新可视化坐标, id: {}, x: {}, y: {}", dto.getId(), dto.getPositionX(), dto.getPositionY());
            boolean result = merchantPlacementService.updatePosition(dto.getId(), dto.getPositionX(), dto.getPositionY());
            return result ? Result.success() : Result.error("更新坐标失败");
        } catch (Exception e) {
            log.error("更新可视化坐标失败", e);
            return Result.error("更新可视化坐标失败: " + e.getMessage());
        }
    }

    /**
     * 更新可视化配置
     *
     * @param dto 配置信息
     * @return 操作结果
     */
    @PutMapping("/visual-config")
    @PreAuthorize("hasAuthority('merchant:placement:edit')")
    public Result<Void> updateVisualConfig(@Valid @RequestBody PlacementPositionDTO dto) {
        try {
            log.info("更新可视化配置, id: {}", dto.getId());
            boolean result = merchantPlacementService.updateVisualConfig(dto.getId(), dto.getVisualConfig());
            return result ? Result.success() : Result.error("更新配置失败");
        } catch (Exception e) {
            log.error("更新可视化配置失败", e);
            return Result.error("更新可视化配置失败: " + e.getMessage());
        }
    }

    // ==================== 私有方法 ====================

    /**
     * 转换为VO
     */
    private MerchantPlacementVO convertToVO(MerchantPlacement placement) {
        if (placement == null) {
            return null;
        }

        // 判断是否已落位
        boolean isPlaced = "PLACED".equals(placement.getStatus());

        MerchantPlacementVO vo = MerchantPlacementVO.builder()
                .id(placement.getId())
                .shopId(placement.getShopId())
                .brandId(placement.getBrandId())
                .merchantId(placement.getMerchantId())
                .businessTypeId(placement.getBusinessTypeId())
                .placementType(placement.getPlacementType())
                .proposedRent(placement.getProposedRent())
                .remark(placement.getRemark())
                .createBy(placement.getCreateBy())
                .createTime(placement.getCreateTime())
                .updateTime(placement.getUpdateTime())
                .placed(isPlaced)  // 设置是否已落位
                .build();

        // 状态映射：实体只有一个status字段，映射到VO的placementStatus
        vo.setPlacementStatus(placement.getStatus());
        vo.setPlacementStatusName(getStatusName(placement.getStatus()));

        // 简化设计不支持单独的审批状态，默认设置
        vo.setApprovalStatus("APPROVED");
        vo.setApprovalStatusName("已通过");

        // 设置关联信息
        if (placement.getShop() != null) {
            vo.setShopId(placement.getShop().getId());
            vo.setShopName(placement.getShop().getShopName());
            vo.setShopCode(placement.getShop().getShopCode());
            vo.setShopArea(placement.getShop().getArea());
            if (placement.getShop().getFloor() != null) {
                vo.setFloorId(placement.getShop().getFloor().getId());
                vo.setFloorName(placement.getShop().getFloor().getFloorName());
                if (placement.getShop().getFloor().getBuilding() != null) {
                    vo.setBuildingId(placement.getShop().getFloor().getBuilding().getId());
                    vo.setBuildingName(placement.getShop().getFloor().getBuilding().getBuildingName());
                }
            }
        }

        if (placement.getBrand() != null) {
            vo.setBrandId(placement.getBrand().getId());
            vo.setBrandName(placement.getBrand().getBrandName());
            vo.setBrandLogo(placement.getBrand().getBrandLogo());
            vo.setBrandLevel(placement.getBrand().getBrandLevel());
            vo.setBrandType(placement.getBrand().getBrandType());
        }

        if (placement.getBusinessType() != null) {
            vo.setBusinessTypeId(placement.getBusinessType().getId());
            vo.setBusinessTypeName(placement.getBusinessType().getTypeName());
        }

        if (placement.getMerchant() != null) {
            vo.setMerchantId(placement.getMerchant().getId());
            vo.setMerchantName(placement.getMerchant().getMerchantName());
        }

        return vo;
    }

    /**
     * 获取落位状态名称
     */
    private String getStatusName(String status) {
        if (status == null) return "";
        switch (status) {
            case "UNPLACED": return "未落位";
            case "PLACED": return "已落位";
            case "PENDING": return "待确认";
            case "ACTIVE": return "有效";
            case "SUSPENDED": return "暂停";
            case "CANCELLED": return "已取消";
            case "CONVERTED": return "已转意向";
            default: return status;
        }
    }

    /**
     * 获取审批状态名称
     */
    private String getApprovalStatusName(String status) {
        if (status == null) return "";
        switch (status) {
            case "PENDING": return "待审批";
            case "APPROVED": return "已通过";
            case "REJECTED": return "已驳回";
            default: return status;
        }
    }
}
