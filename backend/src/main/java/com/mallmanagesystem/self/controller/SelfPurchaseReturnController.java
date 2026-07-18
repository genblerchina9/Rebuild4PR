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
import com.mallmanagesystem.self.dto.SelfPurchaseReturnDTO;
import com.mallmanagesystem.self.dto.SelfPurchaseReturnQueryDTO;
import com.mallmanagesystem.self.entity.*;
import com.mallmanagesystem.self.mapper.*;
import com.mallmanagesystem.self.service.ISelfPurchaseReturnService;
import com.mallmanagesystem.self.vo.SelfPurchaseReturnVO;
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

/**
 * 自营采购退货管理 Controller
 *
 * @author system
 * @since 2026-05-04
 */
@Slf4j
@RestController
@RequestMapping("/self/purchase-return")
@RequiredArgsConstructor
public class SelfPurchaseReturnController {

    private final ISelfPurchaseReturnService returnService;
    private final SelfPurchaseContractMapper contractMapper;
    private final SelfPurchaseContractItemMapper contractItemMapper;
    private final SelfPurchaseReturnMapper returnMapper;
    private final SelfPurchaseReturnItemMapper returnItemMapper;
    private final SelfStockBatchMapper stockBatchMapper;

    @PostMapping("/create")
    @PreAuthorize("hasAuthority('self:purchase:return:create')")
    @Log(module = "采购退货", function = "创建退货单", description = "创建自营采购退货单",
            businessType = Log.BusinessType.INSERT, operationType = "ADD")
    public Result<Long> create(@Valid @RequestBody SelfPurchaseReturnDTO dto) {
        return returnService.create(dto);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('self:purchase:return')")
    public Result<SelfPurchaseReturnVO> detail(@PathVariable Long id) {
        return returnService.detail(id);
    }

    @GetMapping("/page")
    @PreAuthorize("hasAuthority('self:purchase:return')")
    public Result<PageResult<SelfPurchaseReturnVO>> page(SelfPurchaseReturnQueryDTO dto) {
        return returnService.page(dto);
    }

    @PostMapping("/{id}/confirm")
    @PreAuthorize("hasAuthority('self:purchase:return:create')")
    @Log(module = "采购退货", function = "确认退货", description = "确认自营采购退货",
            businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> confirm(@PathVariable Long id) {
        return returnService.confirm(id);
    }

    @PostMapping("/{id}/submit")
    @PreAuthorize("hasAuthority('self:purchase:return:create')")
    @Log(module = "采购退货", function = "提交审核", description = "提交退货单审核",
            businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> submit(@PathVariable Long id) {
        return returnService.submit(id);
    }

    @PostMapping("/{id}/cancel")
    @PreAuthorize("hasAuthority('self:purchase:return:create')")
    @Log(module = "采购退货", function = "取消退货", description = "取消退货单",
            businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> cancel(@PathVariable Long id) {
        return returnService.cancel(id);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('self:purchase:return:delete')")
    @Log(module = "采购退货", function = "删除退货单", description = "删除自营采购退货单",
            businessType = Log.BusinessType.DELETE, operationType = "DELETE")
    public Result<Void> delete(@PathVariable Long id) {
        return returnService.delete(id);
    }

    // ========== Excel 批量导入 ==========

    /**
     * 下载退货导入模板
     */
    @GetMapping("/import-template")
    @PreAuthorize("hasAuthority('self:purchase:return:create')")
    public void downloadImportTemplate(HttpServletResponse response) throws IOException {
        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        response.setCharacterEncoding("utf-8");
        String fileName = URLEncoder.encode("退货导入模板", "UTF-8");
        response.setHeader(HttpHeaders.CONTENT_DISPOSITION, "attachment;filename=" + fileName + ".xlsx");

        ExcelWriter writer = EasyExcel.write(response.getOutputStream()).build();
        WriteSheet sheet = EasyExcel.writerSheet("退货导入")
                .head(buildReturnImportHead()).build();
        writer.write(new ArrayList<>(), sheet);
        writer.finish();
    }

    /**
     * 批量导入退货单
     *
     * @param contractId 合同ID（必填）
     * @param file       Excel文件
     */
    @PostMapping("/import")
    @PreAuthorize("hasAuthority('self:purchase:return:create')")
    @Log(module = "采购退货", function = "批量导入", description = "批量导入退货单",
            businessType = Log.BusinessType.IMPORT, operationType = "IMPORT")
    public Result<ImportResult> importReturn(@RequestParam Long contractId,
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

            // 查询该合同下所有可用库存批次（ACTIVE 且 remaining_qty > 0）
            // 批次通过 inbound_item -> inbound -> contract 关联
            List<SelfStockBatch> batches = stockBatchMapper.selectList(
                    new LambdaQueryWrapper<SelfStockBatch>()
                            .eq(SelfStockBatch::getStatus, "ACTIVE")
                            .gt(SelfStockBatch::getRemainingQty, 0));

            // 构建批次号 -> 批次 的映射（需要验证批次属于该合同的入库单）
            // 由于 self_stock_batch 没有 contract_id 字段，需要通过 inbound_id 关联
            // 简化处理：读取所有批次，后面按批次号+SKU精确匹配
            Map<String, SelfStockBatch> batchMap = new HashMap<>();
            for (SelfStockBatch batch : batches) {
                if (batch.getBatchNo() != null) {
                    // key = batchNo + "_" + skuId
                    String key = batch.getBatchNo().trim() + "_" + batch.getSkuId();
                    batchMap.put(key, batch);
                }
            }

            // 读取 Excel
            List<ReturnImportRow> rows = EasyExcel.read(file.getInputStream())
                    .head(ReturnImportRow.class)
                    .sheet()
                    .headRowNumber(1)
                    .doReadSync();

            if (rows.isEmpty()) {
                return Result.error("导入文件无数据");
            }

            // 校验 + 组装明细
            List<SelfPurchaseReturnItem> validItems = new ArrayList<>();
            BigDecimal totalAmount = BigDecimal.ZERO;
            int totalQty = 0;

            for (int i = 0; i < rows.size(); i++) {
                int rowNum = i + 2;
                ReturnImportRow row = rows.get(i);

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

                // 校验批次号
                if (row.batchNo == null || row.batchNo.trim().isEmpty()) {
                    result.addError(rowNum, "批次号不能为空");
                    continue;
                }
                String batchKey = row.batchNo.trim() + "_" + ci.getProductId();
                SelfStockBatch batch = batchMap.get(batchKey);
                if (batch == null) {
                    result.addError(rowNum, "批次号[" + row.batchNo + "]不存在或SKU不匹配或无剩余库存");
                    continue;
                }

                // 校验退货数量
                if (row.qty == null || row.qty <= 0) {
                    result.addError(rowNum, "退货数量必须大于0");
                    continue;
                }
                if (row.qty > batch.getRemainingQty()) {
                    result.addError(rowNum, "退货数量" + row.qty + "超过批次剩余量" + batch.getRemainingQty());
                    continue;
                }

                // 计算金额
                BigDecimal taxInclusivePrice = batch.getUnitCost();
                if (taxInclusivePrice == null) {
                    taxInclusivePrice = ci.getTaxInclusivePrice();
                }
                if (taxInclusivePrice == null) {
                    taxInclusivePrice = BigDecimal.ZERO;
                }
                BigDecimal taxRate = ci.getTaxRate() != null ? ci.getTaxRate() : BigDecimal.ZERO;
                BigDecimal grossAmount = taxInclusivePrice.multiply(BigDecimal.valueOf(row.qty));
                BigDecimal taxAmount = grossAmount.multiply(taxRate)
                        .divide(BigDecimal.valueOf(100).add(BigDecimal.ONE), 2, BigDecimal.ROUND_HALF_UP);
                BigDecimal netAmount = grossAmount.subtract(taxAmount);

                SelfPurchaseReturnItem item = new SelfPurchaseReturnItem();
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
                item.setBatchNo(row.batchNo.trim());
                item.setInboundItemId(batch.getInboundItemId());

                validItems.add(item);
                totalAmount = totalAmount.add(grossAmount);
                totalQty += row.qty;
                result.addSuccess();
            }

            // 有有效数据则创建退货单
            if (!validItems.isEmpty()) {
                String username = SecurityUtils.getCurrentUsername();
                LocalDateTime now = LocalDateTime.now();

                SelfPurchaseReturn returnOrder = new SelfPurchaseReturn();
                returnOrder.setOrgId(SecurityUtils.getCurrentOrgId());
                returnOrder.setDeptId(contract.getDeptId());
                returnOrder.setReturnNo("RT" + System.currentTimeMillis());
                returnOrder.setContractId(contractId);
                returnOrder.setSupplierId(contract.getSupplierId());
                returnOrder.setSupplierName(contract.getSupplierName());
                returnOrder.setTotalAmount(totalAmount);
                returnOrder.setTotalQty(totalQty);
                returnOrder.setReturnReason("Excel批量导入");
                returnOrder.setStatus("DRAFT");
                returnOrder.setRemark("Excel批量导入");
                returnOrder.setCreateBy(username);
                returnOrder.setCreateTime(now);
                returnOrder.setUpdateBy(username);
                returnOrder.setUpdateTime(now);
                returnMapper.insert(returnOrder);

                for (SelfPurchaseReturnItem item : validItems) {
                    item.setReturnId(returnOrder.getId());
                    returnItemMapper.insert(item);
                }
            }

            return Result.success(result);
        } catch (Exception e) {
            log.error("导入退货单失败", e);
            return Result.error("导入失败: " + e.getMessage());
        }
    }

    private boolean isEmptyRow(ReturnImportRow row) {
        return (row.skuCode == null || row.skuCode.trim().isEmpty())
                && row.qty == null
                && (row.batchNo == null || row.batchNo.trim().isEmpty());
    }

    private List<List<String>> buildReturnImportHead() {
        List<List<String>> head = new ArrayList<>();
        head.add(Collections.singletonList("SKU代码*"));
        head.add(Collections.singletonList("批次号*"));
        head.add(Collections.singletonList("退货数量*"));
        return head;
    }

    /**
     * 退货导入行
     */
    @Data
    public static class ReturnImportRow {
        @ExcelProperty("SKU代码*")
        private String skuCode;

        @ExcelProperty("批次号*")
        private String batchNo;

        @ExcelProperty("退货数量*")
        private Integer qty;
    }
}
