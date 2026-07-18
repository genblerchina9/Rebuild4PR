package com.mallmanagesystem.self.controller;

import com.mallmanagesystem.annotation.Log;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.self.dto.SelfCostingConfigDTO;
import com.mallmanagesystem.self.service.ISelfCostingConfigService;
import com.mallmanagesystem.self.vo.SelfCostingConfigVO;
import com.mallmanagesystem.entity.MerchantProduct;
import com.mallmanagesystem.mapper.MerchantProductMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import org.apache.ibatis.annotations.Select;

import javax.validation.Valid;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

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
    private final MerchantProductMapper productMapper;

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

    /**
     * 查询类目列表（去重，用于核算配置选择）
     * 返回 [{id: category_id, name: 品类名称}]
     */
    @GetMapping("/product/category-list")
    @PreAuthorize("hasAuthority('self:costing:config')")
    public Result<List<Map<String, Object>>> categoryList() {
        List<MerchantProduct> products = productMapper.selectList(
                new LambdaQueryWrapper<MerchantProduct>()
                        .select(MerchantProduct::getProductName, MerchantProduct::getCategoryId)
                        .isNotNull(MerchantProduct::getCategoryId)
                        .groupBy(MerchantProduct::getCategoryId, MerchantProduct::getProductName)
                        .orderByAsc(MerchantProduct::getCategoryId)
        );
        // 按 category_id 去重，取第一个商品名作为品类名称
        Map<Long, String> categoryMap = new HashMap<>();
        for (MerchantProduct p : products) {
            if (!categoryMap.containsKey(p.getCategoryId())) {
                categoryMap.put(p.getCategoryId(), p.getProductName());
            }
        }
        List<Map<String, Object>> result = new ArrayList<>();
        for (Map.Entry<Long, String> entry : categoryMap.entrySet()) {
            Map<String, Object> item = new HashMap<>();
            item.put("id", entry.getKey());
            item.put("name", "品类" + entry.getKey() + " - " + entry.getValue());
            result.add(item);
        }
        return Result.success(result);
    }

    /**
     * 查询SKU列表（用于核算配置选择）
     * 返回 [{id: product_id, name: 商品名称}]
     */
    @GetMapping("/product/sku-list")
    @PreAuthorize("hasAuthority('self:costing:config')")
    public Result<List<Map<String, Object>>> skuList(@RequestParam(required = false) String keyword) {
        LambdaQueryWrapper<MerchantProduct> wrapper = new LambdaQueryWrapper<>();
        wrapper.select(MerchantProduct::getId, MerchantProduct::getProductName, MerchantProduct::getProductCode);
        if (keyword != null && !keyword.isEmpty()) {
            wrapper.like(MerchantProduct::getProductName, keyword);
        }
        wrapper.orderByAsc(MerchantProduct::getProductName);
        wrapper.last("LIMIT 200");
        List<MerchantProduct> products = productMapper.selectList(wrapper);
        List<Map<String, Object>> result = new ArrayList<>();
        for (MerchantProduct p : products) {
            Map<String, Object> item = new HashMap<>();
            item.put("id", p.getId());
            item.put("name", p.getProductName() + (p.getProductCode() != null ? " (" + p.getProductCode() + ")" : ""));
            result.add(item);
        }
        return Result.success(result);
    }
}
