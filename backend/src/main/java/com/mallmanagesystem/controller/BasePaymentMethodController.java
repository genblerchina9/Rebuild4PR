package com.mallmanagesystem.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.entity.BasePaymentMethod;
import com.mallmanagesystem.service.IBasePaymentMethodService;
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
 * 付款方式管理控制器
 *
 * @author system
 * @version 1.0.0
 * @since 2026-02-16
 */
@Slf4j
@RestController
@RequestMapping("/base/payment-method")
@RequiredArgsConstructor
@Validated
public class BasePaymentMethodController {

    private final IBasePaymentMethodService paymentMethodService;

    /**
     * 分页查询付款方式
     */
    @GetMapping("/page")
    @PreAuthorize("hasAuthority('base:paymentMethod:list')")
    public Result<Page<BasePaymentMethod>> getPaymentMethodPage(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize,
            @RequestParam(required = false) String cycleType,
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) String keyword) {
        try {
            Page<BasePaymentMethod> page = new Page<>(pageNum, pageSize);
            Page<BasePaymentMethod> result = paymentMethodService.getPaymentMethodPage(page, cycleType, status, keyword);
            return Result.success(result);
        } catch (Exception e) {
            log.error("分页查询付款方式失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 获取所有启用的付款方式列表
     */
    @GetMapping("/list")
    public Result<List<BasePaymentMethod>> getActivePaymentMethods() {
        try {
            List<BasePaymentMethod> list = paymentMethodService.getActivePaymentMethods();
            return Result.success(list);
        } catch (Exception e) {
            log.error("获取付款方式列表失败", e);
            return Result.error("获取付款方式列表失败");
        }
    }

    /**
     * 根据周期类型获取付款方式
     */
    @GetMapping("/cycle-type/{cycleType}")
    @PreAuthorize("hasAuthority('base:paymentMethod:list')")
    public Result<List<BasePaymentMethod>> getPaymentMethodsByCycleType(@PathVariable String cycleType) {
        try {
            List<BasePaymentMethod> list = paymentMethodService.getPaymentMethodsByCycleType(cycleType);
            return Result.success(list);
        } catch (Exception e) {
            log.error("根据周期类型获取付款方式失败, cycleType: {}", cycleType, e);
            return Result.error("获取付款方式列表失败");
        }
    }

    /**
     * 根据ID获取付款方式详情
     */
    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('base:paymentMethod:query')")
    public Result<BasePaymentMethod> getPaymentMethodById(@PathVariable @NotNull Long id) {
        try {
            BasePaymentMethod paymentMethod = paymentMethodService.getPaymentMethodById(id);
            return Result.success(paymentMethod);
        } catch (Exception e) {
            log.error("根据ID获取付款方式详情失败, id: {}", id, e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 创建付款方式
     */
    @PostMapping("/create")
    @PreAuthorize("hasAuthority('base:paymentMethod:add')")
    public Result<Void> createPaymentMethod(@Valid @RequestBody BasePaymentMethod paymentMethod) {
        try {
            boolean result = paymentMethodService.createPaymentMethod(paymentMethod);
            if (result) {
                return Result.success();
            } else {
                return Result.error("创建付款方式失败");
            }
        } catch (Exception e) {
            log.error("创建付款方式失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 更新付款方式
     */
    @PutMapping("/update")
    @PreAuthorize("hasAuthority('base:paymentMethod:edit')")
    public Result<Void> updatePaymentMethod(@Valid @RequestBody BasePaymentMethod paymentMethod) {
        try {
            boolean result = paymentMethodService.updatePaymentMethod(paymentMethod);
            if (result) {
                return Result.success();
            } else {
                return Result.error("更新付款方式失败");
            }
        } catch (Exception e) {
            log.error("更新付款方式失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 删除付款方式
     */
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('base:paymentMethod:delete')")
    public Result<Void> deletePaymentMethod(@PathVariable @NotNull Long id) {
        try {
            boolean result = paymentMethodService.deletePaymentMethod(id);
            if (result) {
                return Result.success();
            } else {
                return Result.error("删除付款方式失败");
            }
        } catch (Exception e) {
            log.error("删除付款方式失败, id: {}", id, e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 批量删除付款方式
     */
    @DeleteMapping("/batch")
    @PreAuthorize("hasAuthority('base:paymentMethod:delete')")
    public Result<Void> deletePaymentMethods(@RequestBody List<Long> ids) {
        try {
            boolean result = paymentMethodService.deletePaymentMethods(ids);
            if (result) {
                return Result.success();
            } else {
                return Result.error("批量删除付款方式失败");
            }
        } catch (Exception e) {
            log.error("批量删除付款方式失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 更新付款方式状态
     */
    @PutMapping("/{id}/status/{status}")
    @PreAuthorize("hasAuthority('base:paymentMethod:edit')")
    public Result<Void> updatePaymentMethodStatus(
            @PathVariable @NotNull Long id,
            @PathVariable @NotNull Integer status) {
        try {
            boolean result = paymentMethodService.updatePaymentMethodStatus(id, status);
            if (result) {
                return Result.success();
            } else {
                return Result.error("更新付款方式状态失败");
            }
        } catch (Exception e) {
            log.error("更新付款方式状态失败, id: {}, status: {}", id, status, e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 检查编码是否存在
     */
    @GetMapping("/check-code")
    @PreAuthorize("hasAuthority('base:paymentMethod:list')")
    public Result<Boolean> checkMethodCodeExists(
            @RequestParam @NotBlank String methodCode,
            @RequestParam(required = false) Long excludeId) {
        try {
            boolean exists = paymentMethodService.checkMethodCodeExists(methodCode, excludeId);
            // 返回 true 表示编码可用（不存在）
            return Result.success(!exists);
        } catch (Exception e) {
            log.error("检查付款方式编码是否存在失败, methodCode: {}", methodCode, e);
            return Result.error("检查编码失败");
        }
    }
}
