package com.mallmanagesystem.self.controller;

import com.alibaba.excel.EasyExcel;
import com.alibaba.excel.ExcelWriter;
import com.alibaba.excel.annotation.ExcelProperty;
import com.alibaba.excel.write.metadata.WriteSheet;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.mallmanagesystem.annotation.Log;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.self.dto.ImportResult;
import com.mallmanagesystem.self.dto.SelfInboundDTO;
import com.mallmanagesystem.self.dto.SelfInboundQueryDTO;
import com.mallmanagesystem.self.entity.*;
import com.mallmanagesystem.self.mapper.*;
import com.mallmanagesystem.self.service.ISelfInboundService;
import com.mallmanagesystem.self.vo.SelfInboundVO;
import com.mallmanagesystem.util.SecurityUtils;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.http.HttpServletResponse;
import javax.validation.Valid;
import java.io.IOException;
import java.math.BigDecimal;
import java.net.URLEncoder;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

/**
 * 自营采购入库管理 Controller
 *
 * @author system
 * @since 2026-05-04
 */
@Slf4j
@RestController
@RequestMapping("/self/inbound")
@RequiredArgsConstructor
public class SelfInboundController {

    private final ISelfInboundService inboundService;
    private final SelfPurchaseContractMapper contractMapper;
    private final SelfPurchaseContractItemMapper contractItemMapper;
    private final SelfInboundMapper inboundMapper;
    private final SelfInboundItemMapper inboundItemMapper;
    private final SelfPurchaseOrderMapper orderMapper;
    private final SelfPurchaseOrderItemMapper orderItemMapper;

    @PostMapping("/create")
    @PreAuthorize("hasAuthority('self:inbound:create')")
    @Log(module = "采购入库", function = "创建入库单", description = "创建自营采购入库单",
            businessType = Log.BusinessType.INSERT, operationType = "ADD")
    public Result<Long> create(@Valid @RequestBody SelfInboundDTO dto) {
        return inboundService.create(dto);
    }

