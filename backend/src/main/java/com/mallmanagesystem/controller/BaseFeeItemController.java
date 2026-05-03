package com.mallmanagesystem.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.entity.BaseFeeItem;
import com.mallmanagesystem.entity.BaseFeeItemCompany;
import com.mallmanagesystem.service.IBaseFeeItemCompanyService;
import com.mallmanagesystem.service.IBaseFeeItemService;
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
 * 费用项目管理控制器
 *
 * @author system
 * @version 1.0.0
 * @since 2026-02-16
 */
@Slf4j
@RestController
@RequestMapping("/base/fee-item")
@RequiredArgsConstructor
@Validated
public class BaseFeeItemController {

    private final IBaseFeeItemService feeItemService;
    private final IBaseFeeItemCompanyService feeItemCompanyService;

    /**
     * 分页查询费用项目
     */
    @GetMapping("/page")
    @PreAuthorize("hasAuthority('base:feeItem:list')")
    public Result<Page<BaseFeeItem>> getFeeItemPage(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize,
            @RequestParam(required = false) String itemCategory,
            @RequestParam(required = false) String calcType,
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) String keyword) {
        try {
            Page<BaseFeeItem> page = new Page<>(pageNum, pageSize);
            Page<BaseFeeItem> result = feeItemService.getFeeItemPage(page, itemCategory, calcType, status, keyword);
            return Result.success(result);
        } catch (Exception e) {
            log.error("分页查询费用项目失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 获取所有启用的费用项目列表
     */
    @GetMapping("/list")
    public Result<List<BaseFeeItem>> getActiveFeeItems() {
        try {
            List<BaseFeeItem> list = feeItemService.getActiveFeeItems();
            return Result.success(list);
        } catch (Exception e) {
            log.error("获取费用项目列表失败", e);
            return Result.error("获取费用项目列表失败");
        }
    }

    /**
     * 获取自动创建的费用项目列表
     */
    @GetMapping("/auto-create")
    public Result<List<BaseFeeItem>> getAutoCreateFeeItems() {
        try {
            List<BaseFeeItem> list = feeItemService.getAutoCreateFeeItems();
            return Result.success(list);
        } catch (Exception e) {
            log.error("获取自动创建的费用项目列表失败", e);
            return Result.error("获取费用项目列表失败");
        }
    }

    /**
     * 根据类别获取费用项目
     */
    @GetMapping("/category/{itemCategory}")
    @PreAuthorize("hasAuthority('base:feeItem:list')")
    public Result<List<BaseFeeItem>> getFeeItemsByCategory(@PathVariable String itemCategory) {
        try {
            List<BaseFeeItem> list = feeItemService.getFeeItemsByCategory(itemCategory);
            return Result.success(list);
        } catch (Exception e) {
            log.error("根据类别获取费用项目失败, itemCategory: {}", itemCategory, e);
            return Result.error("获取费用项目列表失败");
        }
    }

    /**
     * 根据ID获取费用项目详情
     */
    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('base:feeItem:query')")
    public Result<BaseFeeItem> getFeeItemById(@PathVariable @NotNull Long id) {
        try {
            BaseFeeItem feeItem = feeItemService.getFeeItemById(id);
            return Result.success(feeItem);
        } catch (Exception e) {
            log.error("根据ID获取费用项目详情失败, id: {}", id, e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 创建费用项目
     */
    @PostMapping("/create")
    @PreAuthorize("hasAuthority('base:feeItem:add')")
    public Result<Void> createFeeItem(@Valid @RequestBody BaseFeeItem feeItem) {
        try {
            boolean result = feeItemService.createFeeItem(feeItem);
            if (result) {
                return Result.success();
            } else {
                return Result.error("创建费用项目失败");
            }
        } catch (Exception e) {
            log.error("创建费用项目失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 更新费用项目
     */
    @PutMapping("/update")
    @PreAuthorize("hasAuthority('base:feeItem:edit')")
    public Result<Void> updateFeeItem(@Valid @RequestBody BaseFeeItem feeItem) {
        try {
            boolean result = feeItemService.updateFeeItem(feeItem);
            if (result) {
                return Result.success();
            } else {
                return Result.error("更新费用项目失败");
            }
        } catch (Exception e) {
            log.error("更新费用项目失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 删除费用项目
     */
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('base:feeItem:delete')")
    public Result<Void> deleteFeeItem(@PathVariable @NotNull Long id) {
        try {
            boolean result = feeItemService.deleteFeeItem(id);
            if (result) {
                return Result.success();
            } else {
                return Result.error("删除费用项目失败");
            }
        } catch (Exception e) {
            log.error("删除费用项目失败, id: {}", id, e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 批量删除费用项目
     */
    @DeleteMapping("/batch")
    @PreAuthorize("hasAuthority('base:feeItem:delete')")
    public Result<Void> deleteFeeItems(@RequestBody List<Long> ids) {
        try {
            boolean result = feeItemService.deleteFeeItems(ids);
            if (result) {
                return Result.success();
            } else {
                return Result.error("批量删除费用项目失败");
            }
        } catch (Exception e) {
            log.error("批量删除费用项目失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 更新费用项目状态
     */
    @PutMapping("/{id}/status/{status}")
    @PreAuthorize("hasAuthority('base:feeItem:edit')")
    public Result<Void> updateFeeItemStatus(
            @PathVariable @NotNull Long id,
            @PathVariable @NotNull Integer status) {
        try {
            boolean result = feeItemService.updateFeeItemStatus(id, status);
            if (result) {
                return Result.success();
            } else {
                return Result.error("更新费用项目状态失败");
            }
        } catch (Exception e) {
            log.error("更新费用项目状态失败, id: {}, status: {}", id, status, e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 检查费用编码是否存在
     */
    @GetMapping("/check-code")
    @PreAuthorize("hasAuthority('base:feeItem:list')")
    public Result<Boolean> checkItemCodeExists(
            @RequestParam @NotBlank String itemCode,
            @RequestParam(required = false) Long excludeId) {
        try {
            boolean exists = feeItemService.checkItemCodeExists(itemCode, excludeId);
            // 返回 true 表示编码可用（不存在）
            return Result.success(!exists);
        } catch (Exception e) {
            log.error("检查费用编码是否存在失败, itemCode: {}", itemCode, e);
            return Result.error("检查费用编码失败");
        }
    }

    /**
     * 获取指定组织下所有费用项的默认收费主体绑定
     */
    @GetMapping("/default-company")
    @PreAuthorize("hasAuthority('base:feeItem:list')")
    public Result<java.util.Map<Long, Long>> getDefaultCompanyMap(@RequestParam Long orgId) {
        try {
            return Result.success(feeItemCompanyService.getDefaultCompanyMap(orgId));
        } catch (Exception e) {
            log.error("获取费用项默认收费主体失败, orgId: {}", orgId, e);
            return Result.error("获取默认收费主体失败");
        }
    }

    /**
     * 获取指定费用项在各组织下的默认收费主体绑定
     */
    @GetMapping("/{feeItemId}/company-bindings")
    @PreAuthorize("hasAuthority('base:feeItem:list')")
    public Result<List<BaseFeeItemCompany>> getFeeItemCompanyBindings(@PathVariable Long feeItemId) {
        try {
            return Result.success(feeItemCompanyService.getByFeeItemId(feeItemId));
        } catch (Exception e) {
            log.error("获取费用项收费主体绑定失败, feeItemId: {}", feeItemId, e);
            return Result.error("获取绑定失败");
        }
    }

    /**
     * 保存单个费用项跨组织的收费主体绑定
     */
    @PostMapping("/{feeItemId}/company-bindings")
    @PreAuthorize("hasAuthority('base:feeItem:edit')")
    public Result<Void> saveFeeItemCompanyBindings(@PathVariable Long feeItemId,
                                                    @RequestBody List<BaseFeeItemCompany> bindings) {
        try {
            feeItemCompanyService.saveByFeeItemId(feeItemId, bindings);
            return Result.success();
        } catch (Exception e) {
            log.error("保存费用项收费主体绑定失败, feeItemId: {}", feeItemId, e);
            return Result.error("保存绑定失败");
        }
    }

    /**
     * 批量保存费用项-收费主体默认绑定（按组织）
     */
    @PostMapping("/default-company/batch")
    @PreAuthorize("hasAuthority('base:feeItem:edit')")
    public Result<Void> batchSaveDefaultCompany(@RequestParam Long orgId,
                                                 @RequestBody List<BaseFeeItemCompany> bindings) {
        try {
            feeItemCompanyService.batchSave(orgId, bindings);
            return Result.success();
        } catch (Exception e) {
            log.error("保存费用项默认收费主体失败, orgId: {}", orgId, e);
            return Result.error("保存默认收费主体失败");
        }
    }
}
