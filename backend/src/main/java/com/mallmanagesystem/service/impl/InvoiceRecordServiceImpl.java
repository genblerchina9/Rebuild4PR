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
import com.mallmanagesystem.service.IEmailService;
import com.mallmanagesystem.util.SecurityUtils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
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
    private ContractMonthlyFeeMapper monthlyFeeMapper;

    @Resource
    private BaseFeeItemMapper baseFeeItemMapper;

    @Resource
    private TaxClassifyCodeMapper taxClassifyCodeMapper;

    @Resource
    private InvoicePlatformRouter platformRouter;

    @Resource
    private MerchantInvoiceInfoMapper merchantInvoiceInfoMapper;

    @Resource
    private com.mallmanagesystem.notification.NotificationHelper notificationHelper;

    @Resource
    private IEmailService emailService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<BillInvoiceRecord> issueInvoice(Long requestId, String invoiceType, String remark) {
        if (requestId == null) {
            return Result.error("申请ID不能为空");
        }

        try {
            // 1. 获取申请信息
            BillInvoiceRequest request = requestMapper.selectById(requestId);
            if (request == null) {
                return Result.error("申请不存在");
            }

            // 优先使用申请时确定的发票类型
            if (StrUtil.isNotBlank(request.getInvoiceType())) {
                invoiceType = request.getInvoiceType();
            }
            if (StrUtil.isBlank(invoiceType)) {
                return Result.error("发票类型不能为空");
            }
            // 允许 PENDING（待开票）或 FAILED（失败重试）状态开票
            String status = request.getStatus();
            if (!"PENDING".equals(status) && !"FAILED".equals(status)) {
                return Result.error("申请状态不允许开票，当前状态：" + status);
            }

            // 2. 获取关联账单
            List<BillInvoiceRequestItem> items = requestItemMapper.selectList(
                    new LambdaQueryWrapper<BillInvoiceRequestItem>()
                            .eq(BillInvoiceRequestItem::getRequestId, requestId)
            );
            if (items.isEmpty()) {
                // 孤儿申请（无关联账单），自动标记为失败，避免重复出现在待开票列表
                BillInvoiceRequest failReq = new BillInvoiceRequest();
                failReq.setId(requestId);
                failReq.setStatus("FAILED");
                requestMapper.updateById(failReq);
                return Result.error("申请没有关联账单，已标记为失败");
            }

            List<Long> billIds = items.stream().map(BillInvoiceRequestItem::getBillId).collect(Collectors.toList());
            List<ContractPaymentPlan> bills = paymentPlanMapper.selectBatchIds(billIds);

            // 3. 构造商品明细（从费用项目配置读取开票信息）
            // 查出每个账单对应的月度费用明细（一个账单可能有多个费用项目）
            List<ContractMonthlyFee> monthlyFees = monthlyFeeMapper.selectList(
                    new LambdaQueryWrapper<ContractMonthlyFee>()
                            .in(ContractMonthlyFee::getPaymentPlanId, billIds)
            );

            // billId -> List<ContractMonthlyFee> 映射（一个账单对应多个费用项目）
            Map<Long, List<ContractMonthlyFee>> billToFeesMap = new HashMap<Long, List<ContractMonthlyFee>>();
            for (ContractMonthlyFee mf : monthlyFees) {
                if (mf.getPaymentPlanId() != null) {
                    if (!billToFeesMap.containsKey(mf.getPaymentPlanId())) {
                        billToFeesMap.put(mf.getPaymentPlanId(), new ArrayList<ContractMonthlyFee>());
                    }
                    billToFeesMap.get(mf.getPaymentPlanId()).add(mf);
                }
            }

            // 收集所有 feeItemId 并查询费用项目信息
            Set<Long> allFeeItemIds = new HashSet<Long>();
            for (ContractMonthlyFee mf : monthlyFees) {
                if (mf.getFeeItemId() != null) {
                    allFeeItemIds.add(mf.getFeeItemId());
                }
            }

            // feeItemId -> BaseFeeItem 映射
            Map<Long, BaseFeeItem> feeItemMap = new HashMap<Long, BaseFeeItem>();
            if (!allFeeItemIds.isEmpty()) {
                List<BaseFeeItem> feeItems = baseFeeItemMapper.selectBatchIds(allFeeItemIds);
                for (BaseFeeItem fi : feeItems) {
                    feeItemMap.put(fi.getId(), fi);
                }
            }

            // 默认开票配置（仅用于租金 feeItemId=-1 的场景）
            final String DEFAULT_TAX_CODE = "3040409000000000000";
            final BigDecimal DEFAULT_TAX_RATE = new BigDecimal("0.09");

            List<InvoiceIssueCommand.InvoiceItem> commandItems = new ArrayList<InvoiceIssueCommand.InvoiceItem>();

            // 按费用项目开票（而不是按账单）
            for (ContractMonthlyFee mf : monthlyFees) {
                // 获取账单信息
                ContractPaymentPlan bill = null;
                for (ContractPaymentPlan b : bills) {
                    if (b.getId().equals(mf.getPaymentPlanId())) {
                        bill = b;
                        break;
                    }
                }
                if (bill == null) continue;

                // 校验：feeItemId 不能为空（租金除外，租金用 -1 标识）
                if (mf.getFeeItemId() == null) {
                    return Result.error("费用项目\"" + mf.getFeeItemName() + "\"未关联基础费用项目定义，无法开票。请先在费用项目中绑定对应的基础费用项。");
                }

                // 从基础费用项目（base_fee_item）获取开票信息
                String goodsName = mf.getFeeItemName();
                String taxCode = DEFAULT_TAX_CODE;
                BigDecimal taxRate = DEFAULT_TAX_RATE;

                BaseFeeItem feeItem = feeItemMap.get(mf.getFeeItemId());
                if (feeItem != null) {
                    // 优先使用费用项目配置的开票名目，如果没有则使用税收分类名称
                    if (StrUtil.isNotBlank(feeItem.getInvoiceGoodsName())) {
                        goodsName = feeItem.getInvoiceGoodsName();
                    } else if (feeItem.getTaxCodeId() != null) {
                        TaxClassifyCode taxClassifyCode = taxClassifyCodeMapper.selectById(feeItem.getTaxCodeId());
                        if (taxClassifyCode != null && StrUtil.isNotBlank(taxClassifyCode.getName())) {
                            goodsName = taxClassifyCode.getName();
                        }
                    }
                    // 税收分类编码优先使用费用项目配置的，否则使用税收分类表的
                    if (StrUtil.isNotBlank(feeItem.getTaxClassifyCode())) {
                        taxCode = feeItem.getTaxClassifyCode();
                    } else if (feeItem.getTaxCodeId() != null) {
                        TaxClassifyCode taxClassifyCode = taxClassifyCodeMapper.selectById(feeItem.getTaxCodeId());
                        if (taxClassifyCode != null && StrUtil.isNotBlank(taxClassifyCode.getCode())) {
                            taxCode = taxClassifyCode.getCode();
                        }
                    }
                    // 税率优先使用费用项目配置的，否则使用税收分类表的
                    if (feeItem.getTaxRate() != null) {
                        taxRate = feeItem.getTaxRate();
                    } else if (feeItem.getTaxCodeId() != null) {
                        TaxClassifyCode taxClassifyCode = taxClassifyCodeMapper.selectById(feeItem.getTaxCodeId());
                        if (taxClassifyCode != null && taxClassifyCode.getTaxRate() != null) {
                            taxRate = taxClassifyCode.getTaxRate();
                        }
                    }
                }

                // 开票金额：取费用项目的金额（actual_amount），如果没有则按账单金额/费用项目数量分配
                BigDecimal itemAmount = mf.getActualAmount();
                if (itemAmount == null || itemAmount.compareTo(BigDecimal.ZERO) <= 0) {
                    // 如果月度费用没有金额，按账单金额均分
                    List<ContractMonthlyFee> feesForBill = billToFeesMap.get(bill.getId());
                    if (feesForBill != null && feesForBill.size() > 0) {
                        BigDecimal billAmount = ("PAID".equals(bill.getStatus()) || "PARTIAL".equals(bill.getStatus()))
                                ? bill.getPaidAmount()
                                : bill.getPlanAmount();
                        if (billAmount != null && billAmount.compareTo(BigDecimal.ZERO) > 0) {
                            itemAmount = billAmount.divide(new BigDecimal(feesForBill.size()), 2, BigDecimal.ROUND_HALF_UP);
                        }
                    }
                }

                if (itemAmount == null || itemAmount.compareTo(BigDecimal.ZERO) <= 0) {
                    log.warn("费用项目金额为空，跳过：billId={}, feeItemId={}", bill.getId(), mf.getFeeItemId());
                    continue;
                }

                InvoiceIssueCommand.InvoiceItem item = new InvoiceIssueCommand.InvoiceItem();
                item.setGoodsName(goodsName);
                item.setTaxClassifyCode(taxCode);
                item.setUnit("月");
                item.setQuantity(BigDecimal.ONE);
                item.setUnitPrice(itemAmount);
                item.setAmount(itemAmount);
                item.setTaxRate(taxRate);
                item.setTaxAmount(itemAmount.multiply(taxRate)
                        .divide(BigDecimal.ONE.add(taxRate), 2, BigDecimal.ROUND_HALF_UP));
                commandItems.add(item);
            }

            // 4. 构造开票指令
            InvoiceIssueCommand command = new InvoiceIssueCommand();
            // 诺诺订单号必须唯一，在申请单号后添加时间戳后缀避免重复
            String uniqueOrderNo = request.getRequestNo() + "-" + System.currentTimeMillis();
            command.setBillNo(uniqueOrderNo);
            log.info("使用唯一订单号: requestNo={}, uniqueOrderNo={}", request.getRequestNo(), uniqueOrderNo);
            command.setInvoiceType(invoiceType);
            command.setTitleType(String.valueOf(request.getTitleType()));
            command.setBuyerName(request.getBuyerName());
            command.setBuyerTaxNo(request.getBuyerTaxNo());
            command.setBuyerPhone(request.getBuyerPhone());
            command.setBuyerEmail(request.getBuyerEmail());
            command.setDeliverType(request.getDeliverType());
            command.setBuyerOpenId(request.getBuyerOpenId());
            command.setTotalAmount(request.getTotalAmount());
            // 备注优先级：1.开票时传入的备注 2.申请单的备注
            if (StrUtil.isBlank(remark) && StrUtil.isNotBlank(request.getRemark())) {
                remark = request.getRemark();
            }
            command.setRemark(remark);
            command.setItems(commandItems);

            // 查询商户开票信息，获取完整的购方信息（地址、银行等）
            if (request.getMerchantId() != null) {
                MerchantInvoiceInfo invoiceInfo = merchantInvoiceInfoMapper.selectOne(
                    new LambdaQueryWrapper<MerchantInvoiceInfo>()
                        .eq(MerchantInvoiceInfo::getMerchantId, request.getMerchantId())
                        .eq(MerchantInvoiceInfo::getIsDefault, 1)
                        .eq(MerchantInvoiceInfo::getStatus, 1)
                        .last("LIMIT 1")
                );
                // 如果没有默认的，获取第一个启用的
                if (invoiceInfo == null) {
                    invoiceInfo = merchantInvoiceInfoMapper.selectOne(
                        new LambdaQueryWrapper<MerchantInvoiceInfo>()
                            .eq(MerchantInvoiceInfo::getMerchantId, request.getMerchantId())
                            .eq(MerchantInvoiceInfo::getStatus, 1)
                            .orderByDesc(MerchantInvoiceInfo::getIsDefault)
                            .last("LIMIT 1")
                    );
                }
                if (invoiceInfo != null) {
                    // 设置完整的购方信息
                    if (StrUtil.isBlank(command.getBuyerName()) && StrUtil.isNotBlank(invoiceInfo.getTitleName())) {
                        command.setBuyerName(invoiceInfo.getTitleName());
                    }
                    if (StrUtil.isBlank(command.getBuyerTaxNo()) && StrUtil.isNotBlank(invoiceInfo.getTaxNo())) {
                        command.setBuyerTaxNo(invoiceInfo.getTaxNo());
                    }
                    if (StrUtil.isBlank(command.getBuyerPhone()) && StrUtil.isNotBlank(invoiceInfo.getPhone())) {
                        command.setBuyerPhone(invoiceInfo.getPhone());
                    }
                    if (StrUtil.isBlank(command.getBuyerEmail()) && StrUtil.isNotBlank(invoiceInfo.getEmail())) {
                        command.setBuyerEmail(invoiceInfo.getEmail());
                    }
                    // 设置购方地址、银行信息
                    command.setBuyerAddress(invoiceInfo.getAddress());
                    command.setBuyerBankName(invoiceInfo.getBankName());
                    command.setBuyerBankAccount(invoiceInfo.getBankAccount());
                    log.info("购方完整信息: taxNo={}, address={}, bankName={}, bankAccount={}",
                        command.getBuyerTaxNo(), command.getBuyerAddress(),
                        command.getBuyerBankName(), command.getBuyerBankAccount());
                }
            }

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
            log.info("开票平台返回: success={}, invoiceNo={}, serialNo={}, errorMsg={}",
                    invoiceResult.isSuccess(), invoiceResult.getInvoiceNo(),
                    invoiceResult.getSerialNo(), invoiceResult.getErrorMessage());

            if (!invoiceResult.isSuccess()) {
                // 开票失败，状态改回 PENDING 允许重试
                updateRequest.setStatus("PENDING");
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
            record.setBuyerName(request.getBuyerName()); // 冗余存储
            record.setBuyerEmail(request.getBuyerEmail()); // 冗余存储，用于补推邮件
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
            record.setElecInvoiceNumber(invoiceResult.getElecInvoiceNumber());
            record.setInvoiceCode(invoiceResult.getInvoiceCode());
            record.setInvoiceSerialNo(invoiceResult.getInvoiceSerialNo());
            record.setExTaxAmount(invoiceResult.getExTaxAmount());
            record.setTaxAmount(invoiceResult.getTaxAmount());
            record.setPdfUrl(invoiceResult.getPdfUrl());
            record.setOfdUrl(invoiceResult.getOfdUrl());   // OFD文件地址
            record.setXmlUrl(invoiceResult.getXmlUrl());   // XML文件地址
            record.setQrCode(invoiceResult.getQrCode());
            // 如果发票号已返回，状态为ACTIVE；否则为PROCESSING（等待异步开票完成）
            record.setStatus(StrUtil.isNotBlank(invoiceResult.getInvoiceNo()) ? "ACTIVE" : "PROCESSING");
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

            // 更新状态为 PENDING 允许重试
            try {
                BillInvoiceRequest updateRequest = new BillInvoiceRequest();
                updateRequest.setId(requestId);
                updateRequest.setStatus("PENDING");
                requestMapper.updateById(updateRequest);
            } catch (Exception ex) {
                log.error("更新申请状态失败", ex);
            }

            return Result.error("开票失败: " + e.getMessage());
        }
    }

    @Override
    public Result<Map<String, Object>> getRecordDetail(Long recordId) {
        try {
            BillInvoiceRecord record = recordMapper.selectById(recordId);
            if (record == null) {
                return Result.error("发票记录不存在");
            }

            // 组装返回数据
            Map<String, Object> data = new HashMap<>();
            data.put("record", record);

            // 关联查询商户开票信息
            if (record.getRequestId() != null) {
                BillInvoiceRequest request = requestMapper.selectById(record.getRequestId());
                if (request != null) {
                    // 查询关联的账单明细
                    List<BillInvoiceRequestItem> items = requestItemMapper.selectList(
                            new LambdaQueryWrapper<BillInvoiceRequestItem>()
                                    .eq(BillInvoiceRequestItem::getRequestId, record.getRequestId())
                    );

                    List<Long> billIds = new ArrayList<>();
                    for (BillInvoiceRequestItem item : items) {
                        if (item.getBillId() != null) {
                            billIds.add(item.getBillId());
                        }
                    }

                    List<Map<String, Object>> billItems = new ArrayList<>();
                    if (!billIds.isEmpty()) {
                        List<ContractPaymentPlan> bills = paymentPlanMapper.selectBatchIds(billIds);
                        for (ContractPaymentPlan bill : bills) {
                            Map<String, Object> billItem = new HashMap<>();
                            billItem.put("billId", bill.getId());
                            billItem.put("billNo", bill.getBillNo());
                            billItem.put("amount", bill.getPlanAmount());
                            billItems.add(billItem);
                        }
                    }

                    // 将 billItems 放入 request 对象中
                    Map<String, Object> requestWithItems = new HashMap<>();
                    requestWithItems.put("id", request.getId());
                    requestWithItems.put("requestNo", request.getRequestNo());
                    requestWithItems.put("totalAmount", request.getTotalAmount());
                    requestWithItems.put("status", request.getStatus());
                    requestWithItems.put("billItems", billItems);

                    data.put("request", requestWithItems);

                    if (request.getMerchantId() != null) {
                        // 查询商户默认开票信息
                        MerchantInvoiceInfo invoiceInfo = merchantInvoiceInfoMapper.selectOne(
                            new LambdaQueryWrapper<MerchantInvoiceInfo>()
                                .eq(MerchantInvoiceInfo::getMerchantId, request.getMerchantId())
                                .eq(MerchantInvoiceInfo::getIsDefault, 1)
                                .last("LIMIT 1")
                        );
                        // 如果没有默认的，获取第一个启用的
                        if (invoiceInfo == null) {
                            invoiceInfo = merchantInvoiceInfoMapper.selectOne(
                                new LambdaQueryWrapper<MerchantInvoiceInfo>()
                                    .eq(MerchantInvoiceInfo::getMerchantId, request.getMerchantId())
                                    .eq(MerchantInvoiceInfo::getStatus, 1)
                                    .orderByAsc(MerchantInvoiceInfo::getId)
                                    .last("LIMIT 1")
                            );
                        }
                        data.put("invoiceInfo", invoiceInfo);
                    }
                }
            }

            // 如果是已红冲状态，查询关联的红字发票记录
            if ("RED_FLUSHED".equals(record.getStatus())) {
                BillInvoiceRecord redInvoice = recordMapper.selectRedInvoiceByOriginalId(recordId);
                if (redInvoice != null) {
                    data.put("redInvoice", redInvoice);
                }
            }

            // 如果是红字发票，查询原蓝票信息
            if ("RED_INVOICE".equals(record.getStatus()) && record.getOriginalRecordId() != null) {
                BillInvoiceRecord originalInvoice = recordMapper.selectById(record.getOriginalRecordId());
                if (originalInvoice != null) {
                    data.put("originalInvoice", originalInvoice);
                }
            }

            return Result.success(data);
        } catch (Exception e) {
            log.error("获取发票详情失败: recordId={}", recordId, e);
            return Result.error("获取失败: " + e.getMessage());
        }
    }

    @Override
    public Result<Map<String, Object>> queryInvoiceStatus(Long recordId) {
        try {
            BillInvoiceRecord record = recordMapper.selectById(recordId);
            if (record == null) {
                return Result.error("发票记录不存在");
            }

            log.info("查询发票状态开始: recordId={}, currentStatus={}, platformRequestId={}, platformBillNo={}",
                    recordId, record.getStatus(), record.getPlatformRequestId(), record.getPlatformBillNo());

            // 如果是已红冲状态（RED_FLUSHED），则查询并刷新关联的红票记录
            if ("RED_FLUSHED".equals(record.getStatus())) {
                log.info("原蓝票已红冲，查询关联的红票记录: originalRecordId={}", recordId);
                BillInvoiceRecord redInvoice = recordMapper.selectRedInvoiceByOriginalId(recordId);
                if (redInvoice != null) {
                    log.info("找到关联红票记录: redInvoiceId={}, status={}", redInvoice.getId(), redInvoice.getStatus());
                    // 递归调用刷新红票状态
                    return queryInvoiceStatus(redInvoice.getId());
                } else {
                    log.warn("未找到关联的红票记录: originalRecordId={}", recordId);
                    return Result.error("未找到关联的红票记录");
                }
            }

            // 调用平台查询接口：优先用流水号查询（platform_request_id），其次用订单号
            InvoiceResult result;

            // 特殊处理：红票记录
            // 百望青云红票查询必须使用 query-page 接口，按数电票号码查询
            // query 接口（批量查询）不支持返回红票
            if ("RED_INVOICE".equals(record.getStatus()) && record.getOriginalRecordId() != null) {
                // 获取原蓝票记录
                BillInvoiceRecord originalRecord = recordMapper.selectById(record.getOriginalRecordId());

                // 判断红票的流水号是否有效（真正的发票流水号以 "26" 开头）
                boolean hasValidSerialNo = StrUtil.isNotBlank(record.getPlatformRequestId())
                        && record.getPlatformRequestId().startsWith("26");

                // 红票订单号：红冲时保存的 platformBillNo
                // 注意：RED-INVxxx 格式是系统内部格式，百望青云不认识，不能用于查询
                String redOrderNo = record.getPlatformBillNo();
                boolean hasValidRedOrderNo = StrUtil.isNotBlank(redOrderNo) && !redOrderNo.startsWith("RED-");

                // 红票数电票号码（优先使用）
                String redDigitInvoiceNo = StrUtil.isNotBlank(record.getElecInvoiceNumber())
                        ? record.getElecInvoiceNumber()
                        : record.getInvoiceNo();
                boolean hasRedDigitInvoiceNo = StrUtil.isNotBlank(redDigitInvoiceNo);

                if (hasValidSerialNo) {
                    // 有有效的流水号，直接查询
                    log.info("红票使用流水号查询: serialNo={}", record.getPlatformRequestId());
                    result = platformRouter.getActivePlatform()
                            .queryDetail(record.getPlatformRequestId());
                } else if (hasRedDigitInvoiceNo) {
                    // 优先使用红票数电票号码查询（最可靠）
                    log.info("红票使用数电票号码查询(query-page): digitInvoiceNo={}", redDigitInvoiceNo);
                    result = platformRouter.getActivePlatform()
                            .query(null, redDigitInvoiceNo, "1");
                } else if (hasValidRedOrderNo) {
                    // 使用有效的红票订单号查询（不能是 RED- 前缀的系统内部格式）
                    log.info("红票使用订单号查询(query-page): redOrderNo={}", redOrderNo);
                    result = platformRouter.getActivePlatform()
                            .query("RED-PAGE:" + redOrderNo, null, "1");
                } else if (originalRecord != null && StrUtil.isNotBlank(originalRecord.getPlatformBillNo())) {
                    // 最后尝试使用原蓝票订单号查询
                    log.info("红票使用原蓝票订单号查询(query-page): originalOrderNo={}", originalRecord.getPlatformBillNo());
                    result = platformRouter.getActivePlatform()
                            .query("RED-PAGE:" + originalRecord.getPlatformBillNo(), null, "1");
                } else {
                    log.warn("红票无有效查询参数");
                    return Result.error("红票查询失败：缺少有效的查询参数");
                }
            } else if (StrUtil.isNotBlank(record.getPlatformRequestId())) {
                // 按流水号查询（更可靠）
                log.info("使用流水号查询: serialNo={}", record.getPlatformRequestId());
                result = platformRouter.getActivePlatform()
                        .queryDetail(record.getPlatformRequestId());
            } else if (StrUtil.isNotBlank(record.getPlatformBillNo())) {
                // 按订单号查询
                log.info("使用订单号查询: orderNo={}", record.getPlatformBillNo());
                result = platformRouter.getActivePlatform()
                        .query(record.getPlatformBillNo(), record.getInvoiceNo(), "1");
            } else {
                return Result.error("缺少查询参数：流水号和订单号都为空");
            }

            log.info("诺诺查询结果: success={}, invoiceNo={}, errorMsg={}, rawData={}",
                    result.isSuccess(), result.getInvoiceNo(), result.getErrorMessage(), result.getRawData());

            if (!result.isSuccess()) {
                return Result.error("查询失败: " + result.getErrorMessage());
            }

            // 更新发票记录（如果查询到了新信息）
            // 注意：开票时如果发票还在处理中，invoiceNo 可能存为 "PENDING"，需要允许覆盖
            String currentInvoiceNo = record.getInvoiceNo();
            boolean shouldUpdate = result.getInvoiceNo() != null
                    && (currentInvoiceNo == null || "PENDING".equals(currentInvoiceNo));

            log.info("开始更新发票记录: recordInvoiceNo={}, resultInvoiceNo={}, shouldUpdate={}",
                    currentInvoiceNo, result.getInvoiceNo(), shouldUpdate);

            // 获取平台返回的原始状态
            String rawStatus = result.getRawData() != null ? (String) result.getRawData().get("status") : null;
            log.info("平台返回的发票状态: rawStatus={}, invoiceStatus={}", rawStatus, result.getInvoiceStatus());

            // 状态映射：
            // 诺诺: 0=开票中, 1=开票完成, 2=已红冲
            // 百望青云: 01=开票完成, 02=已红冲, 03=已作废, 04=已部分红冲
            boolean isCompleted = false;
            if ("2".equals(rawStatus) || "01".equals(rawStatus) || "1".equals(rawStatus)) {
                isCompleted = true;
            }

            if (shouldUpdate || isCompleted) {
                BillInvoiceRecord updateRecord = new BillInvoiceRecord();
                updateRecord.setId(recordId);

                // 更新流水号（如果之前没有，现在查到了）
                if (result.getPlatformRequestId() != null && StrUtil.isBlank(record.getPlatformRequestId())) {
                    updateRecord.setPlatformRequestId(result.getPlatformRequestId());
                    record.setPlatformRequestId(result.getPlatformRequestId());
                    log.info("更新流水号: {}", result.getPlatformRequestId());
                }

                // 更新发票号
                if (result.getInvoiceNo() != null && (currentInvoiceNo == null || "PENDING".equals(currentInvoiceNo))) {
                    updateRecord.setInvoiceNo(result.getInvoiceNo());
                    record.setInvoiceNo(result.getInvoiceNo());
                }

                // 更新发票金额
                if (result.getInvoiceAmount() != null) {
                    updateRecord.setInvoiceAmount(result.getInvoiceAmount());
                    record.setInvoiceAmount(result.getInvoiceAmount());
                }

                // 更新PDF地址
                if (result.getPdfUrl() != null) {
                    updateRecord.setPdfUrl(result.getPdfUrl());
                    record.setPdfUrl(result.getPdfUrl());
                }

                // 更新OFD地址
                if (result.getOfdUrl() != null) {
                    updateRecord.setOfdUrl(result.getOfdUrl());
                    record.setOfdUrl(result.getOfdUrl());
                }

                // 更新XML地址
                if (result.getXmlUrl() != null) {
                    updateRecord.setXmlUrl(result.getXmlUrl());
                    record.setXmlUrl(result.getXmlUrl());
                }

                // 更新二维码
                if (result.getQrCode() != null) {
                    updateRecord.setQrCode(result.getQrCode());
                    record.setQrCode(result.getQrCode());
                }

                // 更新数电票号码
                if (result.getElecInvoiceNumber() != null) {
                    updateRecord.setElecInvoiceNumber(result.getElecInvoiceNumber());
                    record.setElecInvoiceNumber(result.getElecInvoiceNumber());
                }

                // 更新发票日期
                if (result.getInvoiceDate() != null) {
                    try {
                        LocalDateTime invoiceDate = LocalDateTime.parse(result.getInvoiceDate(),
                                DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
                        updateRecord.setInvoiceDate(invoiceDate);
                        record.setInvoiceDate(invoiceDate);
                    } catch (Exception e) {
                        log.warn("解析发票日期失败: {}", result.getInvoiceDate());
                    }
                }

                // 如果发票已完成，更新状态
                if (isCompleted) {
                    updateRecord.setStatus("ACTIVE");
                    record.setStatus("ACTIVE");
                    log.info("发票已完成，状态更新为 ACTIVE");
                }

                recordMapper.updateById(updateRecord);
                log.info("发票记录已更新: invoiceNo={}, pdfUrl={}, ofdUrl={}, xmlUrl={}",
                        result.getInvoiceNo(), result.getPdfUrl(), result.getOfdUrl(), result.getXmlUrl());
            } else {
                log.info("无需更新发票记录: recordInvoiceNo已存在 或 resultInvoiceNo为空");
            }

            // 组装返回数据
            Map<String, Object> data = new HashMap<>();
            data.put("record", record);

            // 关联查询商户开票信息
            if (record.getRequestId() != null) {
                BillInvoiceRequest request = requestMapper.selectById(record.getRequestId());
                if (request != null) {
                    // 查询关联的账单明细
                    List<BillInvoiceRequestItem> items = requestItemMapper.selectList(
                            new LambdaQueryWrapper<BillInvoiceRequestItem>()
                                    .eq(BillInvoiceRequestItem::getRequestId, record.getRequestId())
                    );

                    List<Long> billIds = new ArrayList<Long>();
                    for (BillInvoiceRequestItem item : items) {
                        if (item.getBillId() != null) {
                            billIds.add(item.getBillId());
                        }
                    }

                    List<Map<String, Object>> billItems = new ArrayList<Map<String, Object>>();
                    if (!billIds.isEmpty()) {
                        List<ContractPaymentPlan> bills = paymentPlanMapper.selectBatchIds(billIds);
                        for (ContractPaymentPlan bill : bills) {
                            Map<String, Object> billItem = new HashMap<String, Object>();
                            billItem.put("billId", bill.getId());
                            billItem.put("billNo", bill.getBillNo());
                            billItem.put("amount", bill.getPlanAmount());
                            billItems.add(billItem);
                        }
                    }

                    // 将 billItems 放入 request 对象中
                    Map<String, Object> requestWithItems = new HashMap<String, Object>();
                    requestWithItems.put("id", request.getId());
                    requestWithItems.put("requestNo", request.getRequestNo());
                    requestWithItems.put("totalAmount", request.getTotalAmount());
                    requestWithItems.put("status", request.getStatus());
                    requestWithItems.put("billItems", billItems);

                    data.put("request", requestWithItems);

                    if (request.getMerchantId() != null) {
                        // 查询商户默认开票信息
                        MerchantInvoiceInfo invoiceInfo = merchantInvoiceInfoMapper.selectOne(
                            new LambdaQueryWrapper<MerchantInvoiceInfo>()
                                .eq(MerchantInvoiceInfo::getMerchantId, request.getMerchantId())
                                .eq(MerchantInvoiceInfo::getIsDefault, 1)
                                .last("LIMIT 1")
                        );
                        // 如果没有默认的，获取第一个启用的
                        if (invoiceInfo == null) {
                            invoiceInfo = merchantInvoiceInfoMapper.selectOne(
                                new LambdaQueryWrapper<MerchantInvoiceInfo>()
                                    .eq(MerchantInvoiceInfo::getMerchantId, request.getMerchantId())
                                    .eq(MerchantInvoiceInfo::getStatus, 1)
                                    .orderByAsc(MerchantInvoiceInfo::getId)
                                    .last("LIMIT 1")
                            );
                        }
                        data.put("invoiceInfo", invoiceInfo);
                    }
                }
            }

            log.info("查询发票状态完成: recordId={}, 返回状态={}, invoiceNo={}",
                    recordId, record.getStatus(), record.getInvoiceNo());

            return Result.success(data);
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
            // 使用显式查询获取所有字段
            BillInvoiceRecord record = recordMapper.selectRecordWithAllFields(recordId);
            if (record == null) {
                return Result.error("发票记录不存在");
            }
            log.info("红冲查询到记录: recordId={}, invoiceNo={}, status={}", recordId, record.getInvoiceNo(), record.getStatus());

            // 如果发票号为空但有平台流水号，先查询平台补全发票信息
            if (record.getInvoiceNo() == null && StrUtil.isNotBlank(record.getPlatformRequestId())) {
                log.info("发票号为空，尝试从平台查询补全: platformRequestId={}", record.getPlatformRequestId());
                try {
                    InvoiceResult queryResult = platformRouter.getActivePlatform().queryDetail(record.getPlatformRequestId());
                    if (queryResult.isSuccess() && StrUtil.isNotBlank(queryResult.getInvoiceNo())) {
                        log.info("查询到发票号: invoiceNo={}", queryResult.getInvoiceNo());
                        BillInvoiceRecord updateRecord = new BillInvoiceRecord();
                        updateRecord.setId(recordId);
                        updateRecord.setInvoiceNo(queryResult.getInvoiceNo());
                        updateRecord.setStatus("ACTIVE");
                        if (StrUtil.isNotBlank(queryResult.getElecInvoiceNumber())) {
                            updateRecord.setElecInvoiceNumber(queryResult.getElecInvoiceNumber());
                        }
                        recordMapper.updateById(updateRecord);
                        record.setInvoiceNo(queryResult.getInvoiceNo());
                        record.setStatus("ACTIVE");
                        if (StrUtil.isNotBlank(queryResult.getElecInvoiceNumber())) {
                            record.setElecInvoiceNumber(queryResult.getElecInvoiceNumber());
                        }
                    }
                } catch (Exception e) {
                    log.warn("查询平台发票信息失败: {}", e.getMessage());
                }
            }

            if (record.getInvoiceNo() == null) {
                log.error("发票号码为空！recordId={}, 完整记录={}", recordId, record);
                return Result.error("发票尚未开具完成，请先刷新状态后再试");
            }

            if (!"ACTIVE".equals(record.getStatus()) && !"PROCESSING".equals(record.getStatus())) {
                return Result.error("发票状态不允许红冲");
            }

            // 构造红冲指令
            RedFlushCommand command = new RedFlushCommand();
            command.setOriginalInvoiceNo(record.getInvoiceNo());
            // 百望青云红冲需要原始订单号来查找原蓝票
            command.setOriginalOrderNo(record.getPlatformBillNo());
            // 数电票红冲：优先使用存储的数电发票号码（elecInvoiceNumber），其次使用发票号码
            String elecInvoiceNumber = StrUtil.isNotBlank(record.getElecInvoiceNumber())
                    ? record.getElecInvoiceNumber()
                    : record.getInvoiceNo();
            command.setElecInvoiceNumber(elecInvoiceNumber);
            command.setReason(reason);
            command.setBillNo("RED-" + record.getRecordNo());
            command.setInvoiceType(record.getInvoiceType());
            command.setPlatformRequestId(record.getPlatformRequestId());
            command.setBuyerName(record.getBuyerName());
            // 从原始申请单获取购方税号和备注
            if (record.getRequestId() != null) {
                BillInvoiceRequest req = requestMapper.selectById(record.getRequestId());
                if (req != null) {
                    if (StrUtil.isNotBlank(req.getBuyerTaxNo())) {
                        command.setBuyerTaxNo(req.getBuyerTaxNo());
                    }
                    // 使用原始申请单的备注作为红字发票的备注
                    if (StrUtil.isNotBlank(req.getRemark())) {
                        command.setRemark(req.getRemark());
                    }
                }
            }
            log.info("红冲指令参数: recordId={}, invoiceNo={}, originalOrderNo={}, platformRequestId={}, buyerName={}, buyerTaxNo={}, remark={}",
                    recordId, record.getInvoiceNo(), record.getPlatformBillNo(), record.getPlatformRequestId(), record.getBuyerName(), command.getBuyerTaxNo(), command.getRemark());

            // 调用红冲接口
            InvoiceResult result = platformRouter.getActivePlatform().redFlush(command);

            if (result.isSuccess()) {
                // 1. 更新原蓝票状态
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

                // 2. 创建红字发票记录，保存所有返回信息
                BillInvoiceRecord redInvoice = new BillInvoiceRecord();
                redInvoice.setRecordNo("RED-" + record.getRecordNo());
                redInvoice.setRequestId(record.getRequestId());
                redInvoice.setPlatform(record.getPlatform());

                // 红票订单号：优先使用百望青云返回的 redOrderNo，否则使用 RED-前缀+原蓝票订单号
                String redOrderNo = result.getRawData() != null && result.getRawData().get("redOrderNo") != null
                        ? result.getRawData().get("redOrderNo").toString() : null;
                if (StrUtil.isNotBlank(redOrderNo)) {
                    redInvoice.setPlatformBillNo(redOrderNo);
                    log.info("红票订单号使用百望青云返回的 redOrderNo: {}", redOrderNo);
                } else {
                    redInvoice.setPlatformBillNo("RED-" + record.getPlatformBillNo());
                    log.info("红票订单号使用 RED-前缀+原蓝票订单号: RED-{}", record.getPlatformBillNo());
                }

                redInvoice.setBuyerName(record.getBuyerName());
                redInvoice.setBuyerEmail(record.getBuyerEmail());
                redInvoice.setInvoiceType(record.getInvoiceType());
                redInvoice.setStatus("RED_INVOICE"); // 红字发票状态

                // 保存红冲返回的发票信息
                if (StrUtil.isNotBlank(result.getInvoiceNo())) {
                    redInvoice.setInvoiceNo(result.getInvoiceNo());
                }
                if (StrUtil.isNotBlank(result.getElecInvoiceNumber())) {
                    redInvoice.setElecInvoiceNumber(result.getElecInvoiceNumber());
                }
                if (StrUtil.isNotBlank(result.getPlatformRequestId())) {
                    redInvoice.setPlatformRequestId(result.getPlatformRequestId());
                } else {
                    // 如果没有流水号，尝试从 rawData 中获取 redSerialNo
                    String redSerialNo = result.getRawData() != null && result.getRawData().get("redSerialNo") != null
                            ? result.getRawData().get("redSerialNo").toString() : null;
                    if (StrUtil.isNotBlank(redSerialNo)) {
                        redInvoice.setPlatformRequestId(redSerialNo);
                        log.info("红票流水号使用百望青云返回的 redSerialNo: {}", redSerialNo);
                    }
                }
                // PDF/OFD/XML 文件地址
                if (StrUtil.isNotBlank(result.getPdfUrl())) {
                    redInvoice.setPdfUrl(result.getPdfUrl());
                }
                if (StrUtil.isNotBlank(result.getOfdUrl())) {
                    redInvoice.setOfdUrl(result.getOfdUrl());
                }
                if (StrUtil.isNotBlank(result.getXmlUrl())) {
                    redInvoice.setXmlUrl(result.getXmlUrl());
                }
                if (StrUtil.isNotBlank(result.getQrCode())) {
                    redInvoice.setQrCode(result.getQrCode());
                }
                if (StrUtil.isNotBlank(result.getInvoiceCode())) {
                    redInvoice.setInvoiceCode(result.getInvoiceCode());
                }
                if (StrUtil.isNotBlank(result.getInvoiceSerialNo())) {
                    redInvoice.setInvoiceSerialNo(result.getInvoiceSerialNo());
                }
                // 金额 - 红字金额为负数
                if (result.getInvoiceAmount() != null) {
                    redInvoice.setInvoiceAmount(result.getInvoiceAmount().negate());
                } else if (record.getInvoiceAmount() != null) {
                    // 如果百望没有返回金额，使用原蓝票金额的负数
                    redInvoice.setInvoiceAmount(record.getInvoiceAmount().negate());
                }
                if (result.getExTaxAmount() != null) {
                    redInvoice.setExTaxAmount(result.getExTaxAmount().negate());
                }
                if (result.getTaxAmount() != null) {
                    redInvoice.setTaxAmount(result.getTaxAmount().negate());
                }
                // 开票日期
                if (StrUtil.isNotBlank(result.getInvoiceDate())) {
                    try {
                        redInvoice.setInvoiceDate(LocalDateTime.parse(result.getInvoiceDate() + " 00:00:00",
                                DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
                    } catch (Exception e) {
                        log.warn("解析红字发票日期失败: {}", result.getInvoiceDate());
                        // 使用当前日期
                        redInvoice.setInvoiceDate(LocalDateTime.now());
                    }
                } else {
                    // 如果没有返回日期，使用当前日期
                    redInvoice.setInvoiceDate(LocalDateTime.now());
                }

                // 关联原蓝票
                redInvoice.setOriginalRecordId(recordId);
                redInvoice.setRedFlushReason(reason);
                redInvoice.setRedFlushTime(LocalDateTime.now());
                try {
                    redInvoice.setRedFlushBy(SecurityUtils.getCurrentUsername());
                    redInvoice.setCreateBy(SecurityUtils.getCurrentUsername());
                    redInvoice.setUpdateBy(SecurityUtils.getCurrentUsername());
                } catch (Exception e) {
                    redInvoice.setRedFlushBy("system");
                    redInvoice.setCreateBy("system");
                    redInvoice.setUpdateBy("system");
                }
                redInvoice.setCreateTime(LocalDateTime.now());
                redInvoice.setUpdateTime(LocalDateTime.now());
                redInvoice.setDeleted(0);

                recordMapper.insert(redInvoice);

                log.info("发票红冲成功: recordId={}, invoiceNo={}, 红字发票ID={}, 红字发票号={}",
                        recordId, record.getInvoiceNo(), redInvoice.getId(), redInvoice.getInvoiceNo());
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
            // 使用显式查询获取所有字段
            BillInvoiceRecord record = recordMapper.selectRecordWithAllFields(recordId);
            if (record == null) {
                return Result.error("发票记录不存在");
            }

            // 校验邮箱
            String targetEmail = StrUtil.isNotBlank(buyerEmail) ? buyerEmail : record.getBuyerEmail();
            if (StrUtil.isBlank(targetEmail)) {
                return Result.error("请提供接收邮箱地址");
            }

            // 邮箱格式校验
            String emailRegex = "^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$";
            if (!targetEmail.matches(emailRegex)) {
                return Result.error("邮箱格式不正确");
            }

            // 发票金额格式化
            String amountStr = record.getInvoiceAmount() != null
                    ? String.format("%.2f", record.getInvoiceAmount())
                    : "-";

            // 发票日期格式化
            String dateStr = record.getInvoiceDate() != null
                    ? record.getInvoiceDate().format(DateTimeFormatter.ofPattern("yyyy-MM-dd"))
                    : "-";

            // 调用邮件服务发送
            boolean sent = emailService.sendInvoiceDeliveryEmail(
                    targetEmail,
                    record.getBuyerName(),
                    record.getInvoiceNo(),
                    dateStr,
                    amountStr,
                    record.getPdfUrl(),
                    record.getOfdUrl(),
                    record.getXmlUrl()
            );

            if (sent) {
                log.info("发票补推邮件发送成功: recordId={}, email={}, invoiceNo={}", recordId, targetEmail, record.getInvoiceNo());
                return Result.success();
            } else {
                log.warn("发票补推邮件发送失败（邮件服务可能未配置）: recordId={}, email={}", recordId, targetEmail);
                return Result.error("邮件发送失败，请检查邮件服务配置");
            }
        } catch (Exception e) {
            log.error("补推邮件失败: recordId={}", recordId, e);
            return Result.error("补推失败: " + e.getMessage());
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

    @Override
    public Result<Map<String, Object>> getRecordSummary() {
        try {
            Map<String, Object> summary = new HashMap<>();

            // 本月开票金额
            LocalDateTime firstDayOfMonth = LocalDateTime.now()
                    .withDayOfMonth(1)
                    .withHour(0)
                    .withMinute(0)
                    .withSecond(0)
                    .withNano(0);
            BigDecimal monthlyAmount = recordMapper.selectMonthlyAmount(firstDayOfMonth);
            summary.put("monthlyAmount", monthlyAmount != null ? monthlyAmount : BigDecimal.ZERO);

            // 总开票数量
            Long totalCount = recordMapper.selectCount(
                    new LambdaQueryWrapper<BillInvoiceRecord>()
                            .eq(BillInvoiceRecord::getDeleted, 0)
                            .eq(BillInvoiceRecord::getStatus, "ACTIVE")
            );
            summary.put("totalCount", totalCount != null ? totalCount : 0L);

            // 专票数量（invoiceType = 2）
            Long specialCount = recordMapper.selectCount(
                    new LambdaQueryWrapper<BillInvoiceRecord>()
                            .eq(BillInvoiceRecord::getDeleted, 0)
                            .eq(BillInvoiceRecord::getStatus, "ACTIVE")
                            .eq(BillInvoiceRecord::getInvoiceType, "2")
            );
            summary.put("specialCount", specialCount != null ? specialCount : 0L);

            // 普票数量（invoiceType = 1）
            Long ordinaryCount = recordMapper.selectCount(
                    new LambdaQueryWrapper<BillInvoiceRecord>()
                            .eq(BillInvoiceRecord::getDeleted, 0)
                            .eq(BillInvoiceRecord::getStatus, "ACTIVE")
                            .eq(BillInvoiceRecord::getInvoiceType, "1")
            );
            summary.put("ordinaryCount", ordinaryCount != null ? ordinaryCount : 0L);

            return Result.success(summary);
        } catch (Exception e) {
            log.error("获取发票记录汇总失败", e);
            return Result.error("获取汇总失败: " + e.getMessage());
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

    @Override
    public Result<Map<String, Object>> getAllSummary() {
        try {
            Map<String, Object> summary = new HashMap<String, Object>();

            // 1. 待开票数量（PENDING状态的申请）
            Long pendingCount = requestMapper.selectCount(
                    new LambdaQueryWrapper<BillInvoiceRequest>()
                            .eq(BillInvoiceRequest::getDeleted, 0)
                            .eq(BillInvoiceRequest::getStatus, "PENDING")
            );
            summary.put("pendingCount", pendingCount != null ? pendingCount : 0L);

            // 2. 开票中数量（PROCESSING状态的发票记录）
            Long processingCount = recordMapper.selectCount(
                    new LambdaQueryWrapper<BillInvoiceRecord>()
                            .eq(BillInvoiceRecord::getDeleted, 0)
                            .eq(BillInvoiceRecord::getStatus, "PROCESSING")
            );
            summary.put("processingCount", processingCount != null ? processingCount : 0L);

            // 3. 已完成数量（DONE 或 ISSUED 状态的申请）
            Long doneCount = requestMapper.selectCount(
                    new LambdaQueryWrapper<BillInvoiceRequest>()
                            .eq(BillInvoiceRequest::getDeleted, 0)
                            .in(BillInvoiceRequest::getStatus, "DONE", "ISSUED")
            );
            summary.put("doneCount", doneCount != null ? doneCount : 0L);

            // 4. 本月开票金额（本月内开票成功的发票金额）
            LocalDateTime firstDayOfMonth = LocalDateTime.now()
                    .withDayOfMonth(1)
                    .withHour(0)
                    .withMinute(0)
                    .withSecond(0)
                    .withNano(0);
            BigDecimal monthlyAmount = recordMapper.selectMonthlyAmount(firstDayOfMonth);
            summary.put("monthlyAmount", monthlyAmount != null ? monthlyAmount : BigDecimal.ZERO);

            // 5. 专票数量（invoiceType = 2 且状态为 ACTIVE）
            Long specialCount = recordMapper.selectCount(
                    new LambdaQueryWrapper<BillInvoiceRecord>()
                            .eq(BillInvoiceRecord::getDeleted, 0)
                            .eq(BillInvoiceRecord::getStatus, "ACTIVE")
                            .eq(BillInvoiceRecord::getInvoiceType, "2")
            );
            summary.put("specialCount", specialCount != null ? specialCount : 0L);

            // 6. 普票数量（invoiceType = 1 且状态为 ACTIVE）
            Long ordinaryCount = recordMapper.selectCount(
                    new LambdaQueryWrapper<BillInvoiceRecord>()
                            .eq(BillInvoiceRecord::getDeleted, 0)
                            .eq(BillInvoiceRecord::getStatus, "ACTIVE")
                            .eq(BillInvoiceRecord::getInvoiceType, "1")
            );
            summary.put("ordinaryCount", ordinaryCount != null ? ordinaryCount : 0L);

            // 7. 红票数量（RED_INVOICE 状态的发票记录）
            Long redInvoiceCount = recordMapper.selectCount(
                    new LambdaQueryWrapper<BillInvoiceRecord>()
                            .eq(BillInvoiceRecord::getDeleted, 0)
                            .eq(BillInvoiceRecord::getStatus, "RED_INVOICE")
            );
            summary.put("redInvoiceCount", redInvoiceCount != null ? redInvoiceCount : 0L);

            return Result.success(summary);
        } catch (Exception e) {
            log.error("获取发票管理汇总失败", e);
            return Result.error("获取汇总失败: " + e.getMessage());
        }
    }

    @Override
    public Result<Page<Map<String, Object>>> getAllList(Integer page, Integer size, String status,
                                                         String merchantName, String invoiceNo, String invoiceType,
                                                         String startDate, String endDate) {
        try {
            Page<Map<String, Object>> pageInfo = new Page<Map<String, Object>>(page, size);

            List<Map<String, Object>> allRecords = new ArrayList<Map<String, Object>>();

            // 日期筛选条件
            LocalDateTime startDateTime = null;
            LocalDateTime endDateTime = null;
            if (StrUtil.isNotBlank(startDate)) {
                startDateTime = LocalDateTime.parse(startDate + " 00:00:00", DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
            }
            if (StrUtil.isNotBlank(endDate)) {
                endDateTime = LocalDateTime.parse(endDate + " 23:59:59", DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
            }

            // 如果状态为空或为 PENDING/PROCESSING/DONE，从申请表查
            if (StrUtil.isBlank(status) || "PENDING".equals(status) || "PROCESSING".equals(status) || "DONE".equals(status)) {
                LambdaQueryWrapper<BillInvoiceRequest> requestWrapper = new LambdaQueryWrapper<BillInvoiceRequest>();
                requestWrapper.eq(BillInvoiceRequest::getDeleted, 0);

                if (StrUtil.isNotBlank(status)) {
                    requestWrapper.eq(BillInvoiceRequest::getStatus, status);
                } else {
                    // 默认不查 FAILED 状态
                    requestWrapper.ne(BillInvoiceRequest::getStatus, "FAILED");
                }

                if (StrUtil.isNotBlank(merchantName)) {
                    requestWrapper.like(BillInvoiceRequest::getMerchantName, merchantName);
                }

                // 日期筛选
                if (startDateTime != null) {
                    requestWrapper.ge(BillInvoiceRequest::getCreateTime, startDateTime);
                }
                if (endDateTime != null) {
                    requestWrapper.le(BillInvoiceRequest::getCreateTime, endDateTime);
                }

                requestWrapper.orderByDesc(BillInvoiceRequest::getCreateTime);

                List<BillInvoiceRequest> requests = requestMapper.selectList(requestWrapper);

                for (BillInvoiceRequest req : requests) {
                    Map<String, Object> item = new HashMap<String, Object>();
                    item.put("id", req.getId());
                    item.put("requestId", req.getId());
                    item.put("requestNo", req.getRequestNo());
                    item.put("invoiceNo", null);
                    item.put("merchantName", req.getMerchantName());
                    item.put("totalAmount", req.getTotalAmount());
                    item.put("invoiceType", null);
                    item.put("buyerName", req.getBuyerName());
                    item.put("status", req.getStatus());
                    item.put("createTime", req.getCreateTime() != null
                            ? req.getCreateTime().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")) : null);
                    item.put("pdfUrl", null);
                    item.put("recordId", null);

                    // 查关联的发票记录（如果有）
                    if ("DONE".equals(req.getStatus()) || "PROCESSING".equals(req.getStatus()) || "ISSUED".equals(req.getStatus()) || "ACTIVE".equals(req.getStatus())) {
                        BillInvoiceRecord record = recordMapper.selectOne(
                                new LambdaQueryWrapper<BillInvoiceRecord>()
                                        .eq(BillInvoiceRecord::getRequestId, req.getId())
                                        .eq(BillInvoiceRecord::getDeleted, 0)
                                        .last("LIMIT 1")
                        );
                        log.info("查询关联发票记录: requestId={}, found={}, recordId={}",
                                req.getId(), record != null, record != null ? record.getId() : null);
                        if (record != null) {
                            // 使用显式查询获取所有字段（绕过可能的映射问题）
                            BillInvoiceRecord fullRecord = recordMapper.selectRecordWithAllFields(record.getId());
                            log.info("显式查询记录: recordId={}, invoiceNo={}, invoiceType={}",
                                    fullRecord.getId(), fullRecord.getInvoiceNo(), fullRecord.getInvoiceType());
                            item.put("recordId", fullRecord.getId());
                            item.put("invoiceNo", fullRecord.getInvoiceNo());
                            item.put("pdfUrl", fullRecord.getPdfUrl());
                            item.put("invoiceAmount", fullRecord.getInvoiceAmount());
                            item.put("invoiceType", fullRecord.getInvoiceType());
                            log.info("设置发票信息到item: recordId={}, invoiceNo={}", item.get("recordId"), item.get("invoiceNo"));
                            if ("PROCESSING".equals(req.getStatus())) {
                                item.put("status", fullRecord.getStatus());
                            }
                        }
                    }

                    // 发票号筛选
                    if (StrUtil.isNotBlank(invoiceNo)) {
                        String invNo = (String) item.get("invoiceNo");
                        if (invNo == null || !invNo.contains(invoiceNo)) {
                            continue;
                        }
                    }

                    // 发票类型筛选
                    if (StrUtil.isNotBlank(invoiceType)) {
                        String invType = (String) item.get("invoiceType");
                        if (invType == null || !invoiceType.equals(invType)) {
                            continue;
                        }
                    }

                    allRecords.add(item);
                }
            }

            // 如果状态为空或为 RED_FLUSHED/RED_INVOICE，从发票记录表查红冲相关记录
            if (StrUtil.isBlank(status) || "RED_FLUSHED".equals(status) || "RED_INVOICE".equals(status)) {
                LambdaQueryWrapper<BillInvoiceRecord> recordWrapper = new LambdaQueryWrapper<BillInvoiceRecord>();
                recordWrapper.eq(BillInvoiceRecord::getDeleted, 0);

                if (StrUtil.isNotBlank(status)) {
                    // RED_FLUSHED 查已红冲的蓝票，RED_INVOICE 查红字发票
                    recordWrapper.eq(BillInvoiceRecord::getStatus, status);
                } else {
                    // 状态为空时，同时查 RED_FLUSHED 和 RED_INVOICE
                    recordWrapper.in(BillInvoiceRecord::getStatus, "RED_FLUSHED", "RED_INVOICE");
                }

                if (StrUtil.isNotBlank(invoiceNo)) {
                    recordWrapper.like(BillInvoiceRecord::getInvoiceNo, invoiceNo);
                }

                if (StrUtil.isNotBlank(invoiceType)) {
                    recordWrapper.eq(BillInvoiceRecord::getInvoiceType, invoiceType);
                }

                // 日期筛选
                if (StrUtil.isNotBlank(startDate)) {
                    LocalDate start = LocalDate.parse(startDate);
                    if (start != null) {
                        recordWrapper.ge(BillInvoiceRecord::getCreateTime, start.atStartOfDay());
                    }
                }
                if (StrUtil.isNotBlank(endDate)) {
                    LocalDate end = LocalDate.parse(endDate);
                    if (end != null) {
                        recordWrapper.le(BillInvoiceRecord::getCreateTime, end.atTime(23, 59, 59));
                    }
                }

                recordWrapper.orderByDesc(BillInvoiceRecord::getCreateTime);

                List<BillInvoiceRecord> records = recordMapper.selectList(recordWrapper);
                log.info("第二个查询块返回记录数: {}, 状态分布: RED_FLUSHED={}, RED_INVOICE={}",
                        records.size(),
                        records.stream().filter(r -> "RED_FLUSHED".equals(r.getStatus())).count(),
                        records.stream().filter(r -> "RED_INVOICE".equals(r.getStatus())).count());

                for (BillInvoiceRecord rec : records) {
                    // 注意：RED_INVOICE（红票）是独立记录，不应该被跳过
                    // 只有非 RED_FLUSHED 且非 RED_INVOICE 的记录才检查是否重复
                    if (!"RED_FLUSHED".equals(rec.getStatus()) && !"RED_INVOICE".equals(rec.getStatus()) && rec.getRequestId() != null) {
                        boolean alreadyIncluded = false;
                        for (Map<String, Object> existing : allRecords) {
                            if (rec.getRequestId().equals(existing.get("requestId"))) {
                                alreadyIncluded = true;
                                break;
                            }
                        }
                        if (alreadyIncluded) continue;
                    }

                    Map<String, Object> item = new HashMap<String, Object>();
                    item.put("id", rec.getId());
                    item.put("recordId", rec.getId());
                    item.put("requestId", rec.getRequestId());

                    // 红字发票（RED_INVOICE）显示自己的记录编号，已红冲蓝票（RED_FLUSHED）显示原申请编号
                    BillInvoiceRequest linkedReq = rec.getRequestId() != null
                            ? requestMapper.selectById(rec.getRequestId()) : null;
                    if ("RED_INVOICE".equals(rec.getStatus())) {
                        // 红票显示自己的记录编号
                        item.put("requestNo", rec.getRecordNo());
                        // 红票的发票号优先显示数电票号码
                        item.put("invoiceNo", StrUtil.isNotBlank(rec.getElecInvoiceNumber())
                                ? rec.getElecInvoiceNumber() : rec.getInvoiceNo());
                    } else {
                        // 已红冲蓝票显示原申请编号
                        item.put("requestNo", linkedReq != null ? linkedReq.getRequestNo() : rec.getRecordNo());
                        item.put("invoiceNo", rec.getInvoiceNo());
                    }

                    // 商户名称：优先从关联申请单获取，其次从发票抬头获取
                    String merchantNameValue = linkedReq != null ? linkedReq.getMerchantName() : null;
                    if (StrUtil.isBlank(merchantNameValue)) {
                        merchantNameValue = rec.getBuyerName();
                    }
                    item.put("merchantName", merchantNameValue);
                    item.put("totalAmount", rec.getInvoiceAmount());
                    item.put("invoiceAmount", rec.getInvoiceAmount());
                    item.put("invoiceType", rec.getInvoiceType());
                    item.put("buyerName", rec.getBuyerName());
                    item.put("status", rec.getStatus());
                    item.put("createTime", rec.getCreateTime() != null
                            ? rec.getCreateTime().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")) : null);
                    item.put("pdfUrl", rec.getPdfUrl());

                    // 商户名称筛选
                    if (StrUtil.isNotBlank(merchantName)) {
                        String mName = (String) item.get("merchantName");
                        if (mName == null || !mName.contains(merchantName)) {
                            continue;
                        }
                    }

                    // 调试日志：打印红票记录的返回数据
                    if ("RED_INVOICE".equals(rec.getStatus())) {
                        log.info("红票列表数据: recordNo={}, requestNo={}, invoiceNo={}, elecInvoiceNumber={}, status={}",
                                rec.getRecordNo(), item.get("requestNo"), item.get("invoiceNo"),
                                rec.getElecInvoiceNumber(), rec.getStatus());
                    }
                    allRecords.add(item);
                }
            }

            // 调试日志：打印返回的总记录数
            log.info("getAllList 返回记录数: {}, 其中RED_INVOICE记录: {}",
                    allRecords.size(),
                    allRecords.stream().filter(r -> "RED_INVOICE".equals(r.get("status"))).count());

            // 按时间排序
            allRecords.sort((a, b) -> {
                String timeA = (String) a.get("createTime");
                String timeB = (String) b.get("createTime");
                if (timeA == null && timeB == null) return 0;
                if (timeA == null) return 1;
                if (timeB == null) return -1;
                return timeB.compareTo(timeA); // 降序
            });

            // 分页
            int total = allRecords.size();
            int fromIndex = (page - 1) * size;
            int toIndex = Math.min(fromIndex + size, total);

            List<Map<String, Object>> pageRecords = fromIndex < total
                    ? allRecords.subList(fromIndex, toIndex)
                    : new ArrayList<Map<String, Object>>();

            pageInfo.setRecords(pageRecords);
            pageInfo.setTotal(total);

            return Result.success(pageInfo);
        } catch (Exception e) {
            log.error("获取发票管理列表失败", e);
            return Result.error("获取列表失败: " + e.getMessage());
        }
    }
}
