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
import com.mallmanagesystem.self.dto.SelfPurchaseOrderDTO;
import com.mallmanagesystem.self.dto.SelfPurchaseOrderItemDTO;
import com.mallmanagesystem.self.dto.SelfPurchaseOrderQueryDTO;
import com.mallmanagesystem.self.entity.SelfPurchaseContract;
import com.mallmanagesystem.self.entity.SelfPurchaseContractItem;
import com.mallmanagesystem.self.entity.SelfPurchaseOrder;
import com.mallmanagesystem.self.entity.SelfPurchaseOrderItem;
import com.mallmanagesystem.self.mapper.SelfPurchaseContractItemMapper;
import com.mallmanagesystem.self.mapper.SelfPurchaseContractMapper;
import com.mallmanagesystem.self.mapper.SelfPurchaseOrderItemMapper;
import com.mallmanagesystem.self.mapper.SelfPurchaseOrderMapper;
import com.mallmanagesystem.self.service.ISelfPurchaseOrderService;
import com.mallmanagesystem.self.vo.SelfPurchaseOrderVO;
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
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 自营采购订单管理 Controller
 *
 * @author system
 * @since 2026-05-04
 */
@Slf4j
@RestController
@RequestMapping("/self/purchase-order")
@RequiredArgsConstructor
public class SelfPurchaseOrderController {

    private final ISelfPurchaseOrderService purchaseOrderService;
    private final SelfPurchaseContractMapper contractMapper;
    private final SelfPurchaseContractItemMapper contractItemMapper;
    private final SelfPurchaseOrderMapper orderMapper;
    private final SelfPurchaseOrderItemMapper orderItemMapper;

    @PostMapping("/create")
    @PreAuthorize("hasAuthority('self:purchase:order:create')")
    @Log(module = "采购订单", function = "创建采购订单", description = "创建自营采购订单",
            businessType = Log.BusinessType.INSERT, operationType = "ADD")
    public Result<Long> create(@Valid @RequestBody SelfPurchaseOrderDTO dto) {
        return purchaseOrderService.create(dto);
    }

