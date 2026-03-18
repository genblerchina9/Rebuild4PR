package com.mallmanagesystem.controller;

import com.mallmanagesystem.annotation.Log;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.dto.BatchFeeDTO;
import com.mallmanagesystem.dto.FeeImportResultDTO;
import com.mallmanagesystem.dto.ManualFeeDTO;
import com.mallmanagesystem.entity.BaseFeeItem;
import com.mallmanagesystem.entity.ContractMonthlyFee;
import com.mallmanagesystem.entity.ContractPaymentPlan;
import com.mallmanagesystem.mapper.BaseFeeItemMapper;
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
import java.util.stream.Collectors;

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
    private final BaseFeeItemMapper baseFeeItemMapper;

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
     * 根据合同ID和期数获取月度费用列表
     */
    @GetMapping("/contract/{contractId}/period/{periodNum}")
    @PreAuthorize("hasAuthority('merchant:monthlyFee:query')")
    public Result<List<ContractMonthlyFee>> getByContractIdAndPeriodNum(
            @PathVariable @NotNull Long contractId,
            @PathVariable @NotNull Integer periodNum) {
        try {
            List<ContractMonthlyFee> list = monthlyFeeService.getByContractIdAndPeriodNum(contractId, periodNum);
            return Result.success(list);
        } catch (Exception e) {
            log.error("获取月度费用列表失败, contractId: {}, periodNum: {}", contractId, periodNum, e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 根据账单ID获取关联费用列表
     */
    @GetMapping("/bill/{billId}")
    @PreAuthorize("hasAuthority('merchant:monthlyFee:query')")
    public Result<List<ContractMonthlyFee>> getByBillId(@PathVariable @NotNull Long billId) {
        try {
            LambdaQueryWrapper<ContractMonthlyFee> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(ContractMonthlyFee::getPaymentPlanId, billId)
                    .eq(ContractMonthlyFee::getDeleted, 0)
                    .orderByAsc(ContractMonthlyFee::getYearMonth)
                    .orderByAsc(ContractMonthlyFee::getFeeItemName);
            List<ContractMonthlyFee> list = monthlyFeeService.list(wrapper);

            // 批量查询 BaseFeeItem，填充开票商品名称和税率
            if (!list.isEmpty()) {
                List<Long> feeItemIds = list.stream()
                        .filter(f -> f.getFeeItemId() != null)
                        .map(ContractMonthlyFee::getFeeItemId)
                        .distinct()
                        .collect(Collectors.toList());
                if (!feeItemIds.isEmpty()) {
                    List<BaseFeeItem> feeItems = baseFeeItemMapper.selectBatchIds(feeItemIds);
                    Map<Long, BaseFeeItem> feeItemMap = feeItems.stream()
                            .collect(Collectors.toMap(BaseFeeItem::getId, f -> f));
                    list.forEach(fee -> {
                        BaseFeeItem item = feeItemMap.get(fee.getFeeItemId());
                        if (item != null) {
                            fee.setInvoiceGoodsName(item.getInvoiceGoodsName());
                            fee.setTaxRate(item.getTaxRate());
                        }
                    });
                }
            }

            return Result.success(list);
        } catch (Exception e) {
            log.error("获取账单关联费用列表失败, billId: {}", billId, e);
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
    @Log(module = "月度费用", function = "生成费用分解", description = "生成月度费用分解表", businessType = Log.BusinessType.INSERT, operationType = "ADD")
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
    @Log(module = "月度费用", function = "重新生成费用分解", description = "重新生成月度费用分解表", businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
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
    @Log(module = "月度费用", function = "删除费用分解", description = "删除月度费用分解表", businessType = Log.BusinessType.DELETE, operationType = "DELETE")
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

    // ========== 费用录入页面API ==========

    /**
     * 手动费用分页查询（全局）
     */
    @GetMapping("/manual/page")
    @PreAuthorize("hasAuthority('merchant:monthlyFee:list')")
    public Result<Page<Map<String, Object>>> getManualFeePage(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "20") Integer size,
            @RequestParam(required = false) String contractNo,
            @RequestParam(required = false) String merchantName,
            @RequestParam(required = false) String yearMonth,
            @RequestParam(required = false) String feeSource,
            @RequestParam(required = false) String status) {
        try {
            Page<Map<String, Object>> pageParam = new Page<>(page, size);
            Page<Map<String, Object>> result = monthlyFeeService.getManualFeePage(
                    pageParam, contractNo, merchantName, yearMonth, feeSource, status);
            return Result.success(result);
        } catch (Exception e) {
            log.error("手动费用分页查询失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 审核确认费用（DRAFT → CONFIRMED）
     */
    @PostMapping("/confirm")
    @PreAuthorize("hasAuthority('merchant:monthlyFee:manual')")
    @Log(module = "费用录入", function = "审核确认费用", description = "审核确认费用", businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Integer> confirmFees(@RequestBody List<Long> feeIds) {
        try {
            int count = monthlyFeeService.confirmFees(feeIds);
            return Result.success(count);
        } catch (Exception e) {
            log.error("审核确认费用失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 退还费用
     */
    @PostMapping("/{id}/refund")
    @PreAuthorize("hasAuthority('merchant:monthlyFee:manual')")
    @Log(module = "费用录入", function = "退还费用", description = "退还费用", businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> refundFee(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        try {
            java.math.BigDecimal refundAmount = new java.math.BigDecimal(body.get("refundAmount").toString());
            String remark = body.get("remark") != null ? body.get("remark").toString() : "";
            boolean result = monthlyFeeService.refundFee(id, refundAmount, remark);
            return result ? Result.success() : Result.error("退还失败");
        } catch (Exception e) {
            log.error("退还费用失败, feeId: {}", id, e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 将选中费用关联到已有账单
     */
    @PostMapping("/link-to-bill")
    @PreAuthorize("hasAuthority('merchant:monthlyFee:manual')")
    @Log(module = "月度费用", function = "关联账单", description = "将费用关联到已有账单", businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> linkFeesToBill(@RequestBody Map<String, Object> body) {
        try {
            @SuppressWarnings("unchecked")
            List<?> rawIds = (List<?>) body.get("feeIds");
            List<Long> feeIds = rawIds.stream()
                    .map(id -> Long.valueOf(id.toString()))
                    .collect(java.util.stream.Collectors.toList());
            Long billId = Long.valueOf(body.get("billId").toString());
            monthlyFeeService.linkFeesToBill(feeIds, billId);
            return Result.success();
        } catch (Exception e) {
            log.error("关联费用到账单失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 从选中费用生成独立账单
     */
    @PostMapping("/generate-bill")
    @PreAuthorize("hasAuthority('merchant:monthlyFee:manual')")
    @Log(module = "月度费用", function = "生成账单", description = "从费用生成独立账单", businessType = Log.BusinessType.INSERT, operationType = "ADD")
    public Result<ContractPaymentPlan> generateBillFromFees(@RequestBody Map<String, Object> body) {
        try {
            @SuppressWarnings("unchecked")
            List<?> rawIds = (List<?>) body.get("feeIds");
            List<Long> feeIds = rawIds.stream()
                    .map(id -> Long.valueOf(id.toString()))
                    .collect(java.util.stream.Collectors.toList());
            ContractPaymentPlan plan = monthlyFeeService.generateBillFromFees(feeIds);
            return Result.success(plan);
        } catch (Exception e) {
            log.error("从费用生成账单失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 重算扣点租金
     */
    @PostMapping("/recalculate-commission")
    @PreAuthorize("hasAuthority('merchant:monthlyFee:generate')")
    @Log(module = "月度费用", function = "重算扣点租金", description = "重新计算扣点租金",
         businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Integer> recalculateCommission(
            @RequestParam @NotNull Long contractId,
            @RequestParam @NotNull String yearMonth) {
        try {
            int count = monthlyFeeService.recalculateCommissionFees(contractId, yearMonth);
            return Result.success(count);
        } catch (Exception e) {
            log.error("重算扣点租金失败, contractId: {}, yearMonth: {}", contractId, yearMonth, e);
            return Result.error(e.getMessage());
        }
    }

    // ========== 手动费用录入相关API ==========

    /**
     * 手动录入费用
     */
    @PostMapping("/manual")
    @PreAuthorize("hasAuthority('merchant:monthlyFee:manual')")
    @Log(module = "月度费用", function = "手动录入费用", description = "手动录入费用", businessType = Log.BusinessType.INSERT, operationType = "ADD")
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
    @Log(module = "月度费用", function = "批量录入费用", description = "批量录入费用", businessType = Log.BusinessType.IMPORT, operationType = "IMPORT")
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
    @Log(module = "月度费用", function = "删除手动费用", description = "删除手动录入的费用", businessType = Log.BusinessType.DELETE, operationType = "DELETE")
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
    @Log(module = "月度费用", function = "确认导入费用", description = "确认导入费用数据", businessType = Log.BusinessType.IMPORT, operationType = "IMPORT")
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
