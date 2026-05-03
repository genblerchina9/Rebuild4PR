package com.mallmanagesystem.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.entity.*;
import com.mallmanagesystem.mapper.*;
import com.mallmanagesystem.notification.NotificationHelper;
import com.mallmanagesystem.service.IInvoiceRequestService;
import com.mallmanagesystem.util.DataScopeHelper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.interceptor.TransactionAspectSupport;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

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
    private BillInvoiceRecordMapper recordMapper;

    @Resource
    private ContractPaymentPlanMapper paymentPlanMapper;

    @Resource
    private MerchantContractMapper merchantContractMapper;

    @Resource
    private MerchantInfoMapper merchantInfoMapper;

    @Resource
    private NotificationHelper notificationHelper;

    @Resource
    private MerchantInvoiceInfoMapper invoiceInfoMapper;

    @Resource
    private DataScopeHelper dataScopeHelper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<BillInvoiceRequest> createRequest(List<Long> billIds, String deliverType, String buyerEmail, String remark, Long invoiceInfoId, String invoiceType) {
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

            // 经过确认审核的账单均可开票：CONFIRMED / MERCHANT_CONFIRMED / PAID / PARTIAL
            List<String> allowedStatuses = Arrays.asList("CONFIRMED", "MERCHANT_CONFIRMED", "PAID", "PARTIAL");

            for (ContractPaymentPlan bill : bills) {
                // 验证状态：已确认或已付款的账单可以开票
                if (!allowedStatuses.contains(bill.getStatus())) {
                    return Result.error("账单 " + bill.getBillNo() + " 尚未经过确认审核，无法开票");
                }

                // 验证开票状态
                if ("APPLIED".equals(bill.getInvoiceStatus()) || "INVOICING".equals(bill.getInvoiceStatus())) {
                    return Result.error("账单 " + bill.getBillNo() + " 已申请开票");
                }

                // 开票金额：已付款取实付金额，已确认取计划金额
                BigDecimal billAmount;
                if ("PAID".equals(bill.getStatus()) || "PARTIAL".equals(bill.getStatus())) {
                    if (bill.getPaidAmount() == null || bill.getPaidAmount().compareTo(BigDecimal.ZERO) <= 0) {
                        return Result.error("账单 " + bill.getBillNo() + " 已付金额为0");
                    }
                    billAmount = bill.getPaidAmount();
                } else {
                    if (bill.getPlanAmount() == null || bill.getPlanAmount().compareTo(BigDecimal.ZERO) <= 0) {
                        return Result.error("账单 " + bill.getBillNo() + " 计划金额为0");
                    }
                    billAmount = bill.getPlanAmount();
                }

                // 获取商户ID（从合同）
                if (merchantId == null && bill.getContractId() != null) {
                    MerchantContract contract = merchantContractMapper.selectById(bill.getContractId());
                    if (contract != null) {
                        merchantId = contract.getMerchantId();
                    }
                }

                totalAmount = totalAmount.add(billAmount);
            }

            if (merchantId == null) {
                return Result.error("无法获取商户信息");
            }

            // 2. 获取商户开票信息（优先从merchant_invoice_info，否则从merchant_info）
            MerchantInfo merchant = merchantInfoMapper.selectById(merchantId);
            if (merchant == null) {
                return Result.error("商户不存在");
            }

            // 开票信息变量
            Integer titleType = merchant.getInvoiceTitleType();
            String buyerName = StrUtil.blankToDefault(merchant.getInvoiceTitleName(), merchant.getMerchantName());
            String buyerTaxNo = merchant.getInvoiceTaxNo();
            String buyerPhone = merchant.getInvoicePhone();
            String buyerOpenId = merchant.getInvoiceOpenId();
            String defaultEmail = merchant.getInvoiceEmail();

            // 如果传入了invoiceInfoId，从merchant_invoice_info获取开票信息
            if (invoiceInfoId != null) {
                MerchantInvoiceInfo invoiceInfo = invoiceInfoMapper.selectById(invoiceInfoId);
                if (invoiceInfo != null && invoiceInfo.getMerchantId().equals(merchantId)) {
                    titleType = invoiceInfo.getTitleType();
                    buyerName = invoiceInfo.getTitleName();
                    buyerTaxNo = invoiceInfo.getTaxNo();
                    buyerPhone = invoiceInfo.getPhone();
                    buyerOpenId = invoiceInfo.getOpenId();
                    defaultEmail = invoiceInfo.getEmail();
                }
            }

            // 3. 创建申请记录
            BillInvoiceRequest request = new BillInvoiceRequest();
            request.setRequestNo(generateRequestNo());
            request.setMerchantId(merchantId);
            request.setMerchantName(merchant.getMerchantName());
            request.setTitleType(titleType);
            // buyer_name NOT NULL，确保有值
            request.setBuyerName(StrUtil.blankToDefault(buyerName, merchant.getMerchantName()));
            request.setBuyerTaxNo(buyerTaxNo);
            request.setBuyerPhone(buyerPhone);
            // 邮件交付时：优先使用前端传入的收票邮箱，否则用开票信息中的邮箱
            String effectiveEmail = ("2".equals(deliverType) && !StrUtil.isBlank(buyerEmail))
                    ? buyerEmail : defaultEmail;
            request.setBuyerEmail(effectiveEmail);
            request.setBuyerOpenId(buyerOpenId);
            request.setDeliverType(deliverType);
            request.setInvoiceType(invoiceType);
            request.setTotalAmount(totalAmount);
            request.setStatus("PENDING");
            request.setRemark(remark);
            requestMapper.insert(request);

            // 4. 创建申请明细
            for (ContractPaymentPlan bill : bills) {
                BigDecimal itemAmount = ("PAID".equals(bill.getStatus()) || "PARTIAL".equals(bill.getStatus()))
                        ? bill.getPaidAmount()
                        : bill.getPlanAmount();
                BillInvoiceRequestItem item = new BillInvoiceRequestItem();
                item.setRequestId(request.getId());
                item.setBillId(bill.getId());
                item.setBillNo(bill.getBillNo());
                item.setAmount(itemAmount);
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
            TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
            return Result.error("创建失败: " + e.getMessage());
        }
    }

    @Override
    public Result<Page<BillInvoiceRequest>> getMyRequests(Long merchantId, String status, Integer page, Integer size, String startDate, String endDate) {
        try {
            Page<BillInvoiceRequest> pageInfo = new Page<>(page, size);
            LambdaQueryWrapper<BillInvoiceRequest> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(BillInvoiceRequest::getDeleted, 0);
            if (merchantId != null) {
                wrapper.eq(BillInvoiceRequest::getMerchantId, merchantId);
            }
            if (!"ALL".equals(status) && StrUtil.isNotBlank(status)) {
                wrapper.eq(BillInvoiceRequest::getStatus, status);
            }
            // 日期筛选
            if (StrUtil.isNotBlank(startDate)) {
                wrapper.ge(BillInvoiceRequest::getCreateTime, startDate + " 00:00:00");
            }
            if (StrUtil.isNotBlank(endDate)) {
                wrapper.le(BillInvoiceRequest::getCreateTime, endDate + " 23:59:59");
            }
            wrapper.orderByDesc(BillInvoiceRequest::getCreateTime);
            Page<BillInvoiceRequest> result = requestMapper.selectPage(pageInfo, wrapper);

            // 关联查询发票记录，获取发票类型
            for (BillInvoiceRequest request : result.getRecords()) {
                BillInvoiceRecord record = recordMapper.selectOne(
                        new LambdaQueryWrapper<BillInvoiceRecord>()
                                .eq(BillInvoiceRecord::getRequestId, request.getId())
                                .eq(BillInvoiceRecord::getDeleted, 0)
                                .last("LIMIT 1")
                );
                request.setInvoiceRecord(record);
            }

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
            dataScopeHelper.applyTo(wrapper);
            Page<BillInvoiceRequest> result = requestMapper.selectPage(pageInfo, wrapper);
            return Result.success(result);
        } catch (Exception e) {
            log.error("获取待开票申请失败", e);
            return Result.error("获取失败: " + e.getMessage());
        }
    }

    @Override
    public Result<Map<String, Object>> getRequestDetail(Long requestId) {
        try {
            BillInvoiceRequest request = requestMapper.selectById(requestId);
            if (request == null) {
                return Result.error("申请不存在");
            }

            // 查询关联账单明细
            List<BillInvoiceRequestItem> items = requestItemMapper.selectList(
                    new LambdaQueryWrapper<BillInvoiceRequestItem>()
                            .eq(BillInvoiceRequestItem::getRequestId, requestId)
            );
            request.setItems(items);

            // 查询关联发票记录（如果已开票）
            BillInvoiceRecord record = recordMapper.selectOne(
                    new LambdaQueryWrapper<BillInvoiceRecord>()
                            .eq(BillInvoiceRecord::getRequestId, requestId)
                            .eq(BillInvoiceRecord::getDeleted, 0)
                            .last("LIMIT 1")
            );
            request.setInvoiceRecord(record);

            // 组装返回数据
            Map<String, Object> data = new HashMap<>();
            data.put("request", request);

            // 关联查询商户开票信息
            if (request.getMerchantId() != null) {
                // 查询商户默认开票信息
                MerchantInvoiceInfo invoiceInfo = invoiceInfoMapper.selectOne(
                        new LambdaQueryWrapper<MerchantInvoiceInfo>()
                                .eq(MerchantInvoiceInfo::getMerchantId, request.getMerchantId())
                                .eq(MerchantInvoiceInfo::getIsDefault, 1)
                                .last("LIMIT 1")
                );
                // 如果没有默认的，获取第一个启用的
                if (invoiceInfo == null) {
                    invoiceInfo = invoiceInfoMapper.selectOne(
                            new LambdaQueryWrapper<MerchantInvoiceInfo>()
                                    .eq(MerchantInvoiceInfo::getMerchantId, request.getMerchantId())
                                    .eq(MerchantInvoiceInfo::getStatus, 1)
                                    .orderByAsc(MerchantInvoiceInfo::getId)
                                    .last("LIMIT 1")
                    );
                }
                data.put("invoiceInfo", invoiceInfo);
            }

            return Result.success(data);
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

    @Override
    public Result<Map<String, Object>> getProcessSummary() {
        try {
            Map<String, Object> summary = new HashMap<String, Object>();

            // 待开票数量（PENDING 状态）
            LambdaQueryWrapper<BillInvoiceRequest> countWrapper = new LambdaQueryWrapper<>();
            countWrapper.eq(BillInvoiceRequest::getDeleted, 0)
                    .eq(BillInvoiceRequest::getStatus, "PENDING");
            dataScopeHelper.applyTo(countWrapper);
            Long pendingCount = requestMapper.selectCount(countWrapper);
            summary.put("pendingCount", pendingCount);

            // 待开票金额（PENDING 状态的 total_amount 合计）
            LambdaQueryWrapper<BillInvoiceRequest> amountWrapper = new LambdaQueryWrapper<>();
            amountWrapper.eq(BillInvoiceRequest::getDeleted, 0)
                    .eq(BillInvoiceRequest::getStatus, "PENDING")
                    .select(BillInvoiceRequest::getTotalAmount);
            dataScopeHelper.applyTo(amountWrapper);
            List<BillInvoiceRequest> pendingRequests = requestMapper.selectList(amountWrapper);
            BigDecimal pendingAmount = BigDecimal.ZERO;
            for (BillInvoiceRequest req : pendingRequests) {
                if (req.getTotalAmount() != null) {
                    pendingAmount = pendingAmount.add(req.getTotalAmount());
                }
            }
            summary.put("pendingAmount", pendingAmount);

            // 今日已开票数量
            LocalDateTime todayStart = LocalDateTime.now().withHour(0).withMinute(0).withSecond(0).withNano(0);
            Long todayIssued = recordMapper.selectCount(
                    new LambdaQueryWrapper<BillInvoiceRecord>()
                            .eq(BillInvoiceRecord::getDeleted, 0)
                            .ge(BillInvoiceRecord::getCreateTime, todayStart)
            );
            summary.put("todayIssued", todayIssued);

            return Result.success(summary);
        } catch (Exception e) {
            log.error("获取开票汇总数据失败", e);
            return Result.error("获取失败: " + e.getMessage());
        }
    }

    @Override
    public Result<Map<String, Object>> getRequestStatistics(Long merchantId) {
        try {
            Map<String, Object> statistics = new HashMap<String, Object>();

            // 待开票数量
            Long pendingCount = requestMapper.selectCount(
                    new LambdaQueryWrapper<BillInvoiceRequest>()
                            .eq(BillInvoiceRequest::getDeleted, 0)
                            .eq(merchantId != null, BillInvoiceRequest::getMerchantId, merchantId)
                            .eq(BillInvoiceRequest::getStatus, "PENDING")
            );
            statistics.put("pendingCount", pendingCount);

            // 开票中数量
            Long processingCount = requestMapper.selectCount(
                    new LambdaQueryWrapper<BillInvoiceRequest>()
                            .eq(BillInvoiceRequest::getDeleted, 0)
                            .eq(merchantId != null, BillInvoiceRequest::getMerchantId, merchantId)
                            .eq(BillInvoiceRequest::getStatus, "PROCESSING")
            );
            statistics.put("processingCount", processingCount);

            // 已完成数量
            Long doneCount = requestMapper.selectCount(
                    new LambdaQueryWrapper<BillInvoiceRequest>()
                            .eq(BillInvoiceRequest::getDeleted, 0)
                            .eq(merchantId != null, BillInvoiceRequest::getMerchantId, merchantId)
                            .eq(BillInvoiceRequest::getStatus, "DONE")
            );
            statistics.put("doneCount", doneCount);

            // 本月开票金额 - 暂时返回0，后续可以优化
            statistics.put("monthlyAmount", BigDecimal.ZERO);

            return Result.success(statistics);
        } catch (Exception e) {
            log.error("获取开票申请统计失败: merchantId={}", merchantId, e);
            return Result.error("获取失败: " + e.getMessage());
        }
    }
}
