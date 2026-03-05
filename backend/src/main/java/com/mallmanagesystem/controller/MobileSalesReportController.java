package com.mallmanagesystem.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.entity.MerchantContract;
import com.mallmanagesystem.entity.MerchantSalesReport;
import com.mallmanagesystem.service.IMerchantAccountService;
import com.mallmanagesystem.service.IMerchantContractService;
import com.mallmanagesystem.service.ISalesReportService;
import com.mallmanagesystem.util.SecurityUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

/**
 * 小程序销售填报API（商户侧）
 *
 * <p>商户通过小程序提交每日销售数据、查看历史记录、修改/撤回待审核记录</p>
 */
@Slf4j
@RestController
@RequestMapping("/mobile/sales")
@RequiredArgsConstructor
public class MobileSalesReportController {

    private final ISalesReportService salesReportService;
    private final IMerchantAccountService merchantAccountService;
    private final IMerchantContractService merchantContractService;

    /**
     * 商户的销售填报历史
     */
    @GetMapping("/my-list")
    public Result<Map<String, Object>> myList(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String reportMonth) {
        try {
            Long userId = SecurityUtils.getCurrentUserId();
            Long merchantId = merchantAccountService.getMerchantIdByUserId(userId);
            if (merchantId == null) {
                Map<String, Object> empty = new HashMap<String, Object>();
                empty.put("records", Collections.emptyList());
                empty.put("total", 0);
                return Result.success(empty);
            }

            LambdaQueryWrapper<MerchantSalesReport> query = new LambdaQueryWrapper<>();
            query.eq(MerchantSalesReport::getMerchantId, merchantId)
                    .eq(MerchantSalesReport::getDeleted, 0);
            if (status != null && !status.isEmpty()) {
                query.eq(MerchantSalesReport::getStatus, status);
            }
            if (reportMonth != null && !reportMonth.isEmpty()) {
                query.eq(MerchantSalesReport::getReportMonth, reportMonth);
            }
            query.orderByDesc(MerchantSalesReport::getCreateTime);

            // 手动分页
            long total = salesReportService.count(query);
            long offset = (long) (page - 1) * size;
            query.last("LIMIT " + offset + ", " + size);
            List<MerchantSalesReport> records = salesReportService.list(query);

            Map<String, Object> result = new HashMap<String, Object>();
            result.put("records", records);
            result.put("total", total);
            return Result.success(result);
        } catch (Exception e) {
            log.error("查询商户销售填报列表失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 提交每日销售数据
     */
    @PostMapping("/submit")
    public Result<Void> submit(@RequestBody Map<String, Object> body) {
        try {
            Long userId = SecurityUtils.getCurrentUserId();
            Long merchantId = merchantAccountService.getMerchantIdByUserId(userId);
            if (merchantId == null) {
                return Result.error("未关联商户，无法提交销售数据");
            }

            String reportDate = (String) body.get("reportDate");
            if (reportDate == null || reportDate.isEmpty()) {
                return Result.error("上报日期不能为空");
            }

            Object salesAmountObj = body.get("salesAmount");
            if (salesAmountObj == null) {
                return Result.error("销售金额不能为空");
            }
            BigDecimal salesAmount = new BigDecimal(salesAmountObj.toString());

            // 检查当日是否已填报
            long existCount = salesReportService.count(new LambdaQueryWrapper<MerchantSalesReport>()
                    .eq(MerchantSalesReport::getMerchantId, merchantId)
                    .eq(MerchantSalesReport::getReportDate, reportDate)
                    .in(MerchantSalesReport::getStatus, Arrays.asList("PENDING", "APPROVED"))
                    .eq(MerchantSalesReport::getDeleted, 0));
            if (existCount > 0) {
                return Result.error("该日期已提交销售数据");
            }

            // 查找商户的活跃合同
            List<MerchantContract> contracts = merchantContractService.getActiveContractsByMerchantId(merchantId);
            if (contracts.isEmpty()) {
                return Result.error("未找到生效中的合同");
            }
            MerchantContract contract = contracts.get(0);

            MerchantSalesReport report = new MerchantSalesReport();
            report.setMerchantId(merchantId);
            report.setShopId(contract.getAssetId());
            report.setContractId(contract.getId());
            report.setPeriodType("DAILY");
            report.setReportDate(reportDate);
            report.setReportMonth(reportDate.substring(0, 7));
            report.setSalesAmount(salesAmount);
            report.setReportType("MERCHANT_SELF");
            report.setReportedBy(SecurityUtils.getCurrentUsername());
            report.setReportTime(LocalDateTime.now());
            report.setStatus("PENDING");
            report.setStatusFlag(1);

            Object remark = body.get("remark");
            if (remark != null) {
                report.setRemark(remark.toString());
            }
            Object attachments = body.get("attachments");
            if (attachments != null) {
                report.setAttachments(attachments.toString());
            }

            salesReportService.save(report);
            log.info("商户提交销售数据, merchantId={}, date={}, amount={}",
                    merchantId, reportDate, salesAmount);
            return Result.success();
        } catch (Exception e) {
            log.error("提交销售数据失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 修改待审核的填报记录
     */
    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        try {
            Long userId = SecurityUtils.getCurrentUserId();
            Long merchantId = merchantAccountService.getMerchantIdByUserId(userId);

            MerchantSalesReport report = salesReportService.getById(id);
            if (report == null) {
                return Result.error("记录不存在");
            }
            if (merchantId != null && !merchantId.equals(report.getMerchantId())) {
                return Result.error("无权修改此记录");
            }
            if (!"PENDING".equals(report.getStatus())) {
                return Result.error("仅待审核状态可修改");
            }

            Object salesAmountObj = body.get("salesAmount");
            if (salesAmountObj != null) {
                report.setSalesAmount(new BigDecimal(salesAmountObj.toString()));
            }
            Object remark = body.get("remark");
            if (remark != null) {
                report.setRemark(remark.toString());
            }
            Object attachments = body.get("attachments");
            if (attachments != null) {
                report.setAttachments(attachments.toString());
            }

            salesReportService.updateById(report);
            log.info("商户修改销售数据, id={}, userId={}", id, userId);
            return Result.success();
        } catch (Exception e) {
            log.error("修改销售数据失败, id={}", id, e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 撤回待审核的填报记录
     */
    @PostMapping("/{id}/withdraw")
    public Result<Void> withdraw(@PathVariable Long id) {
        try {
            Long userId = SecurityUtils.getCurrentUserId();
            Long merchantId = merchantAccountService.getMerchantIdByUserId(userId);

            MerchantSalesReport report = salesReportService.getById(id);
            if (report == null) {
                return Result.error("记录不存在");
            }
            if (merchantId != null && !merchantId.equals(report.getMerchantId())) {
                return Result.error("无权操作此记录");
            }
            if (!"PENDING".equals(report.getStatus())) {
                return Result.error("仅待审核状态可撤回");
            }

            salesReportService.withdrawReport(id);
            log.info("商户撤回销售数据, id={}, userId={}", id, userId);
            return Result.success();
        } catch (Exception e) {
            log.error("撤回销售数据失败, id={}", id, e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 查看填报详情
     */
    @GetMapping("/{id}")
    public Result<MerchantSalesReport> getDetail(@PathVariable Long id) {
        try {
            Long userId = SecurityUtils.getCurrentUserId();
            Long merchantId = merchantAccountService.getMerchantIdByUserId(userId);

            MerchantSalesReport report = salesReportService.getReportDetail(id);
            if (report == null) {
                return Result.error("记录不存在");
            }
            if (merchantId != null && !merchantId.equals(report.getMerchantId())) {
                return Result.error("无权查看此记录");
            }

            return Result.success(report);
        } catch (Exception e) {
            log.error("查询销售详情失败, id={}", id, e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 检查今日是否已填报
     */
    @GetMapping("/check-today")
    public Result<Map<String, Object>> checkToday() {
        try {
            Long userId = SecurityUtils.getCurrentUserId();
            Long merchantId = merchantAccountService.getMerchantIdByUserId(userId);
            if (merchantId == null) {
                Map<String, Object> result = new HashMap<String, Object>();
                result.put("submitted", false);
                return Result.success(result);
            }

            String today = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd"));
            long count = salesReportService.count(new LambdaQueryWrapper<MerchantSalesReport>()
                    .eq(MerchantSalesReport::getMerchantId, merchantId)
                    .eq(MerchantSalesReport::getReportDate, today)
                    .in(MerchantSalesReport::getStatus, Arrays.asList("PENDING", "APPROVED"))
                    .eq(MerchantSalesReport::getDeleted, 0));

            Map<String, Object> result = new HashMap<String, Object>();
            result.put("submitted", count > 0);
            result.put("date", today);
            return Result.success(result);
        } catch (Exception e) {
            log.error("检查今日填报状态失败", e);
            return Result.error(e.getMessage());
        }
    }
}
