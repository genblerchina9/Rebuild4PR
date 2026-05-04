package com.mallmanagesystem.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.dto.PayableBillDTO;
import com.mallmanagesystem.dto.PaymentOutDTO;
import com.mallmanagesystem.dto.PaymentWriteOffDTO;
import com.mallmanagesystem.entity.Bill;
import com.mallmanagesystem.entity.PaymentRecord;
import com.mallmanagesystem.entity.PaymentRecordBill;
import com.mallmanagesystem.mapper.BillMapper;
import com.mallmanagesystem.mapper.PaymentRecordBillMapper;
import com.mallmanagesystem.mapper.PaymentRecordMapper;
import com.mallmanagesystem.service.IPaymentWriteOffService;
import com.mallmanagesystem.util.SecurityUtils;
import com.mallmanagesystem.vo.PayableBillVO;
import com.mallmanagesystem.vo.PaymentWriteOffVO;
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
public class PaymentWriteOffServiceImpl implements IPaymentWriteOffService {

    private final BillMapper billMapper;
    private final PaymentRecordMapper paymentRecordMapper;
    private final PaymentRecordBillMapper paymentRecordBillMapper;

    @Override
    public PageResult<PayableBillVO> getPayableBills(PayableBillDTO dto) {
        LambdaQueryWrapper<Bill> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Bill::getDeleted, 0)
                .eq(Bill::getDirection, "PAYABLE");

        if (dto.getBillSource() != null && !dto.getBillSource().isEmpty()) {
            wrapper.eq(Bill::getBillSource, dto.getBillSource());
        }
        if (dto.getStatus() != null && !dto.getStatus().isEmpty()) {
            wrapper.eq(Bill::getStatus, dto.getStatus());
        }
        if (dto.getStartDate() != null && !dto.getStartDate().isEmpty()) {
            wrapper.ge(Bill::getBillDate, LocalDate.parse(dto.getStartDate()));
        }
        if (dto.getEndDate() != null && !dto.getEndDate().isEmpty()) {
            wrapper.le(Bill::getBillDate, LocalDate.parse(dto.getEndDate()));
        }
        wrapper.orderByDesc(Bill::getCreateTime);

        List<Bill> bills = billMapper.selectList(wrapper);

        int total = bills.size();
        int start = (dto.getPageNum() - 1) * dto.getPageSize();
        int end = Math.min(start + dto.getPageSize(), total);
        List<Bill> pageData = start < total ? bills.subList(start, end) : new ArrayList<Bill>();

        List<PayableBillVO> voList = new ArrayList<PayableBillVO>();
        for (Bill bill : pageData) {
            PayableBillVO vo = convertToVO(bill);
            voList.add(vo);
        }

