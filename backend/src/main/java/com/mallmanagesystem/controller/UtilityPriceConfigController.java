package com.mallmanagesystem.controller;

import com.mallmanagesystem.annotation.Log;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.entity.UtilityPriceConfig;
import com.mallmanagesystem.service.IUtilityPriceConfigService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/operation/utility-price")
@RequiredArgsConstructor
public class UtilityPriceConfigController {

    private final IUtilityPriceConfigService priceService;

    @GetMapping("/list")
    @PreAuthorize("hasAuthority('utility:price:list')")
    public Result<List<UtilityPriceConfig>> list() {
        return Result.success(priceService.listAll());
    }

    @PostMapping("/save")
    @PreAuthorize("hasAuthority('utility:price:edit')")
    @Log(module = "水电煤管理", function = "保存单价配置", description = "新增或修改能源单价",
         businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<UtilityPriceConfig> save(@RequestBody UtilityPriceConfig config) {
        return Result.success(priceService.saveOrUpdateConfig(config));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('utility:price:remove')")
    @Log(module = "水电煤管理", function = "删除单价配置", description = "删除能源单价",
         businessType = Log.BusinessType.DELETE, operationType = "DELETE")
    public Result<Void> delete(@PathVariable Long id) {
        priceService.deleteConfig(id);
        return Result.success(null);
    }
}
