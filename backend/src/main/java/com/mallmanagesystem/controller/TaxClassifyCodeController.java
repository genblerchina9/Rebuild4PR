package com.mallmanagesystem.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.entity.TaxClassifyCode;
import com.mallmanagesystem.service.ITaxClassifyCodeService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 税收分类编码 Controller
 *
 * @author system
 * @version 1.0.0
 * @since 2026-03-18
 */
@RestController
@RequestMapping("/system/tax-classify-code")
@RequiredArgsConstructor
public class TaxClassifyCodeController {

    private final ITaxClassifyCodeService taxClassifyCodeService;

    /**
     * 获取所有末级税收分类编码
     */
    @GetMapping("/list")
    public Result<List<TaxClassifyCode>> listLeafCodes() {
        List<TaxClassifyCode> list = taxClassifyCodeService.listLeafCodes();
        return Result.success(list);
    }

    /**
     * 根据ID获取详情
     */
    @GetMapping("/{id}")
    public Result<TaxClassifyCode> getById(@PathVariable Long id) {
        TaxClassifyCode code = taxClassifyCodeService.getById(id);
        return Result.success(code);
    }

    /**
     * 根据编码获取详情
     */
    @GetMapping("/by-code/{code}")
    public Result<TaxClassifyCode> getByCode(@PathVariable String code) {
        TaxClassifyCode taxCode = taxClassifyCodeService.getByCode(code);
        return Result.success(taxCode);
    }
}
