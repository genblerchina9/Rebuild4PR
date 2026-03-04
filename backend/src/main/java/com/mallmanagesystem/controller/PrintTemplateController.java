package com.mallmanagesystem.controller;

import com.mallmanagesystem.annotation.Log;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.entity.PrintTemplate;
import com.mallmanagesystem.service.IPrintTemplateService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@RequestMapping("/system/print-template")
@RequiredArgsConstructor
@Validated
public class PrintTemplateController {

    private final IPrintTemplateService printTemplateService;

    /**
     * 分页查询模板列表（不含JSON大字段）
     */
    @GetMapping("/page")
    @PreAuthorize("hasAuthority('system:printTemplate:list')")
    public Result<PageResult<PrintTemplate>> getTemplatePage(
            @RequestParam(required = false) String templateKey,
            @RequestParam(required = false) String templateName,
            @RequestParam(required = false) Integer status,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size) {
        try {
            PageResult<PrintTemplate> result = printTemplateService.getTemplatePage(
                    templateKey, templateName, status, page, size);
            return Result.success(result);
        } catch (Exception e) {
            log.error("查询打印模板列表失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 获取模板详情（含JSON）
     */
    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('system:printTemplate:query')")
    public Result<PrintTemplate> getTemplateDetail(@PathVariable Long id) {
        try {
            PrintTemplate template = printTemplateService.getTemplateDetail(id);
            return Result.success(template);
        } catch (Exception e) {
            log.error("获取打印模板详情失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 获取某业务类型的默认模板（登录即可访问）
     */
    @GetMapping("/default/{templateKey}")
    public Result<PrintTemplate> getDefaultTemplate(@PathVariable String templateKey) {
        try {
            PrintTemplate template = printTemplateService.getDefaultTemplate(templateKey);
            return Result.success(template);
        } catch (Exception e) {
            log.error("获取默认打印模板失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 创建模板
     */
    @PostMapping("/create")
    @PreAuthorize("hasAuthority('system:printTemplate:add')")
    @Log(module = "打印模板", function = "创建模板", description = "创建打印模板",
         businessType = Log.BusinessType.INSERT, operationType = "ADD")
    public Result<Void> createTemplate(@RequestBody PrintTemplate template) {
        try {
            printTemplateService.createTemplate(template);
            return Result.success();
        } catch (Exception e) {
            log.error("创建打印模板失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 更新模板
     */
    @PutMapping("/update")
    @PreAuthorize("hasAuthority('system:printTemplate:edit')")
    @Log(module = "打印模板", function = "更新模板", description = "更新打印模板",
         businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> updateTemplate(@RequestBody PrintTemplate template) {
        try {
            printTemplateService.updateTemplate(template);
            return Result.success();
        } catch (Exception e) {
            log.error("更新打印模板失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 删除模板
     */
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('system:printTemplate:delete')")
    @Log(module = "打印模板", function = "删除模板", description = "删除打印模板",
         businessType = Log.BusinessType.DELETE, operationType = "DELETE")
    public Result<Void> deleteTemplate(@PathVariable Long id) {
        try {
            printTemplateService.deleteTemplate(id);
            return Result.success();
        } catch (Exception e) {
            log.error("删除打印模板失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 设为默认模板
     */
    @PutMapping("/{id}/set-default")
    @PreAuthorize("hasAuthority('system:printTemplate:edit')")
    @Log(module = "打印模板", function = "设置默认模板", description = "设置默认打印模板",
         businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> setDefault(@PathVariable Long id) {
        try {
            printTemplateService.setDefault(id);
            return Result.success();
        } catch (Exception e) {
            log.error("设置默认模板失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 克隆模板
     */
    @PostMapping("/{id}/clone")
    @PreAuthorize("hasAuthority('system:printTemplate:add')")
    @Log(module = "打印模板", function = "克隆模板", description = "克隆打印模板",
         businessType = Log.BusinessType.INSERT, operationType = "ADD")
    public Result<PrintTemplate> cloneTemplate(@PathVariable Long id) {
        try {
            PrintTemplate cloned = printTemplateService.cloneTemplate(id);
            return Result.success(cloned);
        } catch (Exception e) {
            log.error("克隆打印模板失败", e);
            return Result.error(e.getMessage());
        }
    }
}
