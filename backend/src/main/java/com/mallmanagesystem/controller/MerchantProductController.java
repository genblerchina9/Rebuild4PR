package com.mallmanagesystem.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mallmanagesystem.annotation.Log;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.dto.ProductSaveDTO;
import com.mallmanagesystem.entity.MerchantProduct;
import com.mallmanagesystem.entity.MerchantProductContract;
import com.mallmanagesystem.entity.MerchantProductSku;
import com.mallmanagesystem.mapper.MerchantProductMapper;
import com.mallmanagesystem.mapper.MerchantProductSkuMapper;
import com.mallmanagesystem.service.IMerchantProductContractService;
import com.mallmanagesystem.service.IMerchantProductService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 商品主数据Controller
 */
@Slf4j
@RestController
@RequestMapping("/merchant-product")
@RequiredArgsConstructor
public class MerchantProductController {

    private final IMerchantProductService merchantProductService;
    private final IMerchantProductContractService productContractService;
    private final MerchantProductSkuMapper productSkuMapper;
    private final MerchantProductMapper productMapper;

    /**
     * 分页查询商品主数据列表
     */
    @GetMapping("/page")
    @PreAuthorize("hasAuthority('merchant:product:list')")
    public Result<PageResult<MerchantProduct>> page(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "20") Integer size,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) String productType,
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) String businessMode) {
        try {
            PageResult<MerchantProduct> result = merchantProductService.pageList(
                    page, size, keyword, categoryId, productType, status, businessMode);
            return Result.success(result);
        } catch (Exception e) {
            log.error("查询商品分页失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 获取商品详情
     */
    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('merchant:product:list')")
    public Result<MerchantProduct> detail(@PathVariable Long id) {
        try {
            MerchantProduct product = merchantProductService.getById(id);
            return Result.success(product);
        } catch (Exception e) {
            log.error("查询商品详情失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 获取合同的默认商品（兼容旧接口，内部查绑定表）
     */
    @GetMapping("/default")
    public Result<MerchantProduct> getDefaultProduct(@RequestParam Long contractId) {
        try {
            MerchantProduct product = merchantProductService.getDefaultByContractId(contractId);
            return Result.success(product);
        } catch (Exception e) {
            log.error("查询默认商品失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 新增商品（单条）
     */
    @PostMapping("/add")
    @PreAuthorize("hasAuthority('merchant:product:add')")
    @Log(module = "商品管理", function = "新增商品", description = "新增商品主数据",
         businessType = Log.BusinessType.INSERT, operationType = "ADD")
    public Result<String> add(@RequestBody MerchantProduct product) {
        try {
            merchantProductService.addProduct(product);
            return Result.success("新增成功");
        } catch (Exception e) {
            log.error("新增商品失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 批量新增商品（表格行内录入）
     */
    @PostMapping("/batch-add")
    @PreAuthorize("hasAuthority('merchant:product:add')")
    @Log(module = "商品管理", function = "批量新增商品", description = "批量新增商品主数据",
         businessType = Log.BusinessType.INSERT, operationType = "ADD")
    public Result<Integer> batchAdd(@RequestBody List<MerchantProduct> products) {
        try {
            int count = merchantProductService.batchAddProducts(products);
            return Result.success(count);
        } catch (Exception e) {
            log.error("批量新增商品失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 统一保存（自然属性 + 可选合同绑定），单条
     */
    @PostMapping("/save-with-binding")
    @PreAuthorize("hasAuthority('merchant:product:add')")
    @Log(module = "商品管理", function = "保存商品", description = "统一保存商品及合同绑定",
         businessType = Log.BusinessType.INSERT, operationType = "ADD")
    public Result<Long> saveWithBinding(@RequestBody ProductSaveDTO dto) {
        try {
            MerchantProduct product = merchantProductService.saveWithBinding(dto);
            return Result.success(product.getId());
        } catch (Exception e) {
            log.error("保存商品失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 批量统一保存（自然属性 + 可选合同绑定）
     */
    @PostMapping("/batch-save-with-binding")
    @PreAuthorize("hasAuthority('merchant:product:add')")
    @Log(module = "商品管理", function = "批量保存商品", description = "批量保存商品及合同绑定",
         businessType = Log.BusinessType.INSERT, operationType = "ADD")
    public Result<Integer> batchSaveWithBinding(@RequestBody List<ProductSaveDTO> dtoList) {
        try {
            int count = merchantProductService.batchSaveWithBinding(dtoList);
            return Result.success(count);
        } catch (Exception e) {
            log.error("批量保存商品失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 编辑商品
     */
    @PutMapping("/edit")
    @PreAuthorize("hasAuthority('merchant:product:edit')")
    @Log(module = "商品管理", function = "编辑商品", description = "编辑商品主数据",
         businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<String> edit(@RequestBody MerchantProduct product) {
        try {
            merchantProductService.updateProduct(product);
            return Result.success("编辑成功");
        } catch (Exception e) {
            log.error("编辑商品失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 删除商品
     */
    @DeleteMapping("/remove/{ids}")
    @PreAuthorize("hasAuthority('merchant:product:remove')")
    @Log(module = "商品管理", function = "删除商品", description = "删除商品主数据",
         businessType = Log.BusinessType.DELETE, operationType = "DELETE")
    public Result<String> remove(@PathVariable String ids) {
        try {
            String[] idArr = ids.split(",");
            List<Long> idList = new ArrayList<Long>();
            for (String id : idArr) {
                idList.add(Long.valueOf(id.trim()));
            }
            merchantProductService.removeProducts(idList);
            return Result.success("删除成功");
        } catch (Exception e) {
            log.error("删除商品失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 审核商品
     */
    @PutMapping("/{id}/approve")
    @PreAuthorize("hasAuthority('merchant:product:approve')")
    @Log(module = "商品管理", function = "审核商品", description = "审核通过商品",
         businessType = Log.BusinessType.UPDATE, operationType = "APPROVE")
    public Result<String> approve(@PathVariable Long id) {
        try {
            merchantProductService.approveProduct(id);
            return Result.success("审核成功");
        } catch (Exception e) {
            log.error("审核商品失败, id={}", id, e);
            return Result.error(e.getMessage());
        }
    }

    // ========== SKU管理端点 ==========

    /**
     * 查询商品的SKU列表
     */
    @GetMapping("/{id}/skus")
    @PreAuthorize("hasAuthority('merchant:product:list')")
    public Result<List<MerchantProductSku>> getSkuList(@PathVariable Long id) {
        try {
            List<MerchantProductSku> list = merchantProductService.getSkuList(id);
            return Result.success(list);
        } catch (Exception e) {
            log.error("查询SKU列表失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 自动生成SKU（根据维度配置）
     */
    @PostMapping("/{id}/skus/generate")
    @PreAuthorize("hasAuthority('merchant:product:edit')")
    @Log(module = "商品管理", function = "生成SKU", description = "根据维度配置自动生成SKU",
         businessType = Log.BusinessType.INSERT, operationType = "ADD")
    public Result<List<MerchantProductSku>> generateSkus(
            @PathVariable Long id,
            @RequestBody Map<String, Object> params) {
        try {
            String dim1Name = (String) params.get("dim1Name");
            @SuppressWarnings("unchecked")
            List<String> dim1Values = (List<String>) params.get("dim1Values");
            String dim2Name = (String) params.get("dim2Name");
            @SuppressWarnings("unchecked")
            List<String> dim2Values = (List<String>) params.get("dim2Values");

            List<MerchantProductSku> result = merchantProductService.generateSkus(
                    id, dim1Name, dim1Values, dim2Name, dim2Values);
            return Result.success(result);
        } catch (Exception e) {
            log.error("生成SKU失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 保存SKU列表
     */
    @PostMapping("/{id}/skus")
    @PreAuthorize("hasAuthority('merchant:product:edit')")
    @Log(module = "商品管理", function = "保存SKU", description = "保存商品SKU列表",
         businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<String> saveSkuList(
            @PathVariable Long id,
            @RequestBody List<ProductSaveDTO.SkuItem> skuItems) {
        try {
            merchantProductService.saveSkuList(id, skuItems);
            return Result.success("保存成功");
        } catch (Exception e) {
            log.error("保存SKU列表失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 删除单个SKU
     */
    @DeleteMapping("/sku/{skuId}")
    @PreAuthorize("hasAuthority('merchant:product:remove')")
    @Log(module = "商品管理", function = "删除SKU", description = "删除单个SKU",
         businessType = Log.BusinessType.DELETE, operationType = "DELETE")
    public Result<String> deleteSku(@PathVariable Long skuId) {
        try {
            productSkuMapper.deleteById(skuId);
            return Result.success("删除成功");
        } catch (Exception e) {
            log.error("删除SKU失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 查询合同下的商品列表（通过绑定表，兼容旧接口）
     */
    @GetMapping("/list")
    @PreAuthorize("hasAuthority('merchant:product:list')")
    public Result<List<MerchantProductContract>> listByContract(@RequestParam Long contractId) {
        try {
            List<MerchantProductContract> list = productContractService.listByContractId(contractId);
            return Result.success(list);
        } catch (Exception e) {
            log.error("查询合同商品列表失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * SKU分页查询（关联商品信息，用于采购订单选择商品）
     */
    @GetMapping("/sku/page")
    @PreAuthorize("hasAuthority('merchant:product:list')")
    public Result<PageResult<Map<String, Object>>> skuPage(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "20") Integer pageSize,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String productCode,
            @RequestParam(required = false) String skuCode) {
        try {
            LambdaQueryWrapper<MerchantProductSku> wrapper = new LambdaQueryWrapper<MerchantProductSku>();
            wrapper.eq(MerchantProductSku::getStatus, 1);
            if (skuCode != null && !skuCode.isEmpty()) {
                wrapper.like(MerchantProductSku::getSkuCode, skuCode);
            }
            if (keyword != null && !keyword.isEmpty()) {
                wrapper.and(w -> w.like(MerchantProductSku::getSkuName, keyword)
                        .or().like(MerchantProductSku::getSkuBarcode, keyword)
                        .or().like(MerchantProductSku::getSkuCode, keyword));
            }
            wrapper.orderByDesc(MerchantProductSku::getCreateTime);

            IPage<MerchantProductSku> page = productSkuMapper.selectPage(
                    new Page<>(pageNum, pageSize), wrapper);

            List<Map<String, Object>> records = new ArrayList<>();
            for (MerchantProductSku sku : page.getRecords()) {
                Map<String, Object> item = new HashMap<>();
                item.put("skuId", sku.getId());
                item.put("skuCode", sku.getSkuCode());
                item.put("skuName", sku.getSkuName());
                item.put("skuBarcode", sku.getSkuBarcode());
                item.put("specValues", (sku.getDim1Value() != null ? sku.getDim1Value() : "")
                        + (sku.getDim2Value() != null ? "/" + sku.getDim2Value() : ""));
                item.put("retailPrice", sku.getRetailPrice());
                item.put("costPrice", sku.getCostPrice());
                item.put("taxRate", sku.getTaxRate());
                item.put("productId", sku.getProductId());

                // 关联商品信息
                if (sku.getProductId() != null) {
                    MerchantProduct product = productMapper.selectById(sku.getProductId());
                    if (product != null) {
                        item.put("productCode", product.getProductCode());
                        item.put("productName", product.getProductName());
                        item.put("specification", product.getSpecification());
                        // 如果 productCode 有筛选条件，跳过不匹配的
                        if (productCode != null && !productCode.isEmpty()
                                && (product.getProductCode() == null
                                || !product.getProductCode().contains(productCode))) {
                            continue;
                        }
                    }
                }
                records.add(item);
            }

            PageResult<Map<String, Object>> result = new PageResult<>();
            result.setRecords(records);
            result.setTotal((int) page.getTotal());
            return Result.success(result);
        } catch (Exception e) {
            log.error("SKU分页查询失败", e);
            return Result.error(e.getMessage());
        }
    }
}
