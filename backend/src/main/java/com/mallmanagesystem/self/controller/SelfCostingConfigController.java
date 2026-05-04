package com.mallmanagesystem.self.controller;

import com.mallmanagesystem.annotation.Log;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.self.dto.SelfCostingConfigDTO;
import com.mallmanagesystem.self.service.ISelfCostingConfigService;
import com.mallmanagesystem.self.vo.SelfCostingConfigVO;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import java.util.List;

/**
 * 自营核算方式配置 Controller
 *
 * @author system
 * @since 2026-05-04
 */
@RestController
@RequestMapping("/self/costing-config")
@RequiredArgsConstructor
public class SelfCostingConfigController {

    private final ISelfCostingConfigService costingConfigService;

    @PostMapping("/create")
    @PreAuthorize("hasAuthority('self:costing:edit')")
    @Log(module = "核算方式配置", function = "创建核算配置", description = "创建核算方式配置",
            businessType = Log.BusinessType.INSERT, operationType = "ADD")
    public Result<Long> create(@Valid @RequestBody SelfCostingConfigDTO dto) {
        return costingConfigService.create(dto);
    }

    @PutMapping("/update")
    @PreAuthorize("hasAuthority('self:costing:edit')")
    @Log(module = "核算方式配置", function = "修改核算配置", description = "修改核算方式配置",
            businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> update(@Valid @RequestBody SelfCostingConfigDTO dto) {
        return costingConfigService.update(dto);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('self:costing:edit')")
    @Log(module = "核算方式配置", function = "删除核算配置", description = "删除核算方式配置",
            businessType = Log.BusinessType.DELETE, operationType = "DELETE")
    public Result<Void> delete(@PathVariable Long id) {
        return costingConfigService.delete(id);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('self:costing:config')")
    public Result<SelfCostingConfigVO> detail(@PathVariable Long id) {
        return costingConfigService.detail(id);
    }

    @GetMapping("/list")
    @PreAuthorize("hasAuthority('self:costing:config')")
    public Result<List<SelfCostingConfigVO>> list(@RequestParam(required = false) String configType) {
        return costingConfigService.listByType(configType);
    }

    /**
     * 三级优先级解析核算方式：SKU > 类目 > 全局 > 默认(FIFO)
     */
    @GetMapping("/resolve")
    @PreAuthorize("hasAuthority('self:costing:config')")
    public Result<String> resolve(@RequestParam(required = false) Long skuId,
                                  @RequestParam(required = false) Long categoryId) {
        return costingConfigService.resolveCostingMethod(skuId, categoryId);
    }
}
