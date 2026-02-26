package com.mallmanagesystem.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.mallmanagesystem.common.BusinessException;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.entity.IntentionDepositRecord;
import com.mallmanagesystem.entity.MerchantIntention;
import com.mallmanagesystem.mapper.IntentionDepositRecordMapper;
import com.mallmanagesystem.mapper.MerchantIntentionMapper;
import com.mallmanagesystem.service.IIntentionDepositRecordService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * 意向金收款记录Service实现类
 *
 * @author system
 * @version 1.0.0
 * @since 2026-02-23
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class IntentionDepositRecordServiceImpl extends ServiceImpl<IntentionDepositRecordMapper, IntentionDepositRecord>
        implements IIntentionDepositRecordService {

    private final IntentionDepositRecordMapper intentionDepositRecordMapper;
    private final MerchantIntentionMapper merchantIntentionMapper;

    @Override
    public PageResult<IntentionDepositRecord> getRecordPage(Integer page, Integer size, Long intentionId, String recordNo, String status) {
        try {
            LambdaQueryWrapper<IntentionDepositRecord> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.eq(IntentionDepositRecord::getDeleted, 0);

            if (intentionId != null) {
                queryWrapper.eq(IntentionDepositRecord::getIntentionId, intentionId);
            }
            if (StringUtils.hasText(recordNo)) {
                queryWrapper.like(IntentionDepositRecord::getRecordNo, recordNo);
            }
            if (StringUtils.hasText(status)) {
                queryWrapper.eq(IntentionDepositRecord::getDeductStatus, status);
            }

            queryWrapper.orderByDesc(IntentionDepositRecord::getPaymentTime);

            IPage<IntentionDepositRecord> pageInfo = new Page<>(page, size);
            pageInfo = this.page(pageInfo, queryWrapper);

            return PageResult.of(pageInfo.getRecords(), pageInfo.getTotal(), page, size);
        } catch (Exception e) {
            log.error("分页查询收款记录失败", e);
            throw BusinessException.systemError("查询收款记录失败");
        }
    }

    @Override
    public List<IntentionDepositRecord> getRecordsByIntentionId(Long intentionId) {
        try {
            if (intentionId == null) {
                throw BusinessException.badRequest("意向ID不能为空");
            }
            return intentionDepositRecordMapper.selectByIntentionId(intentionId);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("根据意向ID获取收款记录失败, intentionId: {}", intentionId, e);
            throw BusinessException.systemError("获取收款记录失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean receivePayment(IntentionDepositRecord record) {
        try {
            if (record == null) {
                throw BusinessException.badRequest("收款记录不能为空");
            }
            if (record.getIntentionId() == null) {
                throw BusinessException.badRequest("意向ID不能为空");
            }

            // 检查意向是否存在
            MerchantIntention intention = merchantIntentionMapper.selectById(record.getIntentionId());
            if (intention == null || intention.getDeleted() == 1) {
                throw BusinessException.notFound("意向不存在");
            }

            // 生成收款单号
            if (!StringUtils.hasText(record.getRecordNo())) {
                record.setRecordNo(generateRecordNo());
            }

            // 检查收款单号是否已存在
            if (checkRecordNoExists(record.getRecordNo(), null)) {
                throw BusinessException.badRequest("收款单号已存在");
            }

            // 设置默认值
            if (record.getPaymentTime() == null) {
                record.setPaymentTime(LocalDateTime.now());
            }
            if (record.getDeductStatus() == null) {
                record.setDeductStatus("NONE");
            }
            if (record.getRefundStatus() == null) {
                record.setRefundStatus("NONE");
            }
            if (record.getDeductAmount() == null) {
                record.setDeductAmount(BigDecimal.ZERO);
            }
            if (record.getRefundAmount() == null) {
                record.setRefundAmount(BigDecimal.ZERO);
            }

            boolean result = this.save(record);
            if (result) {
                // 更新意向已缴金额
                updateIntentionPaidAmount(record.getIntentionId());
            }

            return result;
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("录入收款失败", e);
            throw BusinessException.systemError("录入收款失败");
        }
    }

    @Override
    public BigDecimal getAvailableDeduct(Long intentionId) {
        try {
            if (intentionId == null) {
                return BigDecimal.ZERO;
            }
            return intentionDepositRecordMapper.sumDeductibleAmountByIntentionId(intentionId);
        } catch (Exception e) {
            log.error("获取可抵扣意向金失败, intentionId: {}", intentionId, e);
            return BigDecimal.ZERO;
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deductDeposit(Long id, BigDecimal deductAmount, Long contractId) {
        try {
            if (id == null) {
                throw BusinessException.badRequest("收款记录ID不能为空");
            }
            if (deductAmount == null || deductAmount.compareTo(BigDecimal.ZERO) <= 0) {
                throw BusinessException.badRequest("抵扣金额必须大于0");
            }

            // 检查收款记录是否存在
            IntentionDepositRecord record = this.getById(id);
            if (record == null || record.getDeleted() == 1) {
                throw BusinessException.notFound("收款记录不存在");
            }

            // 检查是否可以抵扣
            BigDecimal availableAmount = record.getAmount().subtract(record.getDeductAmount() == null ? BigDecimal.ZERO : record.getDeductAmount());
            if (deductAmount.compareTo(availableAmount) > 0) {
                throw BusinessException.badRequest("抵扣金额超过可抵扣金额");
            }

            // 更新抵扣信息
            BigDecimal newDeductAmount = record.getDeductAmount().add(deductAmount);
            record.setDeductAmount(newDeductAmount);
            record.setDeductContractId(contractId);
            record.setDeductTime(LocalDateTime.now());

            // 判断抵扣状态
            if (newDeductAmount.compareTo(record.getAmount()) >= 0) {
                record.setDeductStatus("FULL");
            } else {
                record.setDeductStatus("PARTIAL");
            }

            return this.updateById(record);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("发起抵扣失败, id: {}, deductAmount: {}", id, deductAmount, e);
            throw BusinessException.systemError("发起抵扣失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean applyRefund(Long id, String refundReason) {
        try {
            if (id == null) {
                throw BusinessException.badRequest("收款记录ID不能为空");
            }

            // 检查收款记录是否存在
            IntentionDepositRecord record = this.getById(id);
            if (record == null || record.getDeleted() == 1) {
                throw BusinessException.notFound("收款记录不存在");
            }

            // 检查是否可以退款
            if ("REFUNDED".equals(record.getRefundStatus()) || "APPLIED".equals(record.getRefundStatus())) {
                throw BusinessException.badRequest("当前状态不能申请退款");
            }

            record.setRefundStatus("APPLIED");
            record.setRefundReason(refundReason);
            record.setRefundApplyTime(LocalDateTime.now());
            record.setRefundApplyBy(getCurrentUserUsername());

            return this.updateById(record);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("申请退款失败, id: {}", id, e);
            throw BusinessException.systemError("申请退款失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean approveRefund(Long id) {
        try {
            if (id == null) {
                throw BusinessException.badRequest("收款记录ID不能为空");
            }

            // 检查收款记录是否存在
            IntentionDepositRecord record = this.getById(id);
            if (record == null || record.getDeleted() == 1) {
                throw BusinessException.notFound("收款记录不存在");
            }

            // 检查状态
            if (!"APPLIED".equals(record.getRefundStatus())) {
                throw BusinessException.badRequest("只有申请中的退款可以批准");
            }

            record.setRefundStatus("APPROVED");
            record.setRefundApproveTime(LocalDateTime.now());
            record.setRefundApproveBy(getCurrentUserUsername());

            return this.updateById(record);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("批准退款失败, id: {}", id, e);
            throw BusinessException.systemError("批准退款失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean completeRefund(Long id, String voucher) {
        try {
            if (id == null) {
                throw BusinessException.badRequest("收款记录ID不能为空");
            }

            // 检查收款记录是否存在
            IntentionDepositRecord record = this.getById(id);
            if (record == null || record.getDeleted() == 1) {
                throw BusinessException.notFound("收款记录不存在");
            }

            // 检查状态
            if (!"APPROVED".equals(record.getRefundStatus())) {
                throw BusinessException.badRequest("只有已批准的退款可以完成");
            }

            record.setRefundStatus("REFUNDED");
            record.setRefundTime(LocalDateTime.now());
            record.setRefundVoucher(voucher);
            record.setRefundAmount(record.getAmount().subtract(record.getDeductAmount() == null ? BigDecimal.ZERO : record.getDeductAmount()));

            return this.updateById(record);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("完成退款失败, id: {}", id, e);
            throw BusinessException.systemError("完成退款失败");
        }
    }

    @Override
    public boolean checkRecordNoExists(String recordNo, Long excludeId) {
        try {
            if (!StringUtils.hasText(recordNo)) {
                return false;
            }
            int count = intentionDepositRecordMapper.checkRecordNoExists(recordNo, excludeId);
            return count > 0;
        } catch (Exception e) {
            log.error("检查收款单号是否存在失败, recordNo: {}, excludeId: {}", recordNo, excludeId, e);
            return false;
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean updateIntentionPaidAmount(Long intentionId) {
        try {
            if (intentionId == null) {
                throw BusinessException.badRequest("意向ID不能为空");
            }

            BigDecimal paidAmount = intentionDepositRecordMapper.sumReceivedAmountByIntentionId(intentionId);

            MerchantIntention intention = new MerchantIntention();
            intention.setId(intentionId);
            intention.setDepositPaidAmount(paidAmount);
            intention.setUpdateTime(LocalDateTime.now());

            return merchantIntentionMapper.updateById(intention) > 0;
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("更新意向已缴金额失败, intentionId: {}", intentionId, e);
            throw BusinessException.systemError("更新意向已缴金额失败");
        }
    }

    /**
     * 生成收款单号
     * 格式: IR + yyyyMMddHHmmss + 4位随机数
     */
    private String generateRecordNo() {
        String datetime = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"));
        String random = String.format("%04d", (int) (Math.random() * 10000));
        return "IR" + datetime + random;
    }

    /**
     * 获取当前用户名（临时实现）
     */
    private String getCurrentUserUsername() {
        return "admin";
    }
}