    @PutMapping("/update")
    @PreAuthorize("hasAuthority('self:inbound:edit')")
    @Log(module = "采购入库", function = "修改入库单", description = "修改自营采购入库单",
            businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> update(@Valid @RequestBody SelfInboundDTO dto) {
        return inboundService.update(dto);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('self:inbound:delete')")
    @Log(module = "采购入库", function = "删除入库单", description = "删除自营采购入库单",
            businessType = Log.BusinessType.DELETE, operationType = "DELETE")
    public Result<Void> delete(@PathVariable Long id) {
        return inboundService.delete(id);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('self:inbound:list')")
    public Result<SelfInboundVO> detail(@PathVariable Long id) {
        return inboundService.detail(id);
    }

    @GetMapping("/page")
    @PreAuthorize("hasAuthority('self:inbound:list')")
    public Result<PageResult<SelfInboundVO>> page(SelfInboundQueryDTO dto) {
        return inboundService.page(dto);
    }

    @PostMapping("/{id}/submit")
    @PreAuthorize("hasAuthority('self:inbound:edit')")
    @Log(module = "采购入库", function = "提交审核", description = "提交自营采购入库审核",
            businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> submit(@PathVariable Long id) {
        return inboundService.submit(id);
    }

    @PostMapping("/{id}/confirm")
    @PreAuthorize("hasAuthority('self:inbound:edit')")
    @Log(module = "采购入库", function = "确认收货", description = "确认自营采购入库收货",
            businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> confirm(@PathVariable Long id) {
        return inboundService.confirm(id);
    }

    @PostMapping("/{id}/cancel")
    @PreAuthorize("hasAuthority('self:inbound:edit')")
    @Log(module = "采购入库", function = "取消入库", description = "取消自营采购入库",
            businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> cancel(@PathVariable Long id) {
        return inboundService.cancel(id);
    }

    // ========== Excel 批量导入 ==========

    /**
     * 下载入库导入模板
     */
    @GetMapping("/import-template")
    @PreAuthorize("hasAuthority('self:inbound:create')")
    public void downloadImportTemplate(HttpServletResponse response) throws IOException {
        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        response.setCharacterEncoding("utf-8");
        String fileName = URLEncoder.encode("入库导入模板", "UTF-8");
        response.setHeader(HttpHeaders.CONTENT_DISPOSITION, "attachment;filename=" + fileName + ".xlsx");

        ExcelWriter writer = EasyExcel.write(response.getOutputStream()).build();
        WriteSheet sheet = EasyExcel.writerSheet("入库导入")
                .head(buildInboundImportHead()).build();
        writer.write(new ArrayList<>(), sheet);
        writer.finish();
    }

    /**
     * 批量导入入库单
     *
     * @param contractId 合同ID（必填）
     * @param orderId    采购订单ID（可选，若指定则校验数量不超过订单剩余数量）
     * @param file       Excel文件
     */
    @PostMapping("/import")
    @PreAuthorize("hasAuthority('self:inbound:create')")
    @Log(module = "采购入库", function = "批量导入", description = "批量导入入库单",
            businessType = Log.BusinessType.IMPORT, operationType = "IMPORT")
    public Result<ImportResult> importInbound(@RequestParam Long contractId,
                                              @RequestParam Long deptId,
                                              @RequestParam Long warehouseId,
                                              @RequestParam(required = false) Long orderId,
                                              @RequestParam("file") MultipartFile file) {
        ImportResult result = new ImportResult();
        try {
            if (file.isEmpty()) {
                return Result.error("请选择要上传的文件");
            }
            String filename = file.getOriginalFilename();
            if (filename == null || (!filename.endsWith(".xlsx") && !filename.endsWith(".xls"))) {
                return Result.error("仅支持.xlsx或.xls格式的文件");
            }

            // 查询合同
            SelfPurchaseContract contract = contractMapper.selectById(contractId);
            if (contract == null) {
                return Result.error("合同不存在");
            }

            // 查询合同商品列表
            List<SelfPurchaseContractItem> contractItems = contractItemMapper.selectList(
                    new LambdaQueryWrapper<SelfPurchaseContractItem>()
                            .eq(SelfPurchaseContractItem::getContractId, contractId));
            Map<String, SelfPurchaseContractItem> skuMap = new HashMap<>();
            for (SelfPurchaseContractItem item : contractItems) {
                if (item.getSkuCode() != null && !item.getSkuCode().isEmpty()) {
                    skuMap.put(item.getSkuCode().trim(), item);
                }
            }

            // 若指定订单，查询订单明细用于剩余数量校验
            SelfPurchaseOrder order = null;
            List<SelfPurchaseOrderItem> orderItems = Collections.emptyList();
            Map<String, SelfPurchaseOrderItem> orderItemSkuMap = new HashMap<>();
            if (orderId != null) {
                order = orderMapper.selectById(orderId);
                if (order == null) {
                    return Result.error("采购订单不存在");
                }
                orderItems = orderItemMapper.selectList(
                        new LambdaQueryWrapper<SelfPurchaseOrderItem>()
                                .eq(SelfPurchaseOrderItem::getOrderId, orderId));
                for (SelfPurchaseOrderItem oi : orderItems) {
                    if (oi.getSkuCode() != null) {
                        orderItemSkuMap.put(oi.getSkuCode().trim(), oi);
                    }
                }
            }

            // 读取 Excel
            List<InboundImportRow> rows = EasyExcel.read(file.getInputStream())
                    .head(InboundImportRow.class)
                    .sheet()
                    .headRowNumber(1)
                    .doReadSync();

            if (rows.isEmpty()) {
                return Result.error("导入文件无数据");
            }

            // 校验 + 组装明细
            List<SelfInboundItem> validItems = new ArrayList<>();
            BigDecimal totalAmount = BigDecimal.ZERO;
            BigDecimal totalRetailAmount = BigDecimal.ZERO;
            int totalQty = 0;

            for (int i = 0; i < rows.size(); i++) {
                int rowNum = i + 2;
                InboundImportRow row = rows.get(i);

                if (isEmptyRow(row)) {
                    continue;
                }

                // 校验SKU代码
                if (row.skuCode == null || row.skuCode.trim().isEmpty()) {
                    result.addError(rowNum, "SKU代码不能为空");
                    continue;
                }
                SelfPurchaseContractItem ci = skuMap.get(row.skuCode.trim());
                if (ci == null) {
                    result.addError(rowNum, "SKU代码[" + row.skuCode + "]不在合同商品列表中");
                    continue;
                }

                // 校验数量
                if (row.qty == null || row.qty <= 0) {
                    result.addError(rowNum, "收货数量必须大于0");
                    continue;
                }

                // 有订单时校验剩余数量
                if (order != null) {
                    SelfPurchaseOrderItem oi = orderItemSkuMap.get(row.skuCode.trim());
                    if (oi == null) {
                        result.addError(rowNum, "SKU代码[" + row.skuCode + "]不在采购订单中");
                        continue;
                    }
                    int remaining = oi.getQty() - (oi.getReceivedQty() != null ? oi.getReceivedQty() : 0);
                    if (row.qty > remaining) {
                        result.addError(rowNum, "收货数量" + row.qty + "超过订单剩余数量" + remaining);
                        continue;
                    }
                }

                // 价格处理
                BigDecimal taxInclusivePrice = row.taxInclusivePrice != null
                        ? row.taxInclusivePrice : ci.getTaxInclusivePrice();
                if (taxInclusivePrice == null) {
                    taxInclusivePrice = BigDecimal.ZERO;
                }
                BigDecimal retailPrice = row.retailPrice != null
                        ? row.retailPrice : ci.getRetailPrice();
                BigDecimal taxRate = row.taxRate != null ? row.taxRate : ci.getTaxRate();
                if (taxRate == null) {
                    taxRate = BigDecimal.ZERO;
                }

                BigDecimal grossAmount = taxInclusivePrice.multiply(BigDecimal.valueOf(row.qty));
                BigDecimal taxAmount = grossAmount.multiply(taxRate)
                        .divide(BigDecimal.valueOf(100).add(BigDecimal.ONE), 2, BigDecimal.ROUND_HALF_UP);
                BigDecimal netAmount = grossAmount.subtract(taxAmount);

                SelfInboundItem item = new SelfInboundItem();
                item.setSkuId(ci.getProductId());
                item.setSkuCode(ci.getSkuCode());
                item.setSkuName(ci.getProductName());
                item.setSpecValues(ci.getSpecification());
                item.setQty(row.qty);
                item.setTaxInclusivePrice(taxInclusivePrice);
                item.setRetailPrice(retailPrice);
                item.setTaxRate(taxRate);
                item.setGrossAmount(grossAmount);
                item.setTaxAmount(taxAmount);
                item.setNetAmount(netAmount);

                // 关联订单明细
                if (order != null) {
                    SelfPurchaseOrderItem oi = orderItemSkuMap.get(row.skuCode.trim());
                    item.setOrderItemId(oi.getId());
                }

                validItems.add(item);
                totalAmount = totalAmount.add(grossAmount);
                if (retailPrice != null) {
                    totalRetailAmount = totalRetailAmount.add(retailPrice.multiply(BigDecimal.valueOf(row.qty)));
                }
                totalQty += row.qty;
                result.addSuccess();
            }

            // 有有效数据则创建入库单
            if (!validItems.isEmpty()) {
                String username = SecurityUtils.getCurrentUsername();
                LocalDateTime now = LocalDateTime.now();

                SelfInbound inbound = new SelfInbound();
                inbound.setOrgId(contract.getOrgId());
                inbound.setDeptId(deptId);
                inbound.setInboundNo("IN" + System.currentTimeMillis());
                inbound.setContractId(contractId);
                inbound.setContractNo(contract.getContractNo());
                inbound.setSupplierId(contract.getSupplierId());
                inbound.setSupplierName(contract.getSupplierName());
                inbound.setWarehouseId(warehouseId);
                inbound.setStoreId(contract.getOrgId());
                inbound.setTotalAmount(totalAmount);
                inbound.setTotalQty(totalQty);
                inbound.setTotalRetailAmount(totalRetailAmount);
                inbound.setStatus("DRAFT");
                inbound.setRemark("Excel批量导入");
                inbound.setInboundDate(LocalDate.now());

                if (order != null) {
                    inbound.setOrderId(orderId);
                    inbound.setOrderNo(order.getOrderNo());
                }

                inbound.setCreateBy(username);
                inbound.setCreateTime(now);
                inbound.setUpdateBy(username);
                inbound.setUpdateTime(now);
                inboundMapper.insert(inbound);

                for (SelfInboundItem item : validItems) {
                    item.setInboundId(inbound.getId());
                    inboundItemMapper.insert(item);
                }
            }

            return Result.success(result);
        } catch (Exception e) {
            log.error("导入入库单失败", e);
            return Result.error("导入失败: " + e.getMessage());
        }
    }

    private boolean isEmptyRow(InboundImportRow row) {
        return (row.skuCode == null || row.skuCode.trim().isEmpty())
                && row.qty == null;
    }

    private List<List<String>> buildInboundImportHead() {
        List<List<String>> head = new ArrayList<>();
        head.add(Collections.singletonList("SKU代码*"));
        head.add(Collections.singletonList("收货数量*"));
        head.add(Collections.singletonList("含税单价"));
        head.add(Collections.singletonList("零售价"));
        head.add(Collections.singletonList("税率(%)"));
        return head;
    }

    /**
     * 入库导入行
     */
    @Data
    public static class InboundImportRow {
        @ExcelProperty("SKU代码*")
        private String skuCode;

        @ExcelProperty("收货数量*")
        private Integer qty;

        @ExcelProperty("含税单价")
        private BigDecimal taxInclusivePrice;

        @ExcelProperty("零售价")
        private BigDecimal retailPrice;

        @ExcelProperty("税率(%)")
        private BigDecimal taxRate;
    }
}
