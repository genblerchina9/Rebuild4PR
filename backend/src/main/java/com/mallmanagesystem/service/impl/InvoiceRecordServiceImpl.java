package com.mallmanagesystem.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.common.exception.BusinessException;
import com.mallmanagesystem.entity.*;
import com.mallmanagesystem.invoice.InvoicePlatformRouter;
import com.mallmanagesystem.invoice.command.DeliverCommand;
import com.mallmanagesystem.invoice.command.InvoiceIssueCommand;
import com.mallmanagesystem.invoice.command.RedFlushCommand;
import com.mallmanagesystem.invoice.result.InvoiceResult;
import com.mallmanagesystem.mapper.*;
import com.mallmanagesystem.service.IInvoiceRecordService;
import com.mallmanagesystem.util.SecurityUtils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 发票记录服务实现
 *
 * @author system
 * @version 1.0.0
 * @since 2026-03-12
 */
@Slf4j
@Service
public class InvoiceRecordServiceImpl implements IInvoiceRecordService {

    @Resource
    private BillInvoiceRequestMapper requestMapper;

    @Resource
    private BillInvoiceRecordMapper recordMapper;

    @Resource
    private BillInvoiceRequestItemMapper requestItemMapper;

    @Resource
    private ContractPaymentPlanMapper paymentPlanMapper;

    @Resource
    private InvoicePlatformRouter platformRouter;

