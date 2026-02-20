package com.mallmanagesystem.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.entity.MerchantRenovation;
import com.mallmanagesystem.service.IRenovationService;
import com.mallmanagesystem.util.SecurityUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import javax.validation.constraints.NotNull;
import java.util.Map;

/**
 * 装修管理Controller
 *
 * @author system
 * @since 2026-02-15
 */
@Slf4j
@RestController
@RequestMapping("/api/operation/renovation")
@RequiredArgsConstructor
@Validated
public class RenovationController {

    private final IRenovationService renovationService;

    /**
     * 分页查询装修记录
     */
    @GetMapping("/page")
    @PreAuthorize("hasAuthority('operation:renovation:list')")
    public Result<IPage<MerchantRenovation>> getPage(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "20") Integer pageSize,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Long shopId,
            @RequestParam(required = false) Long merchantId,
            @RequestParam(required = false) Long brandId,
            @RequestParam(required = false) String keyword) {
        try {
            Page<MerchantRenovation> page = new Page<>(pageNum, pageSize);
            MerchantRenovation query = new MerchantRenovation();
            query.setStatus(status);
            query.setShopId(shopId);
            query.setMerchantId(merchantId);
            query.setBrandId(brandId);

            IPage<MerchantRenovation> result = renovationService.selectPage(page, query, keyword);
            return Result.success(result);
        } catch (Exception e) {
            log.error("查询装修记录分页失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 获取装修记录详情
     */
    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('operation:renovation:query')")
    public Result<MerchantRenovation> getById(@PathVariable @NotNull Long id) {
        try {
            MerchantRenovation renovation = renovationService.getById(id);
            if (renovation == null) {
                return Result.error("装修记录不存在");
            }
            return Result.success(renovation);
        } catch (Exception e) {
            log.error("查询装修记录详情失败, id={}", id, e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 创建装修申请
     */
    @PostMapping("/create")
    @PreAuthorize("hasAuthority('operation:renovation:add')")
    public Result<Void> create(@RequestBody MerchantRenovation renovation) {
        try {
            renovationService.createRenovation(renovation);
            return Result.success();
        } catch (Exception e) {
            log.error("创建装修申请失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 更新装修记录
     */
    @PutMapping("/update")
    @PreAuthorize("hasAuthority('operation:renovation:edit')")
    public Result<Void> update(@RequestBody MerchantRenovation renovation) {
        try {
            if (renovation.getId() == null) {
                return Result.error("装修记录ID不能为空");
            }
            boolean result = renovationService.updateById(renovation);
            if (result) {
                return Result.success();
            } else {
                return Result.error("更新装修记录失败");
            }
        } catch (Exception e) {
            log.error("更新装修记录失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 许可装修
     */
    @PutMapping("/{id}/permit")
    @PreAuthorize("hasAuthority('operation:renovation:permit')")
    public Result<Void> permit(@PathVariable @NotNull Long id) {
        try {
            String permitBy = SecurityUtils.getCurrentUsername();
            renovationService.permit(id, permitBy);
            return Result.success();
        } catch (Exception e) {
            log.error("许可装修失败, id={}", id, e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 开始施工
     */
    @PutMapping("/{id}/start")
    @PreAuthorize("hasAuthority('operation:renovation:start')")
    public Result<Void> startWork(@PathVariable @NotNull Long id) {
        try {
            renovationService.startWork(id);
            return Result.success();
        } catch (Exception e) {
            log.error("开始施工失败, id={}", id, e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 完成施工
     */
    @PutMapping("/{id}/complete")
    @PreAuthorize("hasAuthority('operation:renovation:complete')")
    public Result<Void> completeWork(@PathVariable @NotNull Long id) {
        try {
            renovationService.completeWork(id);
            return Result.success();
        } catch (Exception e) {
            log.error("完成施工失败, id={}", id, e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 验收装修
     */
    @PutMapping("/{id}/accept")
    @PreAuthorize("hasAuthority('operation:renovation:accept')")
    public Result<Void> accept(
            @PathVariable @NotNull Long id,
            @RequestBody Map<String, String> body) {
        try {
            String acceptanceBy = SecurityUtils.getCurrentUsername();
            String result = body.get("result");
            String remark = body.get("remark");
            renovationService.accept(id, acceptanceBy, result, remark);
            return Result.success();
        } catch (Exception e) {
            log.error("验收装修失败, id={}", id, e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 删除装修记录
     */
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('operation:renovation:delete')")
    public Result<Void> delete(@PathVariable @NotNull Long id) {
        try {
            boolean result = renovationService.removeById(id);
            if (result) {
                return Result.success();
            } else {
                return Result.error("删除装修记录失败");
            }
        } catch (Exception e) {
            log.error("删除装修记录失败, id={}", id, e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 获取装修统计数据（按状态分组）
     */
    @GetMapping("/statistics")
    @PreAuthorize("hasAuthority('operation:renovation:list')")
    public Result<Map<String, Long>> getStatistics() {
        try {
            Map<String, Long> statistics = renovationService.getStatistics();
            return Result.success(statistics);
        } catch (Exception e) {
            log.error("查询装修统计数据失败", e);
            return Result.error(e.getMessage());
        }
    }
}
