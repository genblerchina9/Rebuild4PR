package com.mallmanagesystem.controller;

import com.mallmanagesystem.annotation.Log;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.entity.SysCodeRule;
import com.mallmanagesystem.service.ICodeRuleService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 编码生成规则管理控制器
 */
@Slf4j
@RestController
@RequestMapping("/code-rule")
@RequiredArgsConstructor
public class CodeRuleController {

    private final ICodeRuleService codeRuleService;

    /**
     * 查询全部编码规则
     */
    @GetMapping("/list")
    public Result<List<SysCodeRule>> list() {
        return Result.success(codeRuleService.list());
    }

    /**
     * 单条规则详情
     */
    @GetMapping("/{ruleCode}")
    public Result<SysCodeRule> getByRuleCode(@PathVariable String ruleCode) {
        return Result.success(codeRuleService.getRule(ruleCode));
    }

    /**
     * 修改规则配置
     */
    @PutMapping("/update")
    @PreAuthorize("hasAuthority('system:codeRule:edit')")
    @Log(module = "编码规则", function = "修改编码规则", description = "修改编码规则配置",
            businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Boolean> update(@RequestBody SysCodeRule rule) {
        return Result.success(codeRuleService.updateRule(rule));
    }

    /**
     * 获取编码配置（供业务前端调用，如 DeptForm）
     */
    @GetMapping("/config/{ruleCode}")
    public Result<Map<String, Object>> getCodeConfig(@PathVariable String ruleCode) {
        return Result.success(codeRuleService.getCodeConfig(ruleCode));
    }

    /**
     * 生成预览编码（不消耗序列号）
     */
    @PostMapping("/preview/{ruleCode}")
    public Result<Map<String, Object>> preview(@PathVariable String ruleCode,
                                                @RequestBody(required = false) Map<String, String> params) {
        try {
            SysCodeRule rule = codeRuleService.getRule(ruleCode);
            Map<String, Object> result = new java.util.HashMap<>();
            result.put("ruleCode", rule.getRuleCode());
            result.put("ruleName", rule.getRuleName());
            result.put("codePattern", rule.getCodePattern());
            result.put("example", rule.getExample());

            String parentCode = params != null ? params.get("parentCode") : null;
            // 构造预览编码（使用模拟序列号）
            String previewCode = buildPreviewCode(rule, parentCode);
            result.put("previewCode", previewCode);

            return Result.success(result);
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    /**
     * 生成下一个编码（供业务系统调用）
     */
    @PostMapping("/generate/{ruleCode}")
    public Result<String> generate(@PathVariable String ruleCode,
                                    @RequestBody(required = false) Map<String, String> params) {
        try {
            String parentCode = params != null ? params.get("parentCode") : null;
            String code;
            if (parentCode != null) {
                code = codeRuleService.generateNextCode(ruleCode, parentCode);
            } else {
                code = codeRuleService.generateNextCode(ruleCode);
            }
            return Result.success(code);
        } catch (Exception e) {
            log.error("生成编码失败: ruleCode={}", ruleCode, e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 校验编码格式
     */
    @PostMapping("/validate/{ruleCode}")
    public Result<Boolean> validate(@PathVariable String ruleCode,
                                     @RequestBody Map<String, String> params) {
        String code = params.get("code");
        String parentCode = params.get("parentCode");
        boolean valid = codeRuleService.validateCode(ruleCode, code, parentCode);
        return Result.success(valid);
    }

    // ==================== 私有方法 ====================

    private String buildPreviewCode(SysCodeRule rule, String parentCode) {
        String pattern = rule.getCodePattern();
        String prefix = rule.getPrefix() != null ? rule.getPrefix() : "";
        String sep = rule.getSeparator() != null ? rule.getSeparator() : "";
        int seqLen = rule.getSeqLength() != null ? rule.getSeqLength() : 4;

        switch (pattern) {
            case "PURE_SEQ":
                return prefix + sep + String.format("%0" + seqLen + "d", 1);
            case "DATE_SEQ":
                String df = rule.getDateFormat() != null ? rule.getDateFormat() : "yyyyMMdd";
                String datePart = java.time.LocalDate.now().format(
                        java.time.format.DateTimeFormatter.ofPattern(df));
                return prefix + sep + datePart + sep + String.format("%0" + seqLen + "d", 1);
            case "HIERARCHICAL":
                return buildHierarchicalPreview(rule, parentCode);
            default:
                return rule.getExample();
        }
    }

    private String buildHierarchicalPreview(SysCodeRule rule, String parentCode) {
        String levelLengths = rule.getLevelLengths();
        if (levelLengths == null || levelLengths.isEmpty()) {
            return "01";
        }
        String[] parts = levelLengths.split(",");
        if (parentCode == null || parentCode.isEmpty()) {
            int len = Integer.parseInt(parts[0].trim());
            return String.format("%0" + len + "d", 1);
        }
        int level = 0;
        int pos = 0;
        for (String p : parts) {
            int segLen = Integer.parseInt(p.trim());
            pos += segLen;
            if (pos <= parentCode.length()) {
                level++;
            } else {
                break;
            }
        }
        int nextLevel = level + 1;
        if (nextLevel > parts.length) {
            return parentCode;
        }
        int segLen = Integer.parseInt(parts[nextLevel - 1].trim());
        return parentCode + String.format("%0" + segLen + "d", 1);
    }
}
