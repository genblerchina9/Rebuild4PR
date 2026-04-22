package com.mallmanagesystem.controller;

import com.mallmanagesystem.annotation.Log;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.dto.SalesImportResultDTO;
import com.mallmanagesystem.dto.SalesReportSubmitDTO;
import com.mallmanagesystem.entity.MerchantSalesItem;
import com.mallmanagesystem.entity.MerchantSalesPayment;
import com.mallmanagesystem.entity.MerchantSalesReport;
import com.mallmanagesystem.entity.MerchantProduct;
import com.mallmanagesystem.entity.SysPayInstrument;
import com.mallmanagesystem.mapper.MerchantSalesItemMapper;
import com.mallmanagesystem.mapper.MerchantSalesPaymentMapper;
import com.mallmanagesystem.service.ISalesReportService;
import com.mallmanagesystem.util.SecurityUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import javax.validation.constraints.NotNull;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

/**
 * 销售数据上报Controller
 *
 * @author system
 * @since 2026-02-27
 */
@Slf4j
@RestController
@RequestMapping("/operation/sales-report")
@RequiredArgsConstructor
@Validated
public class SalesReportController {

    private final ISalesReportService salesReportService;
    private final MerchantSalesItemMapper salesItemMapper;
    private final MerchantSalesPaymentMapper salesPaymentMapper;

