package com.mallmanagesystem.self.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.self.entity.ProductUom;
import com.mallmanagesystem.self.mapper.ProductUomMapper;
import com.mallmanagesystem.mapper.MerchantProductSkuMapper;
import com.mallmanagesystem.entity.MerchantProductSku;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Slf4j
@RestController
@RequestMapping("/product-uom")
@RequiredArgsConstructor
public class ProductUomController {

    private final ProductUomMapper productUomMapper;
    private final MerchantProductSkuMapper productSkuMapper;

    /**
     * 查询指定SKU的包装单位列表
     */
    @GetMapping("/list")
    @PreAuthorize("hasAuthority('merchant:product:list')")
    public Result<List<ProductUom>> listBySku(@RequestParam Long skuId) {
        try {
            List<ProductUom> list = productUomMapper.selectList(
                    new LambdaQueryWrapper<ProductUom>()
                            .eq(ProductUom::getSkuId, skuId)
                            .orderByAsc(ProductUom::getConversionRate));
            return Result.success(list);
        } catch (Exception e) {
            log.error("查询包装单位失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 批量保存（覆盖）指定SKU的包装单位
     */
    @PostMapping("/save")
    @PreAuthorize("hasAuthority('merchant:product:edit')")
    public Result<String> save(@RequestBody List<ProductUom> uomList) {
        try {
            if (uomList == null || uomList.isEmpty()) {
                return Result.error("数据不能为空");
            }
            Long skuId = uomList.get(0).getSkuId();
            if (skuId == null) {
                return Result.error("SKU ID不能为空");
            }

            // 确保至少一个基本单位
            boolean hasBase = uomList.stream().anyMatch(u -> u.getIsBase() != null && u.getIsBase() == 1);
            if (!hasBase) {
                return Result.error("必须设置一个基本单位");
            }

            // 校验换算率不能重复
            long distinctRates = uomList.stream()
                    .map(ProductUom::getConversionRate)
                    .distinct()
                    .count();
            if (distinctRates < uomList.size()) {
                return Result.error("换算率不能重复，每个包装单位的换算率必须唯一");
            }

            // 校验单位名称不能重复
            long distinctNames = uomList.stream()
                    .map(ProductUom::getUomName)
                    .filter(name -> name != null && !name.trim().isEmpty())
                    .distinct()
                    .count();
            long nonEmptyNames = uomList.stream()
                    .map(ProductUom::getUomName)
                    .filter(name -> name != null && !name.trim().isEmpty())
                    .count();
            if (distinctNames < nonEmptyNames) {
                return Result.error("单位名称不能重复");
            }

            // 删除旧记录
            productUomMapper.delete(new LambdaQueryWrapper<ProductUom>()
                    .eq(ProductUom::getSkuId, skuId));

            // 插入新记录
            for (ProductUom uom : uomList) {
                uom.setId(null);
                uom.setSkuId(skuId);
                if (uom.getStatus() == null) {
                    uom.setStatus(1);
                }
                productUomMapper.insert(uom);
            }
            return Result.success("保存成功");
        } catch (Exception e) {
            log.error("保存包装单位失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 查询指定SKU的默认采购单位
     */
    @GetMapping("/purchase-unit")
    public Result<ProductUom> getPurchaseUnit(@RequestParam Long skuId) {
        try {
            ProductUom uom = productUomMapper.selectOne(
                    new LambdaQueryWrapper<ProductUom>()
                            .eq(ProductUom::getSkuId, skuId)
                            .eq(ProductUom::getIsPurchase, 1)
                            .eq(ProductUom::getStatus, 1)
                            .last("LIMIT 1"));
            if (uom == null) {
                uom = productUomMapper.selectOne(
                        new LambdaQueryWrapper<ProductUom>()
                                .eq(ProductUom::getSkuId, skuId)
                                .eq(ProductUom::getIsBase, 1)
                                .eq(ProductUom::getStatus, 1)
                                .last("LIMIT 1"));
            }
            return Result.success(uom);
        } catch (Exception e) {
            log.error("查询采购单位失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 按商品ID查询包装单位列表（通过SKU表关联）
     */
    @GetMapping("/list-by-product")
    public Result<List<ProductUom>> listByProduct(@RequestParam Long productId) {
        try {
            MerchantProductSku sku = productSkuMapper.selectOne(
                    new LambdaQueryWrapper<MerchantProductSku>()
                            .eq(MerchantProductSku::getProductId, productId)
                            .orderByAsc(MerchantProductSku::getSortOrder)
                            .last("LIMIT 1"));
            if (sku == null) {
                return Result.success(new java.util.ArrayList<ProductUom>());
            }
            List<ProductUom> list = productUomMapper.selectList(
                    new LambdaQueryWrapper<ProductUom>()
                            .eq(ProductUom::getSkuId, sku.getId())
                            .orderByAsc(ProductUom::getConversionRate));
            return Result.success(list);
        } catch (Exception e) {
            log.error("按商品ID查询包装单位失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 按商品ID查询默认采购单位
     */
    @GetMapping("/purchase-unit-by-product")
    public Result<ProductUom> getPurchaseUnitByProduct(@RequestParam Long productId) {
        try {
            MerchantProductSku sku = productSkuMapper.selectOne(
                    new LambdaQueryWrapper<MerchantProductSku>()
                            .eq(MerchantProductSku::getProductId, productId)
                            .orderByAsc(MerchantProductSku::getSortOrder)
                            .last("LIMIT 1"));
            if (sku == null) {
                return Result.success(null);
            }
            ProductUom uom = productUomMapper.selectOne(
                    new LambdaQueryWrapper<ProductUom>()
                            .eq(ProductUom::getSkuId, sku.getId())
                            .eq(ProductUom::getIsPurchase, 1)
                            .eq(ProductUom::getStatus, 1)
                            .last("LIMIT 1"));
            if (uom == null) {
                uom = productUomMapper.selectOne(
                        new LambdaQueryWrapper<ProductUom>()
                                .eq(ProductUom::getSkuId, sku.getId())
                                .eq(ProductUom::getIsBase, 1)
                                .eq(ProductUom::getStatus, 1)
                                .last("LIMIT 1"));
            }
            return Result.success(uom);
        } catch (Exception e) {
            log.error("按商品ID查询采购单位失败", e);
            return Result.error(e.getMessage());
        }
    }
}
