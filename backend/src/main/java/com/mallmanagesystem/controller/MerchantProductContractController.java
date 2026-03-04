package com.mallmanagesystem.controller;

import com.mallmanagesystem.annotation.Log;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.entity.MerchantProductContract;
import com.mallmanagesystem.service.IMerchantProductContractService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 商品-合同绑定Controller
 */
@Slf4j
@RestController
@RequestMapping("/product-contract")
@RequiredArgsConstructor
public class MerchantProductContractController {

    private final IMerchantProductContractService productContractService;

    /**
     * 合同商品绑定列表
     */
    @GetMapping("/list")
    @PreAuthorize("hasAuthority('merchant:product:binding:list')")
    public Result<List<MerchantProductContract>> listByContract(@RequestParam Long contractId) {
        try {
            List<MerchantProductContract> list = productContractService.listByContractId(contractId);
            return Result.success(list);
        } catch (Exception e) {
            log.error("查询合同商品绑定列表失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 商品的所有合同绑定列表（从商品维度查看绑定了哪些合同）
     */
    @GetMapping("/by-product")
    @PreAuthorize("hasAuthority('merchant:product:binding:list')")
    public Result<List<MerchantProductContract>> listByProduct(@RequestParam Long productId) {
        try {
            List<MerchantProductContract> list = productContractService.listByProductId(productId);
            return Result.success(list);
        } catch (Exception e) {
            log.error("查询商品合同绑定列表失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 合同默认商品
     */
    @GetMapping("/default")
    @PreAuthorize("hasAuthority('merchant:product:binding:list')")
    public Result<MerchantProductContract> getDefault(@RequestParam Long contractId) {
        try {
            MerchantProductContract binding = productContractService.getDefaultByContractId(contractId);
            return Result.success(binding);
        } catch (Exception e) {
            log.error("查询合同默认商品绑定失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 绑定商品到合同
     */
    @PostMapping("/bind")
    @PreAuthorize("hasAuthority('merchant:product:binding:edit')")
    @Log(module = "商品管理", function = "绑定商品", description = "绑定商品到合同",
         businessType = Log.BusinessType.INSERT, operationType = "ADD")
    public Result<String> bind(@RequestBody MerchantProductContract binding) {
        try {
            productContractService.bindProduct(binding);
            return Result.success("绑定成功");
        } catch (Exception e) {
            log.error("绑定商品失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 更新绑定业务属性
     */
    @PutMapping("/update")
    @PreAuthorize("hasAuthority('merchant:product:binding:edit')")
    @Log(module = "商品管理", function = "更新绑定", description = "更新商品合同绑定业务属性",
         businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<String> update(@RequestBody MerchantProductContract binding) {
        try {
            productContractService.updateBinding(binding);
            return Result.success("更新成功");
        } catch (Exception e) {
            log.error("更新绑定失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 解绑
     */
    @DeleteMapping("/unbind/{id}")
    @PreAuthorize("hasAuthority('merchant:product:binding:edit')")
    @Log(module = "商品管理", function = "解绑商品", description = "解绑商品与合同关系",
         businessType = Log.BusinessType.DELETE, operationType = "DELETE")
    public Result<String> unbind(@PathVariable Long id) {
        try {
            productContractService.unbindProduct(id);
            return Result.success("解绑成功");
        } catch (Exception e) {
            log.error("解绑商品失败", e);
            return Result.error(e.getMessage());
        }
    }
}
