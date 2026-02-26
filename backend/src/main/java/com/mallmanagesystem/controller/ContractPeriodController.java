package com.mallmanagesystem.controller;

import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.entity.ContractPeriod;
import com.mallmanagesystem.entity.ContractPeriodCommission;
import com.mallmanagesystem.service.IContractPeriodService;
import com.mallmanagesystem.service.IContractPeriodCommissionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import javax.validation.constraints.NotNull;
import java.time.LocalDate;
import java.util.List;

/**
 * 合同分段管理控制器
 *
 * @author system
 * @version 1.0.0
 * @since 2026-02-16
 */
@Slf4j
@RestController
@RequestMapping("/merchant/contract-period")
@RequiredArgsConstructor
@Validated
public class ContractPeriodController {

    private final IContractPeriodService periodService;
    private final IContractPeriodCommissionService commissionService;

    /**
     * 根据合同ID获取分段列表
     */
    @GetMapping("/contract/{contractId}")
    @PreAuthorize("hasAuthority('merchant:contractPeriod:list')")
    public Result<List<ContractPeriod>> getPeriodsByContractId(@PathVariable @NotNull Long contractId) {
        try {
            List<ContractPeriod> periods = periodService.getPeriodsByContractId(contractId);
            return Result.success(periods);
        } catch (Exception e) {
            log.error("获取合同分段列表失败, contractId: {}", contractId, e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 根据ID获取分段详情
     */
    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('merchant:contractPeriod:query')")
    public Result<ContractPeriod> getPeriodById(@PathVariable @NotNull Long id) {
        try {
            ContractPeriod period = periodService.getPeriodById(id);
            return Result.success(period);
        } catch (Exception e) {
            log.error("获取分段详情失败, id: {}", id, e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 批量保存分段配置
     */
    @PostMapping("/batch-save/{contractId}")
    @PreAuthorize("hasAuthority('merchant:contractPeriod:edit')")
    public Result<Void> batchSavePeriods(
            @PathVariable @NotNull Long contractId,
            @RequestBody List<ContractPeriod> periods) {
        try {
            boolean result = periodService.batchSavePeriods(contractId, periods);
            if (result) {
                return Result.success();
            } else {
                return Result.error("批量保存分段配置失败");
            }
        } catch (Exception e) {
            log.error("批量保存分段配置失败, contractId: {}", contractId, e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 创建分段
     */
    @PostMapping("/create")
    @PreAuthorize("hasAuthority('merchant:contractPeriod:add')")
    public Result<Void> createPeriod(@RequestBody ContractPeriod period) {
        try {
            boolean result = periodService.createPeriod(period);
            if (result) {
                return Result.success();
            } else {
                return Result.error("创建分段失败");
            }
        } catch (Exception e) {
            log.error("创建分段失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 更新分段
     */
    @PutMapping("/update")
    @PreAuthorize("hasAuthority('merchant:contractPeriod:edit')")
    public Result<Void> updatePeriod(@RequestBody ContractPeriod period) {
        try {
            boolean result = periodService.updatePeriod(period);
            if (result) {
                return Result.success();
            } else {
                return Result.error("更新分段失败");
            }
        } catch (Exception e) {
            log.error("更新分段失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 删除分段
     */
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('merchant:contractPeriod:delete')")
    public Result<Void> deletePeriod(@PathVariable @NotNull Long id) {
        try {
            boolean result = periodService.deletePeriod(id);
            if (result) {
                return Result.success();
            } else {
                return Result.error("删除分段失败");
            }
        } catch (Exception e) {
            log.error("删除分段失败, id: {}", id, e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 删除合同所有分段
     */
    @DeleteMapping("/contract/{contractId}")
    @PreAuthorize("hasAuthority('merchant:contractPeriod:delete')")
    public Result<Void> deleteByContractId(@PathVariable @NotNull Long contractId) {
        try {
            boolean result = periodService.deleteByContractId(contractId);
            if (result) {
                return Result.success();
            } else {
                return Result.error("删除分段失败");
            }
        } catch (Exception e) {
            log.error("删除合同所有分段失败, contractId: {}", contractId, e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 自动分段（按自然年）
     */
    @PostMapping("/auto-split/natural-year")
    @PreAuthorize("hasAuthority('merchant:contractPeriod:add')")
    public Result<List<ContractPeriod>> autoSplitByNaturalYear(
            @RequestParam(required = false) Long contractId,
            @RequestParam @NotNull @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate startDate,
            @RequestParam @NotNull @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate endDate) {
        try {
            List<ContractPeriod> periods = periodService.autoSplitByNaturalYear(contractId, startDate, endDate);
            return Result.success(periods);
        } catch (Exception e) {
            log.error("自动分段（按自然年）失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 自动分段（按合同年）
     */
    @PostMapping("/auto-split/contract-year")
    @PreAuthorize("hasAuthority('merchant:contractPeriod:add')")
    public Result<List<ContractPeriod>> autoSplitByContractYear(
            @RequestParam(required = false) Long contractId,
            @RequestParam @NotNull @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate startDate,
            @RequestParam @NotNull @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate endDate) {
        try {
            List<ContractPeriod> periods = periodService.autoSplitByContractYear(contractId, startDate, endDate);
            return Result.success(periods);
        } catch (Exception e) {
            log.error("自动分段（按合同年）失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 获取分段阶梯扣率列表
     */
    @GetMapping("/{periodId}/commission-tiers")
    @PreAuthorize("hasAuthority('merchant:contractPeriod:query')")
    public Result<List<ContractPeriodCommission>> getCommissionTiers(@PathVariable @NotNull Long periodId) {
        try {
            List<ContractPeriodCommission> tiers = commissionService.getByPeriodId(periodId);
            return Result.success(tiers);
        } catch (Exception e) {
            log.error("获取阶梯扣率列表失败, periodId: {}", periodId, e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 保存分段阶梯扣率
     */
    @PostMapping("/{periodId}/commission-tiers")
    @PreAuthorize("hasAuthority('merchant:contractPeriod:edit')")
    public Result<Void> saveCommissionTiers(
            @PathVariable @NotNull Long periodId,
            @RequestBody List<ContractPeriodCommission> tiers) {
        try {
            boolean result = commissionService.batchSave(periodId, tiers);
            if (result) {
                return Result.success();
            } else {
                return Result.error("保存阶梯扣率失败");
            }
        } catch (Exception e) {
            log.error("保存阶梯扣率失败, periodId: {}", periodId, e);
            return Result.error(e.getMessage());
        }
    }
}
