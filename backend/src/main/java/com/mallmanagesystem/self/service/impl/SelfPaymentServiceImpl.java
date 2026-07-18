package com.mallmanagesystem.self.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.entity.Bill;
import com.mallmanagesystem.entity.PaymentRecord;
import com.mallmanagesystem.mapper.BillMapper;
import com.mallmanagesystem.mapper.PaymentRecordMapper;
import com.mallmanagesystem.self.dto.SelfPaymentQueryDTO;
import com.mallmanagesystem.self.dto.SelfPaymentSubmitDTO;
import com.mallmanagesystem.self.service.ISelfPaymentService;
import com.mallmanagesystem.self.vo.SelfPaymentVO;
import com.mallmanagesystem.voucher.core.model.VoucherDraftParams;
import com.mallmanagesystem.voucher.core.model.VoucherEventType;
import com.mallmanagesystem.voucher.core.service.VoucherDraftHelper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class SelfPaymentServiceImpl implements ISelfPaymentService {

    private final PaymentRecordMapper paymentRecordMapper;
    private final BillMapper billMapper;
    private final VoucherDraftHelper voucherDraftHelper;

    @Override
    public Result<PageResult<SelfPaymentVO>> page(SelfPaymentQueryDTO dto) {
        Page<PaymentRecord> page = new Page<>(dto.getPageNum(), dto.getPageSize());
        LambdaQueryWrapper<PaymentRecord> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(PaymentRecord::getDirection, "OUT");
        if (StringUtils.hasText(dto.getStatus())) {
            wrapper.eq(PaymentRecord::getStatus, dto.getStatus());
        }
        if (StringUtils.hasText(dto.getKeyword())) {
            wrapper.and(w -> w.like(PaymentRecord::getMerchantName, dto.getKeyword())
                    .or().like(PaymentRecord::getBankReceiptNo, dto.getKeyword()));
        }
        wrapper.orderByDesc(PaymentRecord::getCreateTime);

        Page<PaymentRecord> result = paymentRecordMapper.selectPage(page, wrapper);
        List<SelfPaymentVO> voList = new ArrayList<>();
        for (PaymentRecord record : result.getRecords()) {
            SelfPaymentVO vo = new SelfPaymentVO();
            vo.setId(record.getId());
            vo.setPaymentNo("PAY" + record.getId());
            vo.setPartnerName(record.getMerchantName());
            vo.setAmount(record.getTotalAmount());
            vo.setPaymentMethod(record.getPaymentMethod());
            vo.setStatus(record.getStatus());
            vo.setApplyDate(record.getPaymentDate());
            vo.setApplicantName(record.getSubmitBy());
            voList.add(vo);
        }
        return Result.success(PageResult.of(voList, result.getTotal(), result.getSize(), result.getCurrent()));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Long> submitPayment(SelfPaymentSubmitDTO dto) {
        log.info("Submitting self payment: billId={}, amount={}", dto.getBillId(), dto.getAmount());

        if (dto.getBillId() == null) {
            return Result.error("应付账单ID不能为空");
        }
        if (dto.getAmount() == null || dto.getAmount().compareTo(BigDecimal.ZERO) <= 0) {
            return Result.error("付款金额必须大于0");
        }

        Bill bill = billMapper.selectById(dto.getBillId());
        if (bill == null) {
            return Result.error("应付账单不存在");
        }
        if (!"PAYABLE".equals(bill.getDirection())) {
            return Result.error("该账单不是应付账单");
        }

        PaymentRecord record = new PaymentRecord();
        record.setDirection("OUT");
        record.setMerchantId(dto.getSupplierId());
        record.setPaymentDate(dto.getPaymentDate() != null ? LocalDate.parse(dto.getPaymentDate()) : LocalDate.now());
        record.setPaymentMethod(dto.getPaymentMethod());
        record.setBankReceiptNo(dto.getBankReceiptNo());
        record.setTotalAmount(dto.getAmount());
        record.setGrossAmount(dto.getAmount());
        record.setNetAmount(dto.getAmount());
        record.setTaxAmount(BigDecimal.ZERO);
        record.setStatus("PENDING");
        record.setRemark(dto.getRemark());

        paymentRecordMapper.insert(record);

        log.info("Self payment record created: id={}, amount={}", record.getId(), dto.getAmount());
        return Result.success(record.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Void> confirmPayment(Long paymentRecordId) {
        log.info("Confirming self payment: id={}", paymentRecordId);

        PaymentRecord record = paymentRecordMapper.selectById(paymentRecordId);
        if (record == null) {
            return Result.error("付款记录不存在");
        }

        LambdaUpdateWrapper<PaymentRecord> wrapper = new LambdaUpdateWrapper<>();
        wrapper.eq(PaymentRecord::getId, paymentRecordId)
                .set(PaymentRecord::getStatus, "CONFIRMED")
                .set(PaymentRecord::getConfirmTime, LocalDateTime.now());
        paymentRecordMapper.update(null, wrapper);

        // Push voucher draft
        voucherDraftHelper.pushDraft(VoucherEventType.PAYMENT_OUT,
                VoucherDraftParams.builder()
                        .bizId(paymentRecordId)
                        .bizNo(String.valueOf(paymentRecordId))
                        .amount(record.getTotalAmount())
                        .build());

        log.info("Self payment confirmed: id={}", paymentRecordId);
        return Result.success();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Void> rejectPayment(Long paymentRecordId, String reason) {
        log.info("Rejecting self payment: id={}, reason={}", paymentRecordId, reason);

        PaymentRecord record = paymentRecordMapper.selectById(paymentRecordId);
        if (record == null) {
            return Result.error("付款记录不存在");
        }

        LambdaUpdateWrapper<PaymentRecord> wrapper = new LambdaUpdateWrapper<>();
        wrapper.eq(PaymentRecord::getId, paymentRecordId)
                .set(PaymentRecord::getStatus, "REJECTED")
                .set(PaymentRecord::getRejectReason, reason);
        paymentRecordMapper.update(null, wrapper);

        log.info("Self payment rejected: id={}", paymentRecordId);
        return Result.success();
    }
}
