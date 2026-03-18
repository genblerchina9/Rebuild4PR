package com.mallmanagesystem.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mallmanagesystem.annotation.Log;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.entity.MerchantInvoiceInfo;
import com.mallmanagesystem.entity.SysUser;
import com.mallmanagesystem.mapper.SysUserMapper;
import com.mallmanagesystem.service.IMerchantInvoiceInfoService;
import com.mallmanagesystem.util.SecurityUtils;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import java.util.List;
import java.util.Map;

/**
 * 商户开票信息控制器
 *
 * @author system
 * @version 1.0.0
 * @since 2026-03-16
 */
@RestController
@RequestMapping("/merchant/invoice-info")
public class MerchantInvoiceInfoController {

    @Resource
    private IMerchantInvoiceInfoService invoiceInfoService;

    @Resource
    private SysUserMapper sysUserMapper;

    /**
     * 获取当前用户的开票信息列表（小程序端）
     */
    @GetMapping("/my-list")
    public Result<List<MerchantInvoiceInfo>> getMyList() {
        Long userId = SecurityUtils.getCurrentUserId();
        if (userId == null) {
            return Result.error("请先登录");
        }
        SysUser user = sysUserMapper.selectById(userId);
        if (user == null || user.getMerchantId() == null) {
            return Result.error("无法获取商户信息");
        }
        return invoiceInfoService.getListByMerchantId(user.getMerchantId());
    }

    /**
     * 获取当前用户的默认开票信息（小程序端）
     */
    @GetMapping("/my-default")
    public Result<MerchantInvoiceInfo> getMyDefault() {
        Long userId = SecurityUtils.getCurrentUserId();
        if (userId == null) {
            return Result.error("请先登录");
        }
        SysUser user = sysUserMapper.selectById(userId);
        if (user == null || user.getMerchantId() == null) {
            return Result.error("无法获取商户信息");
        }
        return invoiceInfoService.getDefaultByMerchantId(user.getMerchantId());
    }

    /**
     * 获取商户的开票信息列表
     */
    @GetMapping("/list")
    public Result<List<MerchantInvoiceInfo>> getList(@RequestParam Long merchantId) {
        return invoiceInfoService.getListByMerchantId(merchantId);
    }

    /**
     * 根据合同ID获取商户开票信息列表
     */
    @GetMapping("/list-by-contract")
    public Result<List<MerchantInvoiceInfo>> getListByContract(@RequestParam Long contractId) {
        return invoiceInfoService.getListByContractId(contractId);
    }

    /**
     * 获取商户的默认开票信息
     */
    @GetMapping("/default")
    public Result<MerchantInvoiceInfo> getDefault(@RequestParam Long merchantId) {
        return invoiceInfoService.getDefaultByMerchantId(merchantId);
    }

    /**
     * 获取开票信息详情
     */
    @GetMapping("/{id:\\d+}")
    public Result<MerchantInvoiceInfo> getDetail(@PathVariable Long id) {
        MerchantInvoiceInfo info = invoiceInfoService.getById(id);
        if (info == null || info.getDeleted() == 1) {
            return Result.error("开票信息不存在");
        }
        return Result.success(info);
    }

    /**
     * 新增开票信息
     */
    @PostMapping("/add")
    @Log(module = "开票信息", function = "新增开票信息", description = "新增商户开票抬头",
            businessType = Log.BusinessType.INSERT, operationType = "ADD")
    public Result<MerchantInvoiceInfo> add(@RequestBody MerchantInvoiceInfo info) {
        return invoiceInfoService.add(info);
    }

    /**
     * 更新开票信息
     */
    @PutMapping("/update")
    @Log(module = "开票信息", function = "更新开票信息", description = "更新商户开票抬头",
            businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> update(@RequestBody MerchantInvoiceInfo info) {
        return invoiceInfoService.update(info);
    }

    /**
     * 删除开票信息
     */
    @DeleteMapping("/{id:\\d+}")
    @Log(module = "开票信息", function = "删除开票信息", description = "删除商户开票抬头",
            businessType = Log.BusinessType.DELETE, operationType = "DELETE")
    public Result<Void> delete(@PathVariable Long id) {
        return invoiceInfoService.delete(id);
    }

    /**
     * 设置默认开票信息
     */
    @PutMapping("/set-default")
    @Log(module = "开票信息", function = "设置默认", description = "设置默认开票信息",
            businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> setDefault(@RequestBody Map<String, Long> params) {
        Long merchantId = params.get("merchantId");
        Long infoId = params.get("infoId");
        if (infoId == null) {
            infoId = params.get("infoId");
        }
        return invoiceInfoService.setDefault(merchantId, infoId);
    }

    /**
     * 分页查询（后台管理用）
     */
    @GetMapping("/page")
    public Result<Page<MerchantInvoiceInfo>> getPage(
            @RequestParam(required = false) Long merchantId,
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer size) {
        return invoiceInfoService.getPage(merchantId, page, size);
    }
}
