package com.mallmanagesystem.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.entity.*;
import com.mallmanagesystem.mapper.*;
import com.mallmanagesystem.notification.NotificationHelper;
import com.mallmanagesystem.service.IInvoiceRequestService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * 开票申请服务实现
 *
 * @author system
 * @version 1.0.0
 * @since 2026-03-12
 */
@Slf4j
@Service
public class InvoiceRequestServiceImpl implements IInvoiceRequestService {

    @Resource
    private BillInvoiceRequestMapper requestMapper;

    @Resource
    private BillInvoiceRequestItemMapper requestItemMapper;

    @Resource
    private ContractPaymentPlanMapper paymentPlanMapper;

    @Resource
    private MerchantContractMapper merchantContractMapper;

    @Resource
    private MerchantInfoMapper merchantInfoMapper;

    @Resource
    private NotificationHelper notificationHelper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<BillInvoiceRequest> createRequest(List<Long> billIds, String deliverType, String remark) {
        if (billIds == null || billIds.isEmpty()) {
            return Result.error("请至少选择一张账单");
        }

        if (billIds.size() > 50) {
            return Result.error("单次申请最多关联50张账单");
        }

        try {
            // 1. 验证账单状态和权限
            List<ContractPaymentPlan> bills = paymentPlanMapper.selectBatchIds(billIds);
            if (bills.size() != billIds.size()) {
                return Result.error("部分账单不存在");
            }

            Long merchantId = null;
            BigDecimal totalAmount = BigDecimal.ZERO;

            for (ContractPaymentPlan bill : bills) {
                // 验证状态：只有已付款或部分付款的账单可以开票
                if (!"PAID".equals(bill.getStatus()) && !"PARTIAL".equals(bill.getStatus())) {
                    return Result.error("账单 " + bill.getBillNo() + " 未付款，无法开票");
                }

                // 验证开票状态
                if ("APPLIED".equals(bill.getInvoiceStatus()) || "INVOICING".equals(bill.getInvoiceStatus())) {
                    return Result.error("账单 " + bill.getBillNo() + " 已申请开票");
                }

                // 验证金额：开票金额不能超过已付金额
                if (bill.getPaidAmount() == null || bill.getPaidAmount().compareTo(BigDecimal.ZERO) <= 0) {
                    return Result.error("账单 " + bill.getBillNo() + " 已付金额为0");
                }

                // 获取商户ID（从合同）
                if (merchantId == null && bill.getContractId() != null) {
                    MerchantContract contract = merchantContractMapper.selectById(bill.getContractId());
                    if (contract != null) {
                        merchantId = contract.getMerchantId();
                    }
                }

                totalAmount = totalAmount.add(bill.getPaidAmount());
            }

            if (merchantId == null) {
                return Result.error("无法获取商户信息");
            }

            // 2. 获取商户开票信息
            MerchantInfo merchant = merchantInfoMapper.selectById(merchantId);
            if (merchant == null) {
                return Result.error("商户不存在");
            }

            // 3. 创建申请记录
            BillInvoiceRequest request = new BillInvoiceRequest();
            request.setRequestNo(generateRequestNo());
            request.setMerchantId(merchantId);
            request.setMerchantName(merchant.getMerchantName());
            request.setTitleType(merchant.getInvoiceTitleType());
            request.setBuyerName(merchant.getInvoiceTitleName());
            request.setBuyerTaxNo(merchant.getInvoiceTaxNo());
            request.setBuyerPhone(merchant.getInvoicePhone());
            request.setBuyerEmail(merchant.getInvoiceEmail());
            request.setBuyerOpenId(merchant.getInvoiceOpenId());
            request.setDeliverType(deliverType);
            request.setTotalAmount(totalAmount);
            request.setStatus("PENDING");
            request.setRemark(remark);
            requestMapper.insert(request);

            // 4. 创建申请明细
            for (ContractPaymentPlan bill : bills) {
                BillInvoiceRequestItem item = new BillInvoiceRequestItem();
                item.setRequestId(request.getId());
                item.setBillId(bill.getId());
                item.setBillNo(bill.getBillNo());
                item.setAmount(bill.getPaidAmount());
                requestItemMapper.insert(item);

                // 更新账单开票状态
                ContractPaymentPlan update = new ContractPaymentPlan();
                update.setId(bill.getId());
                update.setInvoiceStatus("APPLIED");
                paymentPlanMapper.updateById(update);
            }

            // 5. 发送通知
            try {
                notificationHelper.notify("INVOICE_REQUEST_SUBMITTED", request.getId(), request.getRequestNo());
            } catch (Exception e) {
                log.warn("发送通知失败: requestId={}, error={}", request.getId(), e.getMessage());
            }

            log.info("创建开票申请成功: requestId={}, requestNo={}, billCount={}",
                    request.getId(), request.getRequestNo(), billIds.size());
            return Result.success(request);
        } catch (Exception e) {
            log.error("创建开票申请失败", e);
            return Result.error("创建失败: " + e.getMessage());
        }
    }

    @Override
    public Result<Page<BillInvoiceRequest>> getMyRequests(Long merchantId, String status, Integer page, Integer size) {
        try {
            Page<BillInvoiceRequest> pageInfo = new Page<>(page, size);
            LambdaQueryWrapper<BillInvoiceRequest> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(BillInvoiceRequest::getDeleted, 0);
            wrapper.eq(BillInvoiceRequest::getMerchantId, merchantId);
            if (!"ALL".equals(status) && StrUtil.isNotBlank(status)) {
                wrapper.eq(BillInvoiceRequest::getStatus, status);
            }
            wrapper.orderByDesc(BillInvoiceRequest::getCreateTime);
            Page<BillInvoiceRequest> result = requestMapper.selectPage(pageInfo, wrapper);
            return Result.success(result);
        } catch (Exception e) {
            log.error("获取申请列表失败: merchantId={}, status={}", merchantId, status, e);
            return Result.error("获取失败: " + e.getMessage());
        }
    }

    @Override
    public Result<Page<BillInvoiceRequest>> getPendingRequests(Integer page, Integer size) {
        try {
            Page<BillInvoiceRequest> pageInfo = new Page<>(page, size);
            LambdaQueryWrapper<BillInvoiceRequest> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(BillInvoiceRequest::getDeleted, 0);
            wrapper.in(BillInvoiceRequest::getStatus, Arrays.asList("PENDING", "PROCESSING"));
            wrapper.orderByAsc(BillInvoiceRequest::getCreateTime);
            Page<BillInvoiceRequest> result = requestMapper.selectPage(pageInfo, wrapper);
            return Result.success(result);
        } catch (Exception e) {
            log.error("获取待开票申请失败", e);
            return Result.error("获取失败: " + e.getMessage());
        }
    }

    @Override
    public Result<BillInvoiceRequest> getRequestDetail(Long requestId) {
        try {
            BillInvoiceRequest request = requestMapper.selectById(requestId);
            if (request == null) {
                return Result.error("申请不存在");
            }
            return Result.success(request);
        } catch (Exception e) {
            log.error("获取申请详情失败: requestId={}", requestId, e);
            return Result.error("获取失败: " + e.getMessage());
        }
    }

    /**
     * 生成申请编号
     */
    private String generateRequestNo() {
        String dateStr = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        Long count = requestMapper.selectCount(
                new LambdaQueryWrapper<BillInvoiceRequest>()
                        .likeRight(BillInvoiceRequest::getRequestNo, "INV" + dateStr)
        );
        return String.format("INV%s%04d", dateStr, count + 1);
    }
}