    @Resource
    private com.mallmanagesystem.notification.NotificationHelper notificationHelper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<BillInvoiceRecord> issueInvoice(Long requestId, String invoiceType, String remark) {
        if (requestId == null) {
            return Result.error("申请ID不能为空");
        }

        if (StrUtil.isBlank(invoiceType)) {
            return Result.error("发票类型不能为空");
        }

        try {
            // 1. 获取申请信息
            BillInvoiceRequest request = requestMapper.selectById(requestId);
            if (request == null) {
                return Result.error("申请不存在");
            }
            if (!"PENDING".equals(request.getStatus())) {
                return Result.error("申请状态不允许开票");
            }

            // 2. 获取关联账单
            List<BillInvoiceRequestItem> items = requestItemMapper.selectList(
                    new LambdaQueryWrapper<BillInvoiceRequestItem>()
                            .eq(BillInvoiceRequestItem::getRequestId, requestId)
            );
            if (items.isEmpty()) {
                return Result.error("申请没有关联账单");
            }

            List<Long> billIds = items.stream().map(BillInvoiceRequestItem::getBillId).collect(Collectors.toList());
            List<ContractPaymentPlan> bills = paymentPlanMapper.selectBatchIds(billIds);

            // 3. 构造商品明细
            List<InvoiceIssueCommand.InvoiceItem> commandItems = new ArrayList<>();
            for (ContractPaymentPlan bill : bills) {
                InvoiceIssueCommand.InvoiceItem item = new InvoiceIssueCommand.InvoiceItem();
                item.setGoodsName("不动产租赁服务");
                item.setTaxClassifyCode("3040502020000000000");
                item.setUnit("月");
                item.setQuantity(BigDecimal.ONE);
                item.setUnitPrice(bill.getPaidAmount());
                item.setAmount(bill.getPaidAmount());
                item.setTaxRate(new BigDecimal("0.09"));
                item.setTaxAmount(bill.getPaidAmount().multiply(new BigDecimal("0.09"))
                        .divide(new BigDecimal("1.09"), 2, BigDecimal.ROUND_HALF_UP));
                commandItems.add(item);
            }

            // 4. 构造开票指令
            InvoiceIssueCommand command = new InvoiceIssueCommand();
            command.setBillNo(request.getRequestNo());
            command.setInvoiceType(invoiceType);
            command.setTitleType(String.valueOf(request.getTitleType()));
            command.setBuyerName(request.getBuyerName());
            command.setBuyerTaxNo(request.getBuyerTaxNo());
            command.setBuyerPhone(request.getBuyerPhone());
            command.setBuyerEmail(request.getBuyerEmail());
            command.setDeliverType(request.getDeliverType());
            command.setBuyerOpenId(request.getBuyerOpenId());
            command.setTotalAmount(request.getTotalAmount());
            command.setRemark(remark);
            command.setItems(commandItems);

            // 5. 更新申请状态为处理中
            BillInvoiceRequest updateRequest = new BillInvoiceRequest();
            updateRequest.setId(requestId);
            updateRequest.setStatus("PROCESSING");
            requestMapper.updateById(updateRequest);

            // 更新账单开票状态
            for (ContractPaymentPlan bill : bills) {
                ContractPaymentPlan updateBill = new ContractPaymentPlan();
                updateBill.setId(bill.getId());
                updateBill.setInvoiceStatus("INVOICING");
                paymentPlanMapper.updateById(updateBill);
            }

            // 6. 调用开票平台
            InvoiceResult invoiceResult = platformRouter.getActivePlatform().issue(command);

            if (!invoiceResult.isSuccess()) {
                // 开票失败，更新状态
                updateRequest.setStatus("FAILED");
                requestMapper.updateById(updateRequest);

                for (ContractPaymentPlan bill : bills) {
                    ContractPaymentPlan updateBill = new ContractPaymentPlan();
                    updateBill.setId(bill.getId());
                    updateBill.setInvoiceStatus("APPLIED");
                    paymentPlanMapper.updateById(updateBill);
                }

                return Result.error("开票失败: " + invoiceResult.getErrorMessage());
            }

            // 7. 保存发票记录
            BillInvoiceRecord record = new BillInvoiceRecord();
            record.setRecordNo(generateRecordNo());
            record.setRequestId(requestId);
            record.setPlatform(platformRouter.getActivePlatform().getPlatformCode());
            record.setPlatformBillNo(command.getBillNo());
            record.setPlatformRequestId(invoiceResult.getPlatformRequestId());
            record.setInvoiceType(invoiceType);
            record.setInvoiceNo(invoiceResult.getInvoiceNo());

            if (StrUtil.isNotBlank(invoiceResult.getInvoiceDate())) {
                try {
                    record.setInvoiceDate(LocalDateTime.parse(invoiceResult.getInvoiceDate(),
                            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
                } catch (Exception e) {
                    log.warn("解析发票日期失败: {}", invoiceResult.getInvoiceDate());
                }
            }

            record.setInvoiceAmount(invoiceResult.getInvoiceAmount());
            record.setPdfUrl(invoiceResult.getPdfUrl());
            record.setQrCode(invoiceResult.getQrCode());
            record.setStatus("ACTIVE");
            recordMapper.insert(record);

            // 8. 更新申请和账单状态为已完成
            updateRequest.setStatus("DONE");
            requestMapper.updateById(updateRequest);

            for (ContractPaymentPlan bill : bills) {
                ContractPaymentPlan updateBill = new ContractPaymentPlan();
                updateBill.setId(bill.getId());
                updateBill.setInvoiceStatus("INVOICED");
                paymentPlanMapper.updateById(updateBill);
            }

            // 9. 发送通知
            try {
                notificationHelper.notify("INVOICE_ISSUED", record.getId(), record.getInvoiceNo());
            } catch (Exception e) {
                log.warn("发送通知失败: recordId={}, error={}", record.getId(), e.getMessage());
            }

            log.info("开票成功: requestId={}, recordNo={}, invoiceNo={}",
                    requestId, record.getRecordNo(), record.getInvoiceNo());
            return Result.success(record);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("开票失败: requestId={}", requestId, e);

            // 更新状态为失败
            try {
                BillInvoiceRequest updateRequest = new BillInvoiceRequest();
                updateRequest.setId(requestId);
                updateRequest.setStatus("FAILED");
                requestMapper.updateById(updateRequest);
            } catch (Exception ex) {
                log.error("更新申请状态失败", ex);
            }

            return Result.error("开票失败: " + e.getMessage());
        }
    }

    @Override
    public Result<BillInvoiceRecord> queryInvoiceStatus(Long recordId) {
        try {
            BillInvoiceRecord record = recordMapper.selectById(recordId);
            if (record == null) {
                return Result.error("发票记录不存在");
            }

            // 调用平台查询接口
            InvoiceResult result = platformRouter.getActivePlatform()
                    .query(record.getPlatformBillNo(), record.getInvoiceNo(), "1");

            if (result.isSuccess()) {
                return Result.success(record);
            } else {
                return Result.error("查询失败: " + result.getErrorMessage());
            }
        } catch (Exception e) {
            log.error("查询发票状态失败: recordId={}", recordId, e);
            return Result.error("查询失败: " + e.getMessage());
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Void> redFlushInvoice(Long recordId, String reason) {
        if (recordId == null) {
            return Result.error("发票记录ID不能为空");
        }

        if (StrUtil.isBlank(reason)) {
            return Result.error("红冲原因不能为空");
        }

        try {
            BillInvoiceRecord record = recordMapper.selectById(recordId);
            if (record == null) {
                return Result.error("发票记录不存在");
            }
            if (!"ACTIVE".equals(record.getStatus())) {
                return Result.error("发票状态不允许红冲");
            }

            // 构造红冲指令
            RedFlushCommand command = new RedFlushCommand();
            command.setOriginalInvoiceNo(record.getInvoiceNo());
            command.setReason(reason);
            command.setBillNo("RED-" + record.getRecordNo());

            // 调用红冲接口
            InvoiceResult result = platformRouter.getActivePlatform().redFlush(command);

            if (result.isSuccess()) {
                // 更新发票状态
                BillInvoiceRecord update = new BillInvoiceRecord();
                update.setId(recordId);
                update.setStatus("RED_FLUSHED");
                update.setRedFlushReason(reason);
                update.setRedFlushTime(LocalDateTime.now());
                try {
                    update.setRedFlushBy(SecurityUtils.getCurrentUsername());
                } catch (Exception e) {
                    update.setRedFlushBy("system");
                }
                recordMapper.updateById(update);

                log.info("发票红冲成功: recordId={}, invoiceNo={}", recordId, record.getInvoiceNo());
                return Result.success();
            } else {
                return Result.error("红冲失败: " + result.getErrorMessage());
            }
        } catch (Exception e) {
            log.error("红冲失败: recordId={}", recordId, e);
            return Result.error("红冲失败: " + e.getMessage());
        }
    }

    @Override
    public Result<Void> deliverInvoice(Long recordId, String deliverType, String buyerEmail) {
        try {
            BillInvoiceRecord record = recordMapper.selectById(recordId);
            if (record == null) {
                return Result.error("发票记录不存在");
            }

            // 构造补交付指令
            DeliverCommand command = new DeliverCommand();
            command.setInvoiceNo(record.getInvoiceNo());
            command.setDeliverType(deliverType);
            if ("2".equals(deliverType) && StrUtil.isNotBlank(buyerEmail)) {
                command.setBuyerEmail(buyerEmail);
            }

            // 调用补交付接口
            platformRouter.getActivePlatform().deliver(command);

            log.info("发票补交付成功: recordId={}, deliverType={}", recordId, deliverType);
            return Result.success();
        } catch (Exception e) {
            log.error("补交付失败: recordId={}, deliverType={}", recordId, deliverType, e);
            return Result.error("补交付失败: " + e.getMessage());
        }
    }

    @Override
    public Result<Page<BillInvoiceRecord>> getInvoiceRecords(Integer page, Integer size) {
        try {
            Page<BillInvoiceRecord> pageInfo = new Page<>(page, size);
            LambdaQueryWrapper<BillInvoiceRecord> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(BillInvoiceRecord::getDeleted, 0);
            wrapper.orderByDesc(BillInvoiceRecord::getCreateTime);
            Page<BillInvoiceRecord> result = recordMapper.selectPage(pageInfo, wrapper);
            return Result.success(result);
        } catch (Exception e) {
            log.error("获取发票记录失败", e);
            return Result.error("获取失败: " + e.getMessage());
        }
    }

    /**
     * 生成发票记录编号
     */
    private String generateRecordNo() {
        String dateStr = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        Long count = recordMapper.selectCount(
                new LambdaQueryWrapper<BillInvoiceRecord>()
                        .likeRight(BillInvoiceRecord::getRecordNo, "INVREC" + dateStr)
        );
        return String.format("INVREC%s%04d", dateStr, count + 1);
    }
}
