package com.mallmanagesystem.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.mallmanagesystem.common.BusinessException;
import com.mallmanagesystem.dto.BatchPaymentRegisterDTO;
import com.mallmanagesystem.dto.PaymentRecordAuditDTO;
import com.mallmanagesystem.dto.PaymentRecordSubmitDTO;
import com.mallmanagesystem.entity.*;
import java.util.List;
import com.mallmanagesystem.mapper.PaymentRecordBillMapper;
import com.mallmanagesystem.mapper.PaymentRecordMapper;
import com.mallmanagesystem.notification.NotificationHelper;
import com.mallmanagesystem.service.*;
import com.mallmanagesystem.util.SecurityUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentRecordServiceImpl extends ServiceImpl<PaymentRecordMapper, PaymentRecord> implements IPaymentRecordService {

    private final PaymentRecordBillMapper billMapper;
    private final IContractPaymentPlanService planService;
    private final IMerchantPrepaymentService prepaymentService;
    private final NotificationHelper notificationHelper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public PaymentRecord submit(PaymentRecordSubmitDTO dto) {
        if (dto.getMerchantId() == null) {
            throw BusinessException.badRequest("商户ID不能为空");
        }
        if (dto.getBillPayments() == null || dto.getBillPayments().isEmpty()) {
            throw BusinessException.badRequest("请选择至少一笔账单");
        }

        // 计算总金额
        BigDecimal totalAmount = dto.getBillPayments().stream()
                .map(item -> item.getPaidAmount() != null ? item.getPaidAmount() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal totalLateFee = dto.getBillPayments().stream()
                .map(item -> item.getLateFeeAmount() != null ? item.getLateFeeAmount() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        // 获取商户名称
        String merchantName = null;
        if (!dto.getBillPayments().isEmpty()) {
            Long planId = dto.getBillPayments().get(0).getPlanId();
            ContractPaymentPlan plan = planService.getById(planId);
            if (plan != null) {
                merchantName = plan.getMerchantName();
            }
        }

        // 创建收款记录
        PaymentRecord record = new PaymentRecord();
        record.setMerchantId(dto.getMerchantId());
        record.setMerchantName(merchantName);
        record.setPaymentDate(dto.getPaymentDate() != null ? LocalDate.parse(dto.getPaymentDate()) : LocalDate.now());
        record.setPaymentMethod(dto.getPaymentMethod());
        record.setBankReceiptNo(dto.getBankReceiptNo());
        record.setTotalAmount(totalAmount);
        record.setTotalOffsetAmount(dto.getTotalOffsetAmount() != null ? dto.getTotalOffsetAmount() : BigDecimal.ZERO);
        record.setTotalLateFee(totalLateFee);
        record.setRemark(dto.getRemark());
        record.setStatus("PENDING");
        record.setSubmitBy(SecurityUtils.getCurrentUsername());
        record.setSubmitTime(LocalDateTime.now());
        record.setDeleted(0);

        this.save(record);

        // 保存关联账单
        for (PaymentRecordSubmitDTO.BillPaymentItem item : dto.getBillPayments()) {
            if (item.getPaidAmount() == null || item.getPaidAmount().compareTo(BigDecimal.ZERO) <= 0) {
                continue;
            }
            ContractPaymentPlan plan = planService.getById(item.getPlanId());
            if (plan == null) {
                throw BusinessException.notFound("账单不存在: " + item.getPlanId());
            }

            PaymentRecordBill bill = new PaymentRecordBill();
            bill.setPaymentRecordId(record.getId());
            bill.setPlanId(item.getPlanId());
            bill.setBillNo(plan.getBillNo());
            bill.setPaidAmount(item.getPaidAmount());
            bill.setLateFeeAmount(item.getLateFeeAmount() != null ? item.getLateFeeAmount() : BigDecimal.ZERO);
            bill.setOffsetAmount(item.getOffsetAmount() != null ? item.getOffsetAmount() : BigDecimal.ZERO);
            bill.setPlanUpdateTime(item.getUpdateTime() != null ? LocalDateTime.parse(item.getUpdateTime()) : null);
            bill.setDeleted(0);

            billMapper.insert(bill);
        }

        log.info("收款登记已提交, recordId={}, merchantId={}, amount={}", record.getId(), dto.getMerchantId(), totalAmount);
        return record;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public PaymentRecord confirm(PaymentRecordAuditDTO dto) {
        PaymentRecord record = this.getById(dto.getRecordId());
        if (record == null || record.getDeleted() == 1) {
            throw BusinessException.notFound("收款记录不存在");
        }
        if (!"PENDING".equals(record.getStatus())) {
            throw BusinessException.badRequest("只有待审核状态的记录才能审核");
        }

        String batchNo = "BATCH-" + System.currentTimeMillis();
        String username = SecurityUtils.getCurrentUsername();

        // 1. 处理预收款冲抵
        if (record.getTotalOffsetAmount() != null && record.getTotalOffsetAmount().compareTo(BigDecimal.ZERO) > 0) {
            // 获取关联账单用于分配冲抵
            List<PaymentRecordBill> bills = billMapper.selectList(
                    new LambdaQueryWrapper<PaymentRecordBill>()
                            .eq(PaymentRecordBill::getPaymentRecordId, record.getId())
                            .eq(PaymentRecordBill::getDeleted, 0));

            // 转换为 BatchPaymentRegisterDTO.BillPaymentItem
            List<BatchPaymentRegisterDTO.BillPaymentItem> billPayments = new ArrayList<>();
            for (PaymentRecordBill bill : bills) {
                BatchPaymentRegisterDTO.BillPaymentItem item = new BatchPaymentRegisterDTO.BillPaymentItem();
                item.setPlanId(bill.getPlanId());
                item.setOffsetAmount(bill.getOffsetAmount());
                billPayments.add(item);
            }

            prepaymentService.deductForOffset(
                    record.getMerchantId(), record.getTotalOffsetAmount(), batchNo, billPayments,
                    record.getPaymentDate() != null ? record.getPaymentDate().toString() : null);
        }

        // 2. 更新每笔账单的收款金额
        List<PaymentRecordBill> bills = billMapper.selectList(
                new LambdaQueryWrapper<PaymentRecordBill>()
                        .eq(PaymentRecordBill::getPaymentRecordId, record.getId())
                        .eq(PaymentRecordBill::getDeleted, 0));

        for (PaymentRecordBill bill : bills) {
            BigDecimal totalForBill = bill.getPaidAmount() != null ? bill.getPaidAmount() : BigDecimal.ZERO;
            if (bill.getOffsetAmount() != null && bill.getOffsetAmount().compareTo(BigDecimal.ZERO) > 0) {
                totalForBill = totalForBill.add(bill.getOffsetAmount());
            }
            if (totalForBill.compareTo(BigDecimal.ZERO) <= 0) {
                continue;
            }
            // 调用原有的收款登记方法
            planService.registerPayment(bill.getPlanId(), totalForBill, bill.getLateFeeAmount());
        }

        // 3. 更新收款记录状态
        record.setStatus("CONFIRMED");
        record.setConfirmBy(username);
        record.setConfirmTime(LocalDateTime.now());
        this.updateById(record);

        log.info("收款记录已审核通过, recordId={}, confirmBy={}", record.getId(), username);
        return record;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public PaymentRecord reject(PaymentRecordAuditDTO dto) {
        PaymentRecord record = this.getById(dto.getRecordId());
        if (record == null || record.getDeleted() == 1) {
            throw BusinessException.notFound("收款记录不存在");
        }
        if (!"PENDING".equals(record.getStatus())) {
            throw BusinessException.badRequest("只有待审核状态的记录才能驳回");
        }

        record.setStatus("REJECTED");
        record.setConfirmBy(SecurityUtils.getCurrentUsername());
        record.setConfirmTime(LocalDateTime.now());
        record.setRejectReason(dto.getRemark());
        this.updateById(record);

        log.info("收款记录已驳回, recordId={}, reason={}", record.getId(), dto.getRemark());
        return record;
    }

    @Override
    public Page<PaymentRecord> getPage(Page<PaymentRecord> page, String status, Long merchantId, String periodMonth, String dateStart, String dateEnd) {
        LambdaQueryWrapper<PaymentRecord> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(PaymentRecord::getDeleted, 0);
        if (status != null && !status.isEmpty()) {
            wrapper.eq(PaymentRecord::getStatus, status);
        }
        if (merchantId != null) {
            wrapper.eq(PaymentRecord::getMerchantId, merchantId);
        }
        if (periodMonth != null && !periodMonth.isEmpty()) {
            // 账单周期筛选：查找关联账单周期包含该月的收款记录
            // 使用子查询筛选
            wrapper.inSql(PaymentRecord::getId,
                "SELECT DISTINCT payment_record_id FROM payment_record_bill WHERE plan_id IN " +
                "(SELECT id FROM contract_payment_plan WHERE DATE_FORMAT(period_start, '%Y-%m') = '" + periodMonth + "' " +
                "OR DATE_FORMAT(period_end, '%Y-%m') = '" + periodMonth + "')");
        }
        if (dateStart != null && !dateStart.isEmpty()) {
            wrapper.ge(PaymentRecord::getPaymentDate, LocalDate.parse(dateStart));
        }
        if (dateEnd != null && !dateEnd.isEmpty()) {
            wrapper.le(PaymentRecord::getPaymentDate, LocalDate.parse(dateEnd));
        }
        wrapper.orderByDesc(PaymentRecord::getCreateTime);
        return this.page(page, wrapper);
    }

    @Override
    public PaymentRecord getDetail(Long id) {
        return this.getById(id);
    }

    @Override
    public List<PaymentRecordBill> getBillsByRecordId(Long recordId) {
        return billMapper.selectList(
                new LambdaQueryWrapper<PaymentRecordBill>()
                        .eq(PaymentRecordBill::getPaymentRecordId, recordId)
                        .eq(PaymentRecordBill::getDeleted, 0));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public PaymentRecord update(Long id, PaymentRecordSubmitDTO dto) {
        PaymentRecord record = this.getById(id);
        if (record == null || record.getDeleted() == 1) {
            throw BusinessException.notFound("收款记录不存在");
        }
        if ("CONFIRMED".equals(record.getStatus())) {
            throw BusinessException.badRequest("已确认的记录不能修改");
        }

        // 计算总金额
        BigDecimal totalAmount = dto.getBillPayments().stream()
                .map(item -> item.getPaidAmount() != null ? item.getPaidAmount() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal totalLateFee = dto.getBillPayments().stream()
                .map(item -> item.getLateFeeAmount() != null ? item.getLateFeeAmount() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        // 更新收款记录
        record.setPaymentDate(dto.getPaymentDate() != null ? LocalDate.parse(dto.getPaymentDate()) : LocalDate.now());
        record.setPaymentMethod(dto.getPaymentMethod());
        record.setBankReceiptNo(dto.getBankReceiptNo());
        record.setTotalAmount(totalAmount);
        record.setTotalOffsetAmount(dto.getTotalOffsetAmount() != null ? dto.getTotalOffsetAmount() : BigDecimal.ZERO);
        record.setTotalLateFee(totalLateFee);
        record.setRemark(dto.getRemark());
        record.setStatus("PENDING"); // 重置为待审核
        this.updateById(record);

        // 删除旧的关联账单
        billMapper.delete(
                new LambdaQueryWrapper<PaymentRecordBill>()
                        .eq(PaymentRecordBill::getPaymentRecordId, id));

        // 保存新的关联账单
        for (PaymentRecordSubmitDTO.BillPaymentItem item : dto.getBillPayments()) {
            if (item.getPaidAmount() == null || item.getPaidAmount().compareTo(BigDecimal.ZERO) <= 0) {
                continue;
            }
            ContractPaymentPlan plan = planService.getById(item.getPlanId());
            if (plan == null) {
                throw BusinessException.notFound("账单不存在: " + item.getPlanId());
            }

            PaymentRecordBill bill = new PaymentRecordBill();
            bill.setPaymentRecordId(record.getId());
            bill.setPlanId(item.getPlanId());
            bill.setBillNo(plan.getBillNo());
            bill.setPaidAmount(item.getPaidAmount());
            bill.setLateFeeAmount(item.getLateFeeAmount() != null ? item.getLateFeeAmount() : BigDecimal.ZERO);
            bill.setOffsetAmount(item.getOffsetAmount() != null ? item.getOffsetAmount() : BigDecimal.ZERO);
            bill.setPlanUpdateTime(item.getUpdateTime() != null ? LocalDateTime.parse(item.getUpdateTime()) : null);
            bill.setDeleted(0);

            billMapper.insert(bill);
        }

        log.info("收款记录已更新, recordId={}", id);
        return record;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        PaymentRecord record = this.getById(id);
        if (record == null) {
            throw BusinessException.notFound("收款记录不存在");
        }
        if ("CONFIRMED".equals(record.getStatus())) {
            throw BusinessException.badRequest("已确认的记录不能删除");
        }
        this.removeById(id);
        log.info("收款记录已删除, recordId={}", id);
    }
}
