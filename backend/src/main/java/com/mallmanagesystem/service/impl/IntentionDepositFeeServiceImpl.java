package com.mallmanagesystem.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.mallmanagesystem.common.BusinessException;
import com.mallmanagesystem.dto.IntentionDepositFeeDTO;
import com.mallmanagesystem.entity.BaseFeeItem;
import com.mallmanagesystem.entity.IntentionDepositFee;
import com.mallmanagesystem.entity.MerchantIntention;
import com.mallmanagesystem.mapper.IntentionDepositFeeMapper;
import com.mallmanagesystem.mapper.MerchantIntentionMapper;
import com.mallmanagesystem.service.IBaseFeeItemService;
import com.mallmanagesystem.service.IIntentionDepositFeeService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 意向金费用配置Service实现类
 *
 * @author system
 * @version 1.0.0
 * @since 2026-02-23
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class IntentionDepositFeeServiceImpl extends ServiceImpl<IntentionDepositFeeMapper, IntentionDepositFee>
        implements IIntentionDepositFeeService {

    private final IntentionDepositFeeMapper intentionDepositFeeMapper;
    private final IBaseFeeItemService baseFeeItemService;
    private final MerchantIntentionMapper merchantIntentionMapper;

    @Override
    public List<BaseFeeItem> getFeeItemList(Long intentionId) {
        try {
            // 获取意向类别为INTENTION的可用费用项
            List<BaseFeeItem> allFeeItems = baseFeeItemService.getFeeItemsByCategory("INTENTION");

            // 获取已配置的费用项ID
            List<IntentionDepositFee> configuredFees = getConfiguredFees(intentionId);
            List<Long> configuredFeeItemIds = configuredFees.stream()
                    .map(IntentionDepositFee::getFeeItemId)
                    .collect(Collectors.toList());

            // 标记已配置的费用项
            return allFeeItems.stream()
                    .peek(item -> {
                        // 这里可以添加额外字段标识是否已配置
                    })
                    .collect(Collectors.toList());
        } catch (Exception e) {
            log.error("获取意向费用清单失败, intentionId: {}", intentionId, e);
            throw BusinessException.systemError("获取费用清单失败");
        }
    }

    @Override
    public List<IntentionDepositFee> getConfiguredFees(Long intentionId) {
        try {
            if (intentionId == null) {
                throw BusinessException.badRequest("意向ID不能为空");
            }
            return intentionDepositFeeMapper.selectByIntentionId(intentionId);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("获取意向已配置费用列表失败, intentionId: {}", intentionId, e);
            throw BusinessException.systemError("获取已配置费用失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean saveFees(Long intentionId, List<IntentionDepositFeeDTO> feeList) {
        try {
            if (intentionId == null) {
                throw BusinessException.badRequest("意向ID不能为空");
            }
            if (feeList == null || feeList.isEmpty()) {
                throw BusinessException.badRequest("费用配置列表不能为空");
            }

            // 检查意向是否存在
            MerchantIntention intention = merchantIntentionMapper.selectById(intentionId);
            if (intention == null || intention.getDeleted() == 1) {
                throw BusinessException.notFound("意向不存在");
            }

            // 删除原有费用配置
            deleteFees(intentionId);

            // 保存新的费用配置
            for (IntentionDepositFeeDTO dto : feeList) {
                IntentionDepositFee fee = new IntentionDepositFee();
                fee.setIntentionId(intentionId);
                fee.setFeeItemId(dto.getFeeItemId());
                fee.setFeeItemName(dto.getFeeItemName());
                fee.setAmount(dto.getAmount());
                fee.setReceivedAmount(BigDecimal.ZERO);
                fee.setStatus("PENDING");
                fee.setRemark(dto.getRemark());

                intentionDepositFeeMapper.insert(fee);
            }

            // 更新意向金总额
            updateIntentionTotalAmount(intentionId);

            return true;
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("保存意向费用配置失败, intentionId: {}", intentionId, e);
            throw BusinessException.systemError("保存费用配置失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deleteFees(Long intentionId) {
        try {
            if (intentionId == null) {
                throw BusinessException.badRequest("意向ID不能为空");
            }
            intentionDepositFeeMapper.deleteByIntentionId(intentionId);
            return true;
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("删除意向费用配置失败, intentionId: {}", intentionId, e);
            throw BusinessException.systemError("删除费用配置失败");
        }
    }

    @Override
    public BigDecimal calculateTotalAmount(Long intentionId) {
        try {
            if (intentionId == null) {
                return BigDecimal.ZERO;
            }

            List<IntentionDepositFee> fees = getConfiguredFees(intentionId);
            return fees.stream()
                    .map(IntentionDepositFee::getAmount)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
        } catch (Exception e) {
            log.error("计算意向金总额失败, intentionId: {}", intentionId, e);
            return BigDecimal.ZERO;
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean updateIntentionTotalAmount(Long intentionId) {
        try {
            if (intentionId == null) {
                throw BusinessException.badRequest("意向ID不能为空");
            }

            BigDecimal totalAmount = calculateTotalAmount(intentionId);

            MerchantIntention intention = new MerchantIntention();
            intention.setId(intentionId);
            intention.setTotalDepositAmount(totalAmount);
            intention.setUpdateTime(LocalDateTime.now());

            return merchantIntentionMapper.updateById(intention) > 0;
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("更新意向金总额失败, intentionId: {}", intentionId, e);
            throw BusinessException.systemError("更新意向金总额失败");
        }
    }
}
