package com.mallmanagesystem.controller;

import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.dto.BatchFeeDTO;
import com.mallmanagesystem.dto.FeeImportResultDTO;
import com.mallmanagesystem.dto.ManualFeeDTO;
import com.mallmanagesystem.entity.ContractMonthlyFee;
import com.mallmanagesystem.service.IContractMonthlyFeeService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import javax.validation.Valid;
import javax.validation.constraints.NotNull;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

/**
 * 合同月度费用分解管理控制器
 *
 * @author system
 * @version 1.0.0
 * @since 2026-02-16
 */
@Slf4j
@RestController
@RequestMapping("/merchant/monthly-fee")
@RequiredArgsConstructor
@Validated
public class ContractMonthlyFeeController {

    private final IContractMonthlyFeeService monthlyFeeService;

    /**
     * 根据合同ID获取月度费用列表
     */
    @GetMapping("/contract/{contractId}")
    @PreAuthorize("hasAuthority('merchant:monthlyFee:list')")
    public Result<List<ContractMonthlyFee>> getByContractId(@PathVariable @NotNull Long contractId) {
        try {
            List<ContractMonthlyFee> list = monthlyFeeService.getByContractId(contractId);
            return Result.success(list);
        } catch (Exception e) {
            log.error("获取月度费用列表失败, contractId: {}", contractId, e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 根据合同ID和年月获取月度费用列表
     */
    @GetMapping("/contract/{contractId}/month/{yearMonth}")
    @PreAuthorize("hasAuthority('merchant:monthlyFee:query')")
    public Result<List<ContractMonthlyFee>> getByContractIdAndMonth(
            @PathVariable @NotNull Long contractId,
            @PathVariable @NotNull String yearMonth) {
        try {
            List<ContractMonthlyFee> list = monthlyFeeService.getByContractIdAndMonth(contractId, yearMonth);
            return Result.success(list);
        } catch (Exception e) {
            log.error("获取月度费用列表失败, contractId: {}, yearMonth: {}", contractId, yearMonth, e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 根据分段ID获取月度费用列表
     */
    @GetMapping("/period/{periodId}")
    @PreAuthorize("hasAuthority('merchant:monthlyFee:list')")
    public Result<List<ContractMonthlyFee>> getByPeriodId(@PathVariable @NotNull Long periodId) {
        try {
            List<ContractMonthlyFee> list = monthlyFeeService.getByPeriodId(periodId);
            return Result.success(list);
        } catch (Exception e) {
            log.error("获取分段月度费用列表失败, periodId: {}", periodId, e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 生成月度费用分解表
     */
    @PostMapping("/generate/{contractId}")
    @PreAuthorize("hasAuthority('merchant:monthlyFee:generate')")
    public Result<Void> generateMonthlyFee(@PathVariable @NotNull Long contractId) {
        try {
            boolean result = monthlyFeeService.generateMonthlyFee(contractId);
            if (result) {
                return Result.success();
            } else {
                return Result.error("生成月度费用分解表失败");
            }
        } catch (Exception e) {
            log.error("生成月度费用分解表失败, contractId: {}", contractId, e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 重新生成月度费用分解表（先删除旧数据再生成）
     */
    @PostMapping("/regenerate/{contractId}")
    @PreAuthorize("hasAuthority('merchant:monthlyFee:generate')")
    public Result<Void> regenerateMonthlyFee(@PathVariable @NotNull Long contractId) {
        try {
            boolean result = monthlyFeeService.generateMonthlyFee(contractId);
            if (result) {
                return Result.success();
            } else {
                return Result.error("重新生成月度费用分解表失败");
            }
        } catch (Exception e) {
            log.error("重新生成月度费用分解表失败, contractId: {}", contractId, e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 删除合同的月度费用分解表
     */
    @DeleteMapping("/contract/{contractId}")
    @PreAuthorize("hasAuthority('merchant:monthlyFee:delete')")
    public Result<Void> deleteByContractId(@PathVariable @NotNull Long contractId) {
        try {
            boolean result = monthlyFeeService.deleteByContractId(contractId);
            if (result) {
                return Result.success();
            } else {
                return Result.error("删除月度费用分解表失败");
            }
        } catch (Exception e) {
            log.error("删除月度费用分解表失败, contractId: {}", contractId, e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 获取月度费用汇总（按月份汇总）
     */
    @GetMapping("/summary/monthly/{contractId}")
    @PreAuthorize("hasAuthority('merchant:monthlyFee:query')")
    public Result<List<Map<String, Object>>> getMonthlySummary(@PathVariable @NotNull Long contractId) {
        try {
            List<Map<String, Object>> summary = monthlyFeeService.getMonthlySummary(contractId);
            return Result.success(summary);
        } catch (Exception e) {
            log.error("获取月度汇总失败, contractId: {}", contractId, e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 获取费用项目汇总（按费用项汇总）
     */
    @GetMapping("/summary/fee-item/{contractId}")
    @PreAuthorize("hasAuthority('merchant:monthlyFee:query')")
    public Result<List<Map<String, Object>>> getFeeItemSummary(@PathVariable @NotNull Long contractId) {
        try {
            List<Map<String, Object>> summary = monthlyFeeService.getFeeItemSummary(contractId);
            return Result.success(summary);
        } catch (Exception e) {
            log.error("获取费用项汇总失败, contractId: {}", contractId, e);
            return Result.error(e.getMessage());
        }
    }

    // ========== 手动费用录入相关API ==========

    /**
     * 手动录入费用
     */
    @PostMapping("/manual")
    @PreAuthorize("hasAuthority('merchant:monthlyFee:manual')")
    public Result<ContractMonthlyFee> addManualFee(@RequestBody @Valid ManualFeeDTO dto) {
        try {
            ContractMonthlyFee fee = monthlyFeeService.addManualFee(dto);
            return Result.success(fee);
        } catch (Exception e) {
            log.error("手动录入费用失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 批量录入费用
     */
    @PostMapping("/batch")
    @PreAuthorize("hasAuthority('merchant:monthlyFee:batch')")
    public Result<Map<String, Object>> batchAddFee(@RequestBody @Valid BatchFeeDTO dto) {
        try {
            Map<String, Object> result = monthlyFeeService.batchAddFee(dto);
            return Result.success(result);
        } catch (Exception e) {
            log.error("批量录入费用失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 删除手动录入的费用
     */
    @DeleteMapping("/manual/{feeId}")
    @PreAuthorize("hasAuthority('merchant:monthlyFee:delete')")
    public Result<Void> deleteManualFee(@PathVariable @NotNull Long feeId) {
        try {
            boolean result = monthlyFeeService.deleteManualFee(feeId);
            if (result) {
                return Result.success();
            } else {
                return Result.error("删除费用失败");
            }
        } catch (Exception e) {
            log.error("删除手动费用失败, feeId: {}", feeId, e);
            return Result.error(e.getMessage());
        }
    }

    // ========== Excel导入相关API ==========

    /**
     * 下载费用导入模板
     */
    @GetMapping("/template")
    @PreAuthorize("hasAuthority('merchant:monthlyFee:import')")
    public ResponseEntity<byte[]> downloadTemplate() {
        try {
            byte[] data = monthlyFeeService.downloadImportTemplate();
            String fileName = URLEncoder.encode("费用导入模板.xlsx", StandardCharsets.UTF_8.toString());
            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + fileName + "\"")
                    .contentType(MediaType.APPLICATION_OCTET_STREAM)
                    .body(data);
        } catch (Exception e) {
            log.error("下载模板失败", e);
            return ResponseEntity.internalServerError().build();
        }
    }

    /**
     * 校验导入数据
     */
    @PostMapping("/import/validate")
    @PreAuthorize("hasAuthority('merchant:monthlyFee:import')")
    public Result<FeeImportResultDTO> validateImport(@RequestParam("file") MultipartFile file) {
        try {
            FeeImportResultDTO result = monthlyFeeService.validateImportData(file);
            return Result.success(result);
        } catch (Exception e) {
            log.error("校验导入数据失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 确认导入
     */
    @PostMapping("/import/confirm")
    @PreAuthorize("hasAuthority('merchant:monthlyFee:import')")
    public Result<FeeImportResultDTO> confirmImport(
            @RequestParam("importId") String importId,
            @RequestParam(value = "generateBill", defaultValue = "false") boolean generateBill) {
        try {
            FeeImportResultDTO result = monthlyFeeService.confirmImportData(importId, generateBill);
            return Result.success(result);
        } catch (Exception e) {
            log.error("确认导入失败", e);
            return Result.error(e.getMessage());
        }
    }
}