        return new PageResult<>(voList, (long) total, (long) dto.getPageSize(), (long) dto.getPageNum());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Long> createPaymentOut(PaymentOutDTO dto) {
        PaymentRecord record = new PaymentRecord();
        record.setDirection("OUT");
        record.setMerchantId(dto.getPartnerId());
        record.setPaymentDate(dto.getPaymentDate() != null ? LocalDate.parse(dto.getPaymentDate()) : LocalDate.now());
        record.setPaymentMethod(dto.getPaymentMethod());
        record.setBankReceiptNo(dto.getBankReceiptNo());
        record.setTotalAmount(dto.getTotalAmount());
        record.setTaxRate(dto.getTaxRate());
        record.setDeptId(dto.getDeptId());
        record.setRemark(dto.getRemark());
        record.setStatus("PENDING");

        if (dto.getTotalAmount() != null && dto.getTaxRate() != null && dto.getTaxRate().compareTo(BigDecimal.ZERO) > 0) {
            BigDecimal divisor = BigDecimal.ONE.add(dto.getTaxRate());
            record.setNetAmount(dto.getTotalAmount().divide(divisor, 2, BigDecimal.ROUND_HALF_UP));
            record.setTaxAmount(dto.getTotalAmount().subtract(record.getNetAmount()));
            record.setGrossAmount(dto.getTotalAmount());
        } else {
            record.setGrossAmount(dto.getTotalAmount());
            record.setNetAmount(dto.getTotalAmount());
            record.setTaxAmount(BigDecimal.ZERO);
        }

        paymentRecordMapper.insert(record);
        log.info("付款记录已创建，id={}, direction=OUT, amount={}", record.getId(), record.getTotalAmount());
        return Result.success(record.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Void> submitPaymentApproval(Long paymentRecordId) {
        PaymentRecord record = paymentRecordMapper.selectById(paymentRecordId);
        if (record == null) {
            return Result.error("付款记录不存在");
        }
        if (!"PENDING".equals(record.getStatus())) {
            return Result.error("仅待审核状态的付款记录可提交审批");
        }

        LambdaUpdateWrapper<PaymentRecord> wrapper = new LambdaUpdateWrapper<>();
        wrapper.eq(PaymentRecord::getId, paymentRecordId)
                .set(PaymentRecord::getStatus, "REVIEWING")
                .set(PaymentRecord::getSubmitBy, SecurityUtils.getCurrentUsername())
                .set(PaymentRecord::getSubmitTime, LocalDateTime.now());
        paymentRecordMapper.update(null, wrapper);

        log.info("付款记录已提交审批，id={}", paymentRecordId);
        return Result.success();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Void> confirmPayment(Long paymentRecordId) {
        PaymentRecord record = paymentRecordMapper.selectById(paymentRecordId);
        if (record == null) {
            return Result.error("付款记录不存在");
        }

        LambdaUpdateWrapper<PaymentRecord> wrapper = new LambdaUpdateWrapper<>();
        wrapper.eq(PaymentRecord::getId, paymentRecordId)
                .set(PaymentRecord::getStatus, "CONFIRMED")
                .set(PaymentRecord::getConfirmBy, SecurityUtils.getCurrentUsername())
                .set(PaymentRecord::getConfirmTime, LocalDateTime.now());
        paymentRecordMapper.update(null, wrapper);

        log.info("付款记录已确认，id={}", paymentRecordId);
        return Result.success();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<PaymentWriteOffVO> writeOff(PaymentWriteOffDTO dto) {
        PaymentRecord record = paymentRecordMapper.selectById(dto.getPaymentRecordId());
        if (record == null) {
            return Result.error("付款记录不存在");
        }
        if (!"CONFIRMED".equals(record.getStatus())) {
            return Result.error("仅已确认的付款记录可执行销账");
        }

        BigDecimal totalWriteOff = BigDecimal.ZERO;

        for (PaymentWriteOffDTO.WriteOffItem item : dto.getItems()) {
            Bill bill = billMapper.selectById(item.getBillId());
            if (bill == null) {
                return Result.error("账单不存在，id=" + item.getBillId());
            }
            if (!"PAYABLE".equals(bill.getDirection())) {
                return Result.error("仅应付账单可销账，id=" + item.getBillId());
            }

            PaymentRecordBill prb = new PaymentRecordBill();
            prb.setPaymentRecordId(dto.getPaymentRecordId());
            prb.setPlanId(item.getBillId());
            prb.setPaidAmount(item.getWriteOffAmount());
            prb.setPlanUpdateTime(bill.getUpdateTime());
            paymentRecordBillMapper.insert(prb);

            BigDecimal newPaidAmount = (bill.getPaidAmount() != null ? bill.getPaidAmount() : BigDecimal.ZERO)
                    .add(item.getWriteOffAmount());
            String newStatus = newPaidAmount.compareTo(bill.getGrossAmount()) >= 0 ? "PAID" : "PARTIAL";

            LambdaUpdateWrapper<Bill> billUpdate = new LambdaUpdateWrapper<>();
            billUpdate.eq(Bill::getId, item.getBillId())
                    .set(Bill::getPaidAmount, newPaidAmount)
                    .set(Bill::getPaidTime, newPaidAmount.compareTo(bill.getGrossAmount()) >= 0 ? LocalDateTime.now() : null)
                    .set(Bill::getStatus, newStatus);
            billMapper.update(null, billUpdate);

            totalWriteOff = totalWriteOff.add(item.getWriteOffAmount());
        }

        PaymentWriteOffVO vo = new PaymentWriteOffVO();
        vo.setPaymentRecordId(dto.getPaymentRecordId());
        vo.setTotalPaymentAmount(record.getTotalAmount());
        vo.setTotalWriteOffAmount(totalWriteOff);
        vo.setRemainingAmount(record.getTotalAmount().subtract(totalWriteOff));
        vo.setFullyWrittenOff(vo.getRemainingAmount().compareTo(BigDecimal.ZERO) <= 0);

        log.info("销账完成，paymentRecordId={}, writeOffTotal={}", dto.getPaymentRecordId(), totalWriteOff);
        return Result.success(vo);
    }

    @Override
    public Result<List<PayableBillVO>> getAvailableBillsForWriteOff(Long paymentRecordId) {
        PaymentRecord record = paymentRecordMapper.selectById(paymentRecordId);
        if (record == null) {
            return Result.error("付款记录不存在");
        }

        LambdaQueryWrapper<Bill> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Bill::getDeleted, 0)
                .eq(Bill::getDirection, "PAYABLE")
                .in(Bill::getStatus, "CONFIRMED", "PARTIAL")
                .eq(record.getMerchantId() != null, Bill::getPartnerId, record.getMerchantId())
                .orderByAsc(Bill::getCreateTime);

        List<Bill> bills = billMapper.selectList(wrapper);
        List<PayableBillVO> voList = new ArrayList<PayableBillVO>();
        for (Bill bill : bills) {
            voList.add(convertToVO(bill));
        }

        return Result.success(voList);
    }

    private PayableBillVO convertToVO(Bill bill) {
        PayableBillVO vo = new PayableBillVO();
        vo.setId(bill.getId());
        vo.setBillNo("BILL-" + bill.getId()); // Bill实体没有billNo字段，用ID构造
        vo.setDirection(bill.getDirection());
        vo.setBillSource(bill.getBillSource());
        vo.setPartnerId(bill.getPartnerId());
        vo.setDeptId(bill.getDeptId());
        vo.setGrossAmount(bill.getGrossAmount());
        vo.setNetAmount(bill.getNetAmount());
        vo.setTaxAmount(bill.getTaxAmount());
        vo.setPaidAmount(bill.getPaidAmount() != null ? bill.getPaidAmount() : BigDecimal.ZERO);
        vo.setUnpaidAmount(bill.getGrossAmount().subtract(vo.getPaidAmount()));
        vo.setStatus(bill.getStatus());
        vo.setBillDate(bill.getBillDate());
        vo.setDueDate(bill.getDueDate());
        vo.setContractId(bill.getContractId());
        vo.setCreateTime(bill.getCreateTime());
        return vo;
    }
}
