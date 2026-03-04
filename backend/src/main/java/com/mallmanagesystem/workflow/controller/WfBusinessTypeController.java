package com.mallmanagesystem.workflow.controller;

import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.workflow.entity.WfBusinessType;
import com.mallmanagesystem.workflow.service.IWfBusinessTypeService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 工作流业务类型字典Controller
 *
 * @author system
 * @version 1.0.0
 */
@RestController
@RequestMapping("/workflow/business-types")
@RequiredArgsConstructor
public class WfBusinessTypeController {

    private final IWfBusinessTypeService wfBusinessTypeService;

    /**
     * 获取所有启用的业务类型
     */
    @GetMapping
    public Result<List<WfBusinessType>> listBusinessTypes() {
        return Result.success(wfBusinessTypeService.listAllActive());
    }

    /**
     * 刷新业务类型缓存
     */
    @PostMapping("/refresh-cache")
    public Result<Void> refreshCache() {
        wfBusinessTypeService.refreshCache();
        return Result.success(null);
    }
}
