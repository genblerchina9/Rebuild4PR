package com.mallmanagesystem.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.mallmanagesystem.dto.PaymentVoucherSubmitDTO;
import com.mallmanagesystem.entity.ContractPaymentPlan;
import com.mallmanagesystem.entity.PaymentVoucher;
import com.mallmanagesystem.exception.BusinessException;
import com.mallmanagesystem.mapper.PaymentVoucherMapper;
import com.mallmanagesystem.notification.NotificationHelper;
import com.mallmanagesystem.service.IContractPaymentPlanService;
import com.mallmanagesystem.service.IPaymentVoucherService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * 付款凭证Service实现
 *
 * @author system
 * @version 1.0.0
 * @since 2026-03-16
 */
@Slf4j
@Service
public class PaymentVoucherServiceImpl extends ServiceImpl<PaymentVoucherMapper, PaymentVoucher>
        implements IPaymentVoucherService {

    private final IContractPaymentPlanService paymentPlanService;
    private final NotificationHelper notificationHelper;

    public PaymentVoucherServiceImpl(@Lazy IContractPaymentPlanService paymentPlanService,
                                     NotificationHelper notificationHelper) {
        this.paymentPlanService = paymentPlanService;
        this.notificationHelper = notificationHelper;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public PaymentVoucher submitVoucher(PaymentVoucherSubmitDTO dto) {
        // 1. 校验账单是否存在
        ContractPaymentPlan plan = paymentPlanService.getById(dto.getPlanId());
        if (plan == null || plan.getDeleted() == 1) {
            throw BusinessException.notFound("账单不存在");
        }

        // 2. 校验账单状态（只有待付、已确认、部分收款、逾期状态可以提交凭证）
        String status = plan.getStatus();
        if ("PAID".equals(status)) {
            throw BusinessException.badRequest("账单已付清，无需提交凭证");
        }

        // 3. 校验付款金额
        if (dto.getPaidAmount().compareTo(plan.getPlanAmount()) > 0) {
            throw BusinessException.badRequest("付款金额不能超过应收金额");
        }

        // 4. 创建凭证记录
        PaymentVoucher voucher = new PaymentVoucher();
        voucher.setPlanId(dto.getPlanId());
        voucher.setBillNo(plan.getBillNo());
        voucher.setVoucherType("IMAGE");  // 默认图片类型
        voucher.setFileUrl(dto.getFileUrl());
        voucher.setFileName(dto.getFileName());
        voucher.setFileSize(dto.getFileSize());
        voucher.setPaidAmount(dto.getPaidAmount());

        // 解析付款日期
        if (dto.getPaidDate() != null && !dto.getPaidDate().isEmpty()) {
            try {
                voucher.setPaidDate(LocalDate.parse(dto.getPaidDate(), DateTimeFormatter.ISO_LOCAL_DATE));
            } catch (Exception e) {
                log.warn("付款日期格式错误: {}", dto.getPaidDate());
                voucher.setPaidDate(LocalDate.now());
            }
        } else {
            voucher.setPaidDate(LocalDate.now());
        }

        voucher.setPaymentMethod(dto.getPaymentMethod());
        voucher.setPaymentChannel("MANUAL");  // 默认手动提交
        voucher.setRemark(dto.getRemark());
        voucher.setSubmitTime(LocalDateTime.now());
        voucher.setStatus("PENDING");  // 待处理
        voucher.setDeleted(0);

        // 5. 保存凭证
        boolean saved = this.save(voucher);
        if (!saved) {
            throw BusinessException.internalError("提交凭证失败");
        }

        // 6. 更新账单的凭证计数
        LambdaUpdateWrapper<ContractPaymentPlan> updateWrapper = new LambdaUpdateWrapper<>();
        updateWrapper.eq(ContractPaymentPlan::getId, dto.getPlanId())
                .setSql("voucher_count = voucher_count + 1")
                .set(ContractPaymentPlan::getLastVoucherTime, LocalDateTime.now());
        paymentPlanService.update(updateWrapper);

        log.info("商户提交付款凭证成功, voucherId: {}, planId: {}, amount: {}",
                voucher.getId(), dto.getPlanId(), dto.getPaidAmount());

        // 通知财务经理有新凭证待审核
        try {
            notificationHelper.notify("VOUCHER_SUBMITTED", voucher.getId(), plan.getBillNo());
        } catch (Exception e) {
            log.warn("发送凭证提交通知失败: voucherId={}, error={}", voucher.getId(), e.getMessage());
        }

        return voucher;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean markAsProcessed(Long voucherId, String processRemark) {
        if (voucherId == null) {
            return false;
        }

        // 1. 查询凭证
        PaymentVoucher voucher = this.getById(voucherId);
        if (voucher == null || voucher.getDeleted() == 1) {
            throw BusinessException.notFound("凭证不存在");
        }

        // 2. 校验状态
        if (!"PENDING".equals(voucher.getStatus())) {
            throw BusinessException.badRequest("只能处理待处理状态的凭证");
        }

        // 3. 更新状态
        LambdaUpdateWrapper<PaymentVoucher> updateWrapper = new LambdaUpdateWrapper<>();
        updateWrapper.eq(PaymentVoucher::getId, voucherId)
                .set(PaymentVoucher::getStatus, "PROCESSED")
                .set(PaymentVoucher::getProcessTime, LocalDateTime.now())
                .set(PaymentVoucher::getProcessRemark, processRemark);

        boolean updated = this.update(updateWrapper);

        if (updated) {
            log.info("凭证已标记为已处理, voucherId: {}", voucherId);
        }

        return updated;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean rejectVoucher(Long voucherId, String processRemark) {
        if (voucherId == null) {
            throw BusinessException.badRequest("凭证ID不能为空");
        }

        // 1. 查询凭证
        PaymentVoucher voucher = this.getById(voucherId);
        if (voucher == null || voucher.getDeleted() == 1) {
            throw BusinessException.notFound("凭证不存在");
        }

        // 2. 校验状态
        if (!"PENDING".equals(voucher.getStatus())) {
            throw BusinessException.badRequest("只能驳回待处理状态的凭证");
        }

        // 3. 更新状态
        LambdaUpdateWrapper<PaymentVoucher> updateWrapper = new LambdaUpdateWrapper<>();
        updateWrapper.eq(PaymentVoucher::getId, voucherId)
                .set(PaymentVoucher::getStatus, "REJECTED")
                .set(PaymentVoucher::getProcessTime, LocalDateTime.now())
                .set(PaymentVoucher::getProcessRemark, processRemark);

        boolean updated = this.update(updateWrapper);

        if (updated) {
            log.info("凭证已驳回, voucherId: {}, reason: {}", voucherId, processRemark);
        }

        return updated;
    }

    @Override
    public List<PaymentVoucher> getVouchersByPlanId(Long planId) {
        if (planId == null) {
            throw BusinessException.badRequest("账单ID不能为空");
        }

        return baseMapper.selectByPlanId(planId);
    }

    @Override
    public Page<PaymentVoucher> getPendingVoucherPage(Page<PaymentVoucher> page, String merchantName, String billNo) {
        int offset = (int) ((page.getCurrent() - 1) * page.getSize());
        int size = (int) page.getSize();

        List<PaymentVoucher> records = baseMapper.selectPendingPage(merchantName, billNo, offset, size);
        Long total = baseMapper.selectPendingCount(merchantName, billNo);

        page.setRecords(records);
        page.setTotal(total);

        return page;
    }
}