    /**
     * 分页查询销售上报记录
     */
    @GetMapping("/page")
    @PreAuthorize("hasAuthority('operation:sales:list')")
    public Result<IPage<MerchantSalesReport>> getPage(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "20") Integer pageSize,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String reportMonth,
            @RequestParam(required = false) Long shopId,
            @RequestParam(required = false) Long merchantId,
            @RequestParam(required = false) String reportType,
            @RequestParam(required = false) String businessType,
            @RequestParam(required = false) String keyword) {
        try {
            Page<MerchantSalesReport> page = new Page<>(pageNum, pageSize);
            MerchantSalesReport query = new MerchantSalesReport();
            query.setStatus(status);
            query.setReportMonth(reportMonth);
            query.setShopId(shopId);
            query.setMerchantId(merchantId);
            query.setReportType(reportType);
            query.setBusinessType(businessType);

            IPage<MerchantSalesReport> result = salesReportService.selectPage(page, query, keyword);
            return Result.success(result);
        } catch (Exception e) {
            log.error("查询销售上报记录分页失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 提交销售上报（V2统一接口：简化/完整模式）
     */
    @PostMapping("/submit")
    @PreAuthorize("hasAuthority('operation:sales:add')")
    @Log(module = "销售录入", function = "提交销售", description = "提交销售数据", businessType = Log.BusinessType.INSERT, operationType = "ADD")
    public Result<Void> submit(@RequestBody SalesReportSubmitDTO dto) {
        try {
            String username = SecurityUtils.getCurrentUsername();
            salesReportService.submitReportV2(dto, username);
            return Result.success();
        } catch (Exception e) {
            log.error("提交销售数据失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 修改销售上报（V2统一接口）
     */
    @PutMapping("/update")
    @PreAuthorize("hasAuthority('operation:sales:edit')")
    @Log(module = "销售录入", function = "修改销售", description = "修改销售数据", businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> update(@RequestBody SalesReportSubmitDTO dto) {
        try {
            salesReportService.updateReportV2(dto);
            return Result.success();
        } catch (Exception e) {
            log.error("修改销售数据失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 撤回销售上报
     */
    @PutMapping("/{id}/withdraw")
    @PreAuthorize("hasAuthority('operation:sales:edit')")
    @Log(module = "销售上报", function = "撤回上报", description = "撤回销售上报", businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> withdraw(@PathVariable @NotNull Long id) {
        try {
            salesReportService.withdrawReport(id);
            return Result.success();
        } catch (Exception e) {
            log.error("撤回销售上报失败, id={}", id, e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 审核通过
     */
    @PutMapping("/{id}/approve")
    @PreAuthorize("hasAuthority('operation:sales:audit')")
    @Log(module = "销售上报", function = "审核通过", description = "审核通过销售上报", businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> approve(@PathVariable @NotNull Long id) {
        try {
            String reviewer = SecurityUtils.getCurrentUsername();
            salesReportService.approveReport(id, reviewer);
            return Result.success();
        } catch (Exception e) {
            log.error("审核通过失败, id={}", id, e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 审核驳回
     */
    @PutMapping("/{id}/reject")
    @PreAuthorize("hasAuthority('operation:sales:audit')")
    @Log(module = "销售上报", function = "审核驳回", description = "审核驳回销售上报", businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> reject(
            @PathVariable @NotNull Long id,
            @RequestBody Map<String, String> body) {
        try {
            String reviewer = SecurityUtils.getCurrentUsername();
            String rejectReason = body.get("rejectReason");
            salesReportService.rejectReport(id, reviewer, rejectReason);
            return Result.success();
        } catch (Exception e) {
            log.error("审核驳回失败, id={}", id, e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 批量审核通过
     */
    @SuppressWarnings("unchecked")
    @PutMapping("/batch-approve")
    @PreAuthorize("hasAuthority('operation:sales:audit')")
    @Log(module = "销售上报", function = "批量审核通过", description = "批量审核通过销售上报", businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> batchApprove(@RequestBody Map<String, Object> body) {
        try {
            String reviewer = SecurityUtils.getCurrentUsername();
            List<Long> ids = (List<Long>) body.get("ids");
            salesReportService.batchApprove(ids, reviewer);
            return Result.success();
        } catch (Exception e) {
            log.error("批量审核通过失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 获取销售上报统计数据
     */
    @GetMapping("/statistics")
    @PreAuthorize("hasAuthority('operation:sales:list')")
    public Result<Map<String, Long>> getStatistics(
            @RequestParam(required = false) String reportMonth) {
        try {
            Map<String, Long> statistics = salesReportService.getStatistics(reportMonth);
            return Result.success(statistics);
        } catch (Exception e) {
            log.error("查询销售上报统计数据失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 下载导入模板
     */
    @GetMapping("/template")
    @PreAuthorize("hasAuthority('operation:sales:import')")
    public ResponseEntity<byte[]> downloadTemplate() {
        try {
            byte[] data = salesReportService.generateImportTemplate();
            String filename = URLEncoder.encode("销售上报导入模板.xlsx", StandardCharsets.UTF_8.name());
            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                    .contentType(MediaType.APPLICATION_OCTET_STREAM)
                    .body(data);
        } catch (Exception e) {
            log.error("下载导入模板失败", e);
            return ResponseEntity.internalServerError().build();
        }
    }

    /**
     * 校验导入数据
     */
    @PostMapping("/import/validate")
    @PreAuthorize("hasAuthority('operation:sales:import')")
    public Result<SalesImportResultDTO> validateImport(@RequestParam("file") MultipartFile file) {
        try {
            if (file.isEmpty()) {
                return Result.error("请选择要上传的文件");
            }
            String filename = file.getOriginalFilename();
            if (filename == null || (!filename.endsWith(".xlsx") && !filename.endsWith(".xls"))) {
                return Result.error("仅支持.xlsx或.xls格式的文件");
            }
            SalesImportResultDTO result = salesReportService.validateImportData(file);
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
    @PreAuthorize("hasAuthority('operation:sales:import')")
    @Log(module = "销售录入", function = "确认导入", description = "确认导入销售数据", businessType = Log.BusinessType.IMPORT, operationType = "IMPORT")
    public Result<SalesImportResultDTO> confirmImport(@RequestBody Map<String, String> body) {
        try {
            String importId = body.get("importId");
            if (importId == null || importId.isEmpty()) {
                return Result.error("导入ID不能为空");
            }
            SalesImportResultDTO result = salesReportService.confirmImportData(importId);
            return Result.success(result);
        } catch (Exception e) {
            log.error("确认导入失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 获取合同关联的商品列表
     */
    @GetMapping("/contract-products/{contractId}")
    @PreAuthorize("hasAuthority('operation:sales:list')")
    public Result<List<MerchantProduct>> getContractProducts(@PathVariable @NotNull Long contractId) {
        try {
            List<MerchantProduct> products = salesReportService.getProductsByContractId(contractId);
            return Result.success(products);
        } catch (Exception e) {
            log.error("查询合同关联商品失败, contractId={}", contractId, e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 获取启用的支付方式列表
     */
    @GetMapping("/payment-methods")
    @PreAuthorize("hasAuthority('operation:sales:list')")
    public Result<List<SysPayInstrument>> getPaymentMethods() {
        try {
            List<SysPayInstrument> methods = salesReportService.getActivePaymentMethods();
            return Result.success(methods);
        } catch (Exception e) {
            log.error("查询支付方式失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 获取销售上报记录详情（含商品明细+支付明细）
     * 注意：此方法必须放在所有具体路径之后，避免 /payment-methods 等被 /{id} 匹配
     */
    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('operation:sales:query')")
    public Result<MerchantSalesReport> getById(@PathVariable @NotNull Long id) {
        try {
            MerchantSalesReport report = salesReportService.getReportDetail(id);
            if (report == null) {
                return Result.error("上报记录不存在");
            }
            // 补充 items + payments
            List<MerchantSalesItem> items = salesItemMapper.selectList(
                new LambdaQueryWrapper<MerchantSalesItem>()
                    .eq(MerchantSalesItem::getReportId, id)
                    .orderByAsc(MerchantSalesItem::getRowNo));
            List<MerchantSalesPayment> payments = salesPaymentMapper.selectList(
                new LambdaQueryWrapper<MerchantSalesPayment>()
                    .eq(MerchantSalesPayment::getReportId, id));
            report.setItems(items);
            report.setPayments(payments);
            return Result.success(report);
        } catch (Exception e) {
            log.error("查询销售上报记录详情失败, id={}", id, e);
            return Result.error(e.getMessage());
        }
    }
}
