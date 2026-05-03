package com.mallmanagesystem.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.mallmanagesystem.common.BusinessException;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.dto.SalesItemDTO;
import com.mallmanagesystem.dto.SalesPaymentDTO;
import com.mallmanagesystem.dto.SalesReportSubmitDTO;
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
import java.math.RoundingMode;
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
    @SuppressWarnings("unchecked")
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

            // 查找商户的活跃合同
            List<MerchantContract> contracts = merchantContractService.getActiveContractsByMerchantId(merchantId);
            if (contracts.isEmpty()) {
                return Result.error("未找到生效中的合同");
            }
            // 支持合同选择
            Long selectedContractId = body.get("contractId") != null ?
                    Long.valueOf(body.get("contractId").toString()) : null;
            MerchantContract contract = null;
            if (selectedContractId != null) {
                for (MerchantContract c : contracts) {
                    if (c.getId().equals(selectedContractId)) {
                        contract = c;
                        break;
                    }
                }
            }
            if (contract == null) {
                contract = contracts.get(0);
            }

            // 构建 DTO
            SalesReportSubmitDTO dto = new SalesReportSubmitDTO();
            dto.setContractId(contract.getId());
            dto.setMerchantId(merchantId);
            dto.setShopId(contract.getAssetId());
            dto.setBusinessType("RENTAL");
            dto.setSource("MANUAL");
            dto.setReportType("MERCHANT_SELF");
            dto.setPeriodType("DAILY");
            dto.setReportDate(reportDate);
            dto.setReportMonth(reportDate.substring(0, 7));

            // 终端号自动生成
            dto.setTerminalNo("999" + String.valueOf(System.currentTimeMillis()).substring(7));

            // 解析 items
            List<Map<String, Object>> itemsRaw = (List<Map<String, Object>>) body.get("items");
            if (itemsRaw != null && !itemsRaw.isEmpty()) {
                List<SalesItemDTO> items = new ArrayList<SalesItemDTO>();
                BigDecimal totalAmount = BigDecimal.ZERO;
                for (int i = 0; i < itemsRaw.size(); i++) {
                    Map<String, Object> itemMap = itemsRaw.get(i);
                    SalesItemDTO item = new SalesItemDTO();
                    item.setSalesType((String) itemMap.get("salesType"));
                    Object qtyObj = itemMap.get("quantity");
                    int qty = (qtyObj != null) ? new BigDecimal(qtyObj.toString()).intValue() : 1;
                    item.setQuantity(qty);
                    Object amountObj = itemMap.get("amount");
                    BigDecimal amount = (amountObj != null) ? new BigDecimal(amountObj.toString()) : BigDecimal.ZERO;
                    item.setUnitPrice(qty > 0 ? amount.divide(BigDecimal.valueOf(qty), 2, RoundingMode.HALF_UP) : BigDecimal.ZERO);
                    item.setDiscountRate(BigDecimal.valueOf(100));
                    item.setProductName(buildProductName(item.getSalesType()));
                    totalAmount = totalAmount.add(amount);
                    items.add(item);
                }
                dto.setItems(items);
                dto.setTotalAmount(totalAmount);
            } else {
                // 兼容旧版：总额模式
                Object salesAmountObj = body.get("salesAmount");
                BigDecimal salesAmount = (salesAmountObj != null) ? new BigDecimal(salesAmountObj.toString()) : BigDecimal.ZERO;
                dto.setTotalAmount(salesAmount);
            }

            // 解析 payments
            List<Map<String, Object>> paymentsRaw = (List<Map<String, Object>>) body.get("payments");
            if (paymentsRaw != null && !paymentsRaw.isEmpty()) {
                List<SalesPaymentDTO> payments = new ArrayList<SalesPaymentDTO>();
                for (Map<String, Object> pMap : paymentsRaw) {
                    SalesPaymentDTO p = new SalesPaymentDTO();
                    p.setPaymentMethodCode((String) pMap.get("paymentMethodCode"));
                    Object amtObj = pMap.get("amount");
                    p.setAmount(amtObj != null ? new BigDecimal(amtObj.toString()) : BigDecimal.ZERO);
                    payments.add(p);
                }
                dto.setPayments(payments);
            }

            // 可选字段
            dto.setRemark((String) body.get("remark"));
            Object attachments = body.get("attachments");
            if (attachments != null) {
                dto.setAttachments(attachments.toString());
            }

            salesReportService.submitReportV2(dto, SecurityUtils.getCurrentUsername());
            return Result.success();
        } catch (BusinessException e) {
            return Result.error(e.getMessage());
        } catch (Exception e) {
            log.error("提交销售数据失败", e);
            return Result.error(e.getMessage());
        }
    }

    /** 根据销售类型生成商品名 */
    private String buildProductName(String salesType) {
        if (salesType == null) return "当日销售";
        if ("DINE_IN".equals(salesType)) return "堂食销售";
        if ("TAKEOUT".equals(salesType)) return "外卖销售";
        if ("GROUP_BUY".equals(salesType)) return "团购销售";
        if ("DELIVERY".equals(salesType)) return "配送销售";
        if ("ONLINE".equals(salesType)) return "线上销售";
        if ("OFFLINE".equals(salesType)) return "线下销售";
        return "其他销售";
    }

    /**
     * 修改待审核的填报记录
     */
    @SuppressWarnings("unchecked")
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

            // 更新销售明细：先删后插
            List<Map<String, Object>> itemsRaw = (List<Map<String, Object>>) body.get("items");
            if (itemsRaw != null) {
                salesReportService.updateReportItems(id, itemsRaw);
                BigDecimal totalAmount = BigDecimal.ZERO;
                for (Map<String, Object> itemMap : itemsRaw) {
                    Object amountObj = itemMap.get("amount");
                    totalAmount = totalAmount.add(amountObj != null ? new BigDecimal(amountObj.toString()) : BigDecimal.ZERO);
                }
                report.setSalesAmount(totalAmount);
            }

            // 更新支付明细：先删后插
            List<Map<String, Object>> paymentsRaw = (List<Map<String, Object>>) body.get("payments");
            if (paymentsRaw != null) {
                salesReportService.updateReportPayments(id, paymentsRaw);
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
            result.put("count", count);
            result.put("date", today);
            return Result.success(result);
        } catch (Exception e) {
            log.error("检查今日填报状态失败", e);
            return Result.error(e.getMessage());
        }
    }
}
