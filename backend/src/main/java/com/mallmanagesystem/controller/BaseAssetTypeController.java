package com.mallmanagesystem.controller;

import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.entity.BaseAssetType;
import com.mallmanagesystem.service.IBaseAssetTypeService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 资产类型管理控制器
 *
 * @author system
 * @version 1.0.0
 * @since 2025-01-11
 */
@Slf4j
@RestController
@RequestMapping("/base/asset-type")
@RequiredArgsConstructor
public class BaseAssetTypeController {

    private final IBaseAssetTypeService baseAssetTypeService;

    @GetMapping("/list")
    public Result<List<BaseAssetType>> getAssetTypeList() {
        try {
            List<BaseAssetType> list = baseAssetTypeService.getActiveAssetTypes();
            return Result.success(list);
        } catch (Exception e) {
            log.error("获取资产类型列表失败", e);
            return Result.error("获取资产类型列表失败");
        }
    }

    @GetMapping("/{id}")
    public Result<BaseAssetType> getAssetTypeById(@PathVariable Long id) {
        try {
            BaseAssetType assetType = baseAssetTypeService.getAssetTypeById(id);
            return Result.success(assetType);
        } catch (Exception e) {
            log.error("获取资产类型详情失败, id: {}", id, e);
            return Result.error(e.getMessage());
        }
    }
}
