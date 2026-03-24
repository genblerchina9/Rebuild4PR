package com.mallmanagesystem.controller;

import com.mallmanagesystem.annotation.Log;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.dto.NotificationTemplateDTO;
import com.mallmanagesystem.entity.SysNotificationTemplate;
import com.mallmanagesystem.service.INotificationTemplateService;
import com.mallmanagesystem.util.SecurityUtils;
import com.mallmanagesystem.vo.NotificationTemplateVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 通知模板Controller
 */
@Slf4j
@RestController
@RequestMapping("/system/notification-template")
@RequiredArgsConstructor
public class NotificationTemplateController {

    private final INotificationTemplateService templateService;

    /**
     * 分页查询模板列表
     */
    @GetMapping("/page")
    @PreAuthorize("hasAuthority('system:notificationTemplate:list')")
    public Result<PageResult<NotificationTemplateVO>> getPage(
            @RequestParam(required = false) String templateKey,
            @RequestParam(required = false) String templateName,
            @RequestParam(required = false) String type,
            @RequestParam(required = false) String bizType,
            @RequestParam(required = false) Integer status,
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "20") Integer size) {
        try {
            return Result.success(templateService.getPage(templateKey, templateName, type, bizType, status, page, size));
        } catch (Exception e) {
            log.error("查询通知模板列表失败", e);
            return Result.error("查询通知模板列表失败: " + e.getMessage());
        }
    }

    /**
     * 获取所有启用的模板（下拉选择用）
     */
    @GetMapping("/list")
    public Result<List<Map<String, Object>>> getActiveList(
            @RequestParam(required = false) String bizType) {
        try {
            List<SysNotificationTemplate> templates;
            if (bizType != null && !bizType.isEmpty()) {
                templates = templateService.getByBizType(bizType).stream()
                        .map(vo -> {
                            SysNotificationTemplate t = new SysNotificationTemplate();
                            t.setId(vo.getId());
                            t.setTemplateKey(vo.getTemplateKey());
                            t.setTemplateName(vo.getTemplateName());
                            t.setBizType(vo.getBizType());
                            return t;
                        })
                        .collect(Collectors.toList());
            } else {
                templates = templateService.getAllEnabled();
            }
            // 转换为简化格式供前端下拉使用
            List<Map<String, Object>> result = templates.stream()
                    .map(t -> {
                        Map<String, Object> item = new HashMap<>();
                        item.put("id", t.getId());
                        item.put("templateKey", t.getTemplateKey());
                        item.put("templateName", t.getTemplateName());
                        item.put("bizType", t.getBizType());
                        return item;
                    })
                    .collect(Collectors.toList());
            return Result.success(result);
        } catch (Exception e) {
            log.error("获取启用的通知模板列表失败", e);
            return Result.error("获取通知模板列表失败: " + e.getMessage());
        }
    }

    /**
     * 获取模板详情
     */
    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('system:notificationTemplate:query')")
    public Result<NotificationTemplateVO> getDetail(@PathVariable Long id) {
        try {
            NotificationTemplateVO vo = templateService.getDetail(id);
            if (vo == null) {
                return Result.error("模板不存在");
            }
            return Result.success(vo);
        } catch (Exception e) {
            log.error("获取通知模板详情失败", e);
            return Result.error("获取通知模板详情失败: " + e.getMessage());
        }
    }

    /**
     * 新增模板
     */
    @PostMapping
    @PreAuthorize("hasAuthority('system:notificationTemplate:add')")
    @Log(module = "通知模板", function = "新增模板", description = "新增通知模板",
         businessType = Log.BusinessType.INSERT, operationType = "ADD")
    public Result<Long> create(@Valid @RequestBody NotificationTemplateDTO dto) {
        try {
            Long id = templateService.create(dto);
            return Result.success(id);
        } catch (Exception e) {
            log.error("新增通知模板失败", e);
            return Result.error("新增通知模板失败: " + e.getMessage());
        }
    }

    /**
     * 修改模板
     */
    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('system:notificationTemplate:edit')")
    @Log(module = "通知模板", function = "修改模板", description = "修改通知模板",
         businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> update(@PathVariable Long id, @Valid @RequestBody NotificationTemplateDTO dto) {
        try {
            boolean success = templateService.update(id, dto);
            if (success) {
                return Result.success(null);
            }
            return Result.error("模板不存在或已删除");
        } catch (Exception e) {
            log.error("修改通知模板失败", e);
            return Result.error("修改通知模板失败: " + e.getMessage());
        }
    }

    /**
     * 删除模板
     */
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('system:notificationTemplate:remove')")
    @Log(module = "通知模板", function = "删除模板", description = "删除通知模板",
         businessType = Log.BusinessType.DELETE, operationType = "DELETE")
    public Result<Void> delete(@PathVariable Long id) {
        try {
            boolean success = templateService.delete(id);
            if (success) {
                return Result.success(null);
            }
            return Result.error("模板不存在或已删除");
        } catch (Exception e) {
            log.error("删除通知模板失败", e);
            return Result.error("删除通知模板失败: " + e.getMessage());
        }
    }

    /**
     * 切换状态
     */
    @PutMapping("/{id}/toggle-status")
    @PreAuthorize("hasAuthority('system:notificationTemplate:edit')")
    @Log(module = "通知模板", function = "切换状态", description = "切换通知模板状态",
         businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> toggleStatus(@PathVariable Long id) {
        try {
            boolean success = templateService.toggleStatus(id);
            if (success) {
                return Result.success(null);
            }
            return Result.error("模板不存在或已删除");
        } catch (Exception e) {
            log.error("切换通知模板状态失败", e);
            return Result.error("切换状态失败: " + e.getMessage());
        }
    }

    /**
     * 获取业务类型选项（用于筛选）
     */
    @GetMapping("/biz-types")
    public Result<List<Map<String, String>>> getBizTypes() {
        try {
            List<Map<String, String>> bizTypes = templateService.getAllEnabled().stream()
                    .map(t -> t.getBizType())
                    .distinct()
                    .map(type -> {
                        Map<String, String> item = new HashMap<>();
                        item.put("value", type);
                        item.put("label", getBizTypeLabel(type));
                        return item;
                    })
                    .collect(Collectors.toList());
            return Result.success(bizTypes);
        } catch (Exception e) {
            log.error("获取业务类型列表失败", e);
            return Result.error("获取业务类型列表失败: " + e.getMessage());
        }
    }

    private String getBizTypeLabel(String bizType) {
        if (bizType == null) return "";
        switch (bizType) {
            case "CONTRACT": return "合同";
            case "BILLING": return "账单";
            case "RENOVATION": return "装修";
            case "INTENTION": return "意向";
            case "WORK_ORDER": return "工单";
            case "TASK": return "任务";
            default: return bizType;
        }
    }
}