    @PutMapping("/update")
    @PreAuthorize("hasAuthority('self:purchase:order:edit')")
    @Log(module = "采购订单", function = "修改采购订单", description = "修改自营采购订单",
            businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> update(@Valid @RequestBody SelfPurchaseOrderDTO dto) {
        return purchaseOrderService.update(dto);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('self:purchase:order:delete')")
    @Log(module = "采购订单", function = "删除采购订单", description = "删除自营采购订单",
            businessType = Log.BusinessType.DELETE, operationType = "DELETE")
    public Result<Void> delete(@PathVariable Long id) {
        return purchaseOrderService.delete(id);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('self:purchase:order')")
    public Result<SelfPurchaseOrderVO> detail(@PathVariable Long id) {
        return purchaseOrderService.detail(id);
    }

    @GetMapping("/page")
    @PreAuthorize("hasAuthority('self:purchase:order')")
    public Result<PageResult<SelfPurchaseOrderVO>> page(SelfPurchaseOrderQueryDTO dto) {
        return purchaseOrderService.page(dto);
    }

    @PostMapping("/{id}/submit")
    @PreAuthorize("hasAuthority('self:purchase:order:edit')")
    @Log(module = "采购订单", function = "提交审批", description = "提交采购订单审批",
            businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> submit(@PathVariable Long id) {
        return purchaseOrderService.submit(id);
    }

    @PostMapping("/{id}/approve")
    @PreAuthorize("hasAuthority('self:purchase:order:approve')")
    @Log(module = "采购订单", function = "审核通过", description = "审核通过采购订单",
            businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> approve(@PathVariable Long id) {
        return purchaseOrderService.approve(id);
    }

    @PostMapping("/{id}/reject")
    @PreAuthorize("hasAuthority('self:purchase:order:approve')")
    @Log(module = "采购订单", function = "审核驳回", description = "审核驳回采购订单",
            businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> reject(@PathVariable Long id) {
        return purchaseOrderService.reject(id);
    }

    // ========== Excel 批量导入 ==========

    /**
     * 下载采购订单导入模板
     */
    @GetMapping("/import-template")
    @PreAuthorize("hasAuthority('self:purchase:order:create')")
    public void downloadImportTemplate(HttpServletResponse response) throws IOException {
        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        response.setCharacterEncoding("utf-8");
        String fileName = URLEncoder.encode("采购订单导入模板", "UTF-8");
        response.setHeader(HttpHeaders.CONTENT_DISPOSITION, "attachment;filename=" + fileName + ".xlsx");

        ExcelWriter writer = EasyExcel.write(response.getOutputStream()).build();
        WriteSheet sheet = EasyExcel.writerSheet("采购订单导入")
                .head(buildOrderImportHead()).build();
        writer.write(new ArrayList<>(), sheet);
        writer.finish();
    }

    /**
     * 批量导入采购订单
     */
    @PostMapping("/import")
    @PreAuthorize("hasAuthority('self:purchase:order:create')")
    @Log(module = "采购订单", function = "批量导入", description = "批量导入采购订单",
            businessType = Log.BusinessType.IMPORT, operationType = "IMPORT")
    public Result<ImportResult> importOrder(@RequestParam Long contractId,
                                            @RequestParam Long deptId,
                                            @RequestParam Long warehouseId,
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

            // 查询合同商品列表，构建 SKU代码 -> 合同商品 的映射
            List<SelfPurchaseContractItem> contractItems = contractItemMapper.selectList(
                    new LambdaQueryWrapper<SelfPurchaseContractItem>()
                            .eq(SelfPurchaseContractItem::getContractId, contractId));
            Map<String, SelfPurchaseContractItem> skuMap = new HashMap<>();
            for (SelfPurchaseContractItem item : contractItems) {
                if (item.getSkuCode() != null && !item.getSkuCode().isEmpty()) {
                    skuMap.put(item.getSkuCode().trim(), item);
                }
            }

            // 读取 Excel
            List<OrderImportRow> rows = EasyExcel.read(file.getInputStream())
                    .head(OrderImportRow.class)
                    .sheet()
                    .headRowNumber(1)
                    .doReadSync();

            if (rows.isEmpty()) {
                return Result.error("导入文件无数据");
            }

            // 校验 + 组装明细
            List<SelfPurchaseOrderItem> validItems = new ArrayList<>();
            BigDecimal totalAmount = BigDecimal.ZERO;
            int totalQty = 0;

            for (int i = 0; i < rows.size(); i++) {
                int rowNum = i + 2; // Excel行号（1-based, 跳过表头）
                OrderImportRow row = rows.get(i);

                // 跳过空行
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
                    result.addError(rowNum, "数量必须大于0");
                    continue;
                }

                // 含税单价: Excel传入优先, 否则取合同商品价格
                BigDecimal taxInclusivePrice = row.taxInclusivePrice != null
                        ? row.taxInclusivePrice : ci.getTaxInclusivePrice();
                if (taxInclusivePrice == null) {
                    taxInclusivePrice = BigDecimal.ZERO;
                }

                // 税率: Excel传入优先, 否则取合同商品税率
                BigDecimal taxRate = row.taxRate != null ? row.taxRate : ci.getTaxRate();
                if (taxRate == null) {
                    taxRate = BigDecimal.ZERO;
                }

                // 计算金额
                BigDecimal grossAmount = taxInclusivePrice.multiply(BigDecimal.valueOf(row.qty));
                BigDecimal taxAmount = grossAmount.multiply(taxRate)
                        .divide(BigDecimal.valueOf(100).add(BigDecimal.ONE), 2, BigDecimal.ROUND_HALF_UP);
                BigDecimal netAmount = grossAmount.subtract(taxAmount);

                SelfPurchaseOrderItem item = new SelfPurchaseOrderItem();
                item.setSkuId(ci.getProductId());
                item.setSkuCode(ci.getSkuCode());
                item.setSkuName(ci.getProductName());
                item.setSpecValues(ci.getSpecification());
                item.setQty(row.qty);
                item.setTaxInclusivePrice(taxInclusivePrice);
                item.setTaxRate(taxRate);
                item.setGrossAmount(grossAmount);
                item.setTaxAmount(taxAmount);
                item.setNetAmount(netAmount);
                item.setReceivedQty(0);

                validItems.add(item);
                totalAmount = totalAmount.add(grossAmount);
                totalQty += row.qty;
                result.addSuccess();
            }

            // 有有效数据则创建订单
            if (!validItems.isEmpty()) {
                String username = SecurityUtils.getCurrentUsername();
                LocalDateTime now = LocalDateTime.now();

                SelfPurchaseOrder order = new SelfPurchaseOrder();
                order.setOrgId(contract.getOrgId());
                order.setDeptId(deptId);
                order.setOrderNo("PO" + System.currentTimeMillis());
                order.setContractId(contractId);
                order.setContractNo(contract.getContractNo());
                order.setSupplierId(contract.getSupplierId());
                order.setSupplierName(contract.getSupplierName());
                order.setWarehouseId(warehouseId);
                order.setOrderType("NORMAL");
                order.setBizMode(contract.getBusinessType());
                order.setTotalAmount(totalAmount);
                order.setTotalQty(totalQty);
                order.setStatus("DRAFT");
                order.setRemark("Excel批量导入");
                order.setCreateBy(username);
                order.setCreateTime(now);
                order.setUpdateBy(username);
                order.setUpdateTime(now);
                orderMapper.insert(order);

                for (SelfPurchaseOrderItem item : validItems) {
                    item.setOrderId(order.getId());
                    orderItemMapper.insert(item);
                }
            }

            return Result.success(result);
        } catch (Exception e) {
            log.error("导入采购订单失败", e);
            return Result.error("导入失败: " + e.getMessage());
        }
    }

    private boolean isEmptyRow(OrderImportRow row) {
        return (row.skuCode == null || row.skuCode.trim().isEmpty())
                && row.qty == null
                && row.taxInclusivePrice == null;
    }

    private List<List<String>> buildOrderImportHead() {
        List<List<String>> head = new ArrayList<>();
        head.add(Collections.singletonList("SKU代码*"));
        head.add(Collections.singletonList("数量*"));
        head.add(Collections.singletonList("含税单价"));
        head.add(Collections.singletonList("税率(%)"));
        return head;
    }

    /**
     * 采购订单导入行
     */
    @Data
    public static class OrderImportRow {
        @ExcelProperty("SKU代码*")
        private String skuCode;

        @ExcelProperty("数量*")
        private Integer qty;

        @ExcelProperty("含税单价")
        private BigDecimal taxInclusivePrice;

        @ExcelProperty("税率(%)")
        private BigDecimal taxRate;
    }
}
