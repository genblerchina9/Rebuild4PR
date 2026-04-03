package com.mallmanagesystem.voucher.controller;

import com.mallmanagesystem.annotation.Log;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.voucher.core.entity.FinanceSubject;
import com.mallmanagesystem.voucher.core.service.IFinanceSubjectService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import javax.validation.constraints.NotNull;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 财务科目对照管理控制器
 * 支持三种对照类型：费用项(FEE_ITEM)、往来单位(SUPPLIER)、往来单位按门店(SUPPLIER_CHANNEL)
 */
@Slf4j
@RestController
@RequestMapping("/finance/subject")
@RequiredArgsConstructor
@Validated
public class FinanceSubjectController {

    private final IFinanceSubjectService financeSubjectService;

    /**
     * 按对照类型查询科目映射列表（支持分页）
     * @param mappingType 对照类型(FEE_ITEM/SUPPLIER/SUPPLIER_CHANNEL)，必填
     * @param erpType     ERP类型(NC/KINGDEE/SAP)
     * @param keyword     关键字搜索
     * @param page        页码(从1开始)，默认1
     * @param size        每页条数，默认20
     */
    @GetMapping("/list")
    @PreAuthorize("hasAuthority('finance:subject:list')")
    public Result<Map<String, Object>> list(
            @RequestParam String mappingType,
            @RequestParam(required = false) String erpType,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size) {
        try {
            List<FinanceSubject> list = financeSubjectService.getByMappingType(
                    mappingType, erpType, keyword, page, size);
            Integer total = financeSubjectService.getCountByMappingType(
                    mappingType, erpType, keyword);
            Map<String, Object> result = new HashMap<String, Object>();
            result.put("records", list);
            result.put("total", total);
            result.put("page", page);
            result.put("size", size);
            return Result.success(result);
        } catch (Exception e) {
            log.error("查询科目对照列表失败, mappingType={}", mappingType, e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 根据ID获取单条科目映射详情
     */
    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('finance:subject:query')")
    public Result<FinanceSubject> getById(@PathVariable @NotNull Long id) {
        try {
            FinanceSubject subject = financeSubjectService.getById(id);
            return Result.success(subject);
        } catch (Exception e) {
            log.error("获取科目对照详情失败, id={}", id, e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 创建科目映射
     */
    @PostMapping("/create")
    @PreAuthorize("hasAuthority('finance:subject:add')")
    @Log(module = "科目对照", function = "创建科目对照", description = "创建科目对照记录",
         businessType = Log.BusinessType.INSERT, operationType = "ADD")
    public Result<Void> create(@RequestBody FinanceSubject financeSubject) {
        try {
            financeSubjectService.save(financeSubject);
            return Result.success();
        } catch (Exception e) {
            log.error("创建科目对照失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 修改科目映射
     */
    @PutMapping("/update")
    @PreAuthorize("hasAuthority('finance:subject:edit')")
    @Log(module = "科目对照", function = "修改科目对照", description = "修改科目对照记录",
         businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> update(@RequestBody FinanceSubject financeSubject) {
        try {
            financeSubjectService.updateById(financeSubject);
            return Result.success();
        } catch (Exception e) {
            log.error("修改科目对照失败, id: {}", financeSubject.getId(), e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 删除科目映射
     */
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('finance:subject:remove')")
    @Log(module = "科目对照", function = "删除科目对照", description = "删除科目对照记录",
         businessType = Log.BusinessType.DELETE, operationType = "DELETE")
    public Result<Void> delete(@PathVariable @NotNull Long id) {
        try {
            financeSubjectService.removeById(id);
            return Result.success();
        } catch (Exception e) {
            log.error("删除科目对照失败, id: {}", id, e);
            return Result.error(e.getMessage());
        }
    }
}
