package com.mallmanagesystem.controller;

import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.entity.BaseBusinessType;
import com.mallmanagesystem.service.IBaseBusinessTypeService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import java.util.List;

/**
 * 业态类型管理控制器
 *
 * @author system
 * @version 1.0.0
 * @since 2026-02-14
 */
@Slf4j
@RestController
@RequestMapping("/base/business-type")
@RequiredArgsConstructor
@Validated
public class BaseBusinessTypeController {

    private final IBaseBusinessTypeService businessTypeService;

    /**
     * 获取业态类型树形结构
     */
    @GetMapping("/tree")
    @PreAuthorize("hasAuthority('base:businessType:list')")
    public Result<List<BaseBusinessType>> getBusinessTypeTree() {
        try {
            List<BaseBusinessType> tree = businessTypeService.getBusinessTypeTree();
            return Result.success(tree);
        } catch (Exception e) {
            log.error("获取业态类型树形结构失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 获取所有启用的业态类型列表（扁平列表）
     */
    @GetMapping("/list")
    public Result<List<BaseBusinessType>> getActiveBusinessTypes() {
        try {
            List<BaseBusinessType> list = businessTypeService.getActiveBusinessTypes();
            return Result.success(list);
        } catch (Exception e) {
            log.error("获取业态类型列表失败", e);
            return Result.error("获取业态类型列表失败");
        }
    }

    /**
     * 根据层级获取业态类型
     */
    @GetMapping("/level/{level}")
    @PreAuthorize("hasAuthority('base:businessType:list')")
    public Result<List<BaseBusinessType>> getBusinessTypesByLevel(@PathVariable Integer level) {
        try {
            List<BaseBusinessType> list = businessTypeService.getBusinessTypesByLevel(level);
            return Result.success(list);
        } catch (Exception e) {
            log.error("根据层级获取业态类型失败, level: {}", level, e);
            return Result.error("获取业态类型列表失败");
        }
    }

    /**
     * 获取子业态类型列表
     */
    @GetMapping("/children/{parentId}")
    @PreAuthorize("hasAuthority('base:businessType:list')")
    public Result<List<BaseBusinessType>> getChildrenByParentId(@PathVariable Long parentId) {
        try {
            List<BaseBusinessType> list = businessTypeService.getChildrenByParentId(parentId);
            return Result.success(list);
        } catch (Exception e) {
            log.error("获取子业态类型列表失败, parentId: {}", parentId, e);
            return Result.error("获取子业态类型列表失败");
        }
    }

    /**
     * 根据ID获取业态类型详情
     */
    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('base:businessType:query')")
    public Result<BaseBusinessType> getBusinessTypeById(@PathVariable @NotNull Long id) {
        try {
            BaseBusinessType businessType = businessTypeService.getBusinessTypeById(id);
            return Result.success(businessType);
        } catch (Exception e) {
            log.error("根据ID获取业态类型详情失败, id: {}", id, e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 创建业态类型
     */
    @PostMapping("/create")
    @PreAuthorize("hasAuthority('base:businessType:add')")
    public Result<Void> createBusinessType(@Valid @RequestBody BaseBusinessType businessType) {
        try {
            boolean result = businessTypeService.createBusinessType(businessType);
            if (result) {
                return Result.success();
            } else {
                return Result.error("创建业态类型失败");
            }
        } catch (Exception e) {
            log.error("创建业态类型失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 更新业态类型
     */
    @PutMapping("/update")
    @PreAuthorize("hasAuthority('base:businessType:edit')")
    public Result<Void> updateBusinessType(@Valid @RequestBody BaseBusinessType businessType) {
        try {
            boolean result = businessTypeService.updateBusinessType(businessType);
            if (result) {
                return Result.success();
            } else {
                return Result.error("更新业态类型失败");
            }
        } catch (Exception e) {
            log.error("更新业态类型失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 删除业态类型
     */
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('base:businessType:delete')")
    public Result<Void> deleteBusinessType(@PathVariable @NotNull Long id) {
        try {
            boolean result = businessTypeService.deleteBusinessType(id);
            if (result) {
                return Result.success();
            } else {
                return Result.error("删除业态类型失败");
            }
        } catch (Exception e) {
            log.error("删除业态类型失败, id: {}", id, e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 批量删除业态类型
     */
    @DeleteMapping("/batch")
    @PreAuthorize("hasAuthority('base:businessType:delete')")
    public Result<Void> deleteBusinessTypes(@RequestBody List<Long> ids) {
        try {
            boolean result = businessTypeService.deleteBusinessTypes(ids);
            if (result) {
                return Result.success();
            } else {
                return Result.error("批量删除业态类型失败");
            }
        } catch (Exception e) {
            log.error("批量删除业态类型失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 更新业态类型状态
     */
    @PutMapping("/{id}/status/{status}")
    @PreAuthorize("hasAuthority('base:businessType:edit')")
    public Result<Void> updateBusinessTypeStatus(
            @PathVariable @NotNull Long id,
            @PathVariable @NotNull Integer status) {
        try {
            boolean result = businessTypeService.updateBusinessTypeStatus(id, status);
            if (result) {
                return Result.success();
            } else {
                return Result.error("更新业态类型状态失败");
            }
        } catch (Exception e) {
            log.error("更新业态类型状态失败, id: {}, status: {}", id, status, e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 检查业态类型编码是否存在
     */
    @GetMapping("/check-code")
    @PreAuthorize("hasAuthority('base:businessType:list')")
    public Result<Boolean> checkTypeCodeExists(
            @RequestParam @NotBlank String typeCode,
            @RequestParam(required = false) Long excludeId) {
        try {
            boolean exists = businessTypeService.checkTypeCodeExists(typeCode, excludeId);
            // 返回 true 表示编码可用（不存在）
            return Result.success(!exists);
        } catch (Exception e) {
            log.error("检查业态类型编码是否存在失败, typeCode: {}", typeCode, e);
            return Result.error("检查业态类型编码失败");
        }
    }
}
