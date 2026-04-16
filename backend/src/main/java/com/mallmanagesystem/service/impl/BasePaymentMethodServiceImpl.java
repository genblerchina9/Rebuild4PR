package com.mallmanagesystem.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.mallmanagesystem.common.BusinessException;
import com.mallmanagesystem.entity.BasePaymentMethod;
import com.mallmanagesystem.mapper.BasePaymentMethodMapper;
import com.mallmanagesystem.service.IBasePaymentMethodService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;

/**
 * 付款方式Service实现类
 *
 * @author system
 * @version 1.0.0
 * @since 2026-02-16
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class BasePaymentMethodServiceImpl extends ServiceImpl<BasePaymentMethodMapper, BasePaymentMethod> implements IBasePaymentMethodService {

    @Override
    public Page<BasePaymentMethod> getPaymentMethodPage(Page<BasePaymentMethod> page, String cycleType, Integer status, String keyword) {
        try {
            LambdaQueryWrapper<BasePaymentMethod> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.eq(BasePaymentMethod::getDeleted, 0);

            if (StringUtils.hasText(cycleType)) {
                queryWrapper.eq(BasePaymentMethod::getCycleType, cycleType);
            }
            if (status != null) {
                queryWrapper.eq(BasePaymentMethod::getStatus, status);
            }
            if (StringUtils.hasText(keyword)) {
                queryWrapper.and(w -> w
                        .like(BasePaymentMethod::getMethodName, keyword)
                        .or()
                        .like(BasePaymentMethod::getMethodCode, keyword));
            }

            queryWrapper.orderByAsc(BasePaymentMethod::getSortOrder)
                    .orderByDesc(BasePaymentMethod::getId);

            return this.page(page, queryWrapper);
        } catch (Exception e) {
            log.error("分页查询付款方式失败", e);
            throw BusinessException.systemError("查询付款方式失败");
        }
    }

    @Override
    public List<BasePaymentMethod> getActivePaymentMethods() {
        try {
            LambdaQueryWrapper<BasePaymentMethod> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.eq(BasePaymentMethod::getStatus, 1)
                    .eq(BasePaymentMethod::getDeleted, 0)
                    .orderByAsc(BasePaymentMethod::getSortOrder);
            return this.list(queryWrapper);
        } catch (Exception e) {
            log.error("获取启用的付款方式列表失败", e);
            throw BusinessException.systemError("获取付款方式列表失败");
        }
    }

    @Override
    public List<BasePaymentMethod> getPaymentMethodsByCycleType(String cycleType) {
        try {
            LambdaQueryWrapper<BasePaymentMethod> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.eq(BasePaymentMethod::getCycleType, cycleType)
                    .eq(BasePaymentMethod::getStatus, 1)
                    .eq(BasePaymentMethod::getDeleted, 0)
                    .orderByAsc(BasePaymentMethod::getSortOrder);
            return this.list(queryWrapper);
        } catch (Exception e) {
            log.error("根据周期类型获取付款方式列表失败, cycleType: {}", cycleType, e);
            throw BusinessException.systemError("获取付款方式列表失败");
        }
    }

    @Override
    public BasePaymentMethod getPaymentMethodById(Long id) {
        try {
            if (id == null) {
                throw BusinessException.badRequest("付款方式ID不能为空");
            }
            BasePaymentMethod paymentMethod = this.getById(id);
            if (paymentMethod == null || paymentMethod.getDeleted() == 1) {
                throw BusinessException.notFound("付款方式不存在");
            }
            return paymentMethod;
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("根据ID获取付款方式失败, id: {}", id, e);
            throw BusinessException.systemError("获取付款方式失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean createPaymentMethod(BasePaymentMethod paymentMethod) {
        try {
            // 自动生成编码（如果未提供）
            if (!StringUtils.hasText(paymentMethod.getMethodCode())) {
                paymentMethod.setMethodCode(generateMethodCode(paymentMethod.getCycleType()));
            } else if (checkMethodCodeExists(paymentMethod.getMethodCode(), null)) {
                // 手动提供编码时校验唯一性
                throw BusinessException.badRequest("付款方式编码已存在");
            }

            // 校验名称
            if (!StringUtils.hasText(paymentMethod.getMethodName())) {
                throw BusinessException.badRequest("付款方式名称不能为空");
            }

            // 校验周期类型
            if (!StringUtils.hasText(paymentMethod.getCycleType())) {
                throw BusinessException.badRequest("周期类型不能为空");
            }

            // 校验周期天数
            if (paymentMethod.getCycleDays() == null) {
                throw BusinessException.badRequest("周期天数不能为空");
            }

            // 设置默认值
            if (paymentMethod.getSortOrder() == null) {
                paymentMethod.setSortOrder(0);
            }
            if (paymentMethod.getStatus() == null) {
                paymentMethod.setStatus(1);
            }
            if (paymentMethod.getIsSystem() == null) {
                paymentMethod.setIsSystem(0);
            }
            if (paymentMethod.getLateFeeEnabled() == null) {
                paymentMethod.setLateFeeEnabled(1);
            }
            if (paymentMethod.getGraceDays() == null) {
                paymentMethod.setGraceDays(0);
            }
            paymentMethod.setDeleted(0);

            return this.save(paymentMethod);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("创建付款方式失败", e);
            throw BusinessException.systemError("创建付款方式失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean updatePaymentMethod(BasePaymentMethod paymentMethod) {
        try {
            if (paymentMethod.getId() == null) {
                throw BusinessException.badRequest("付款方式ID不能为空");
            }

            // 检查是否存在
            BasePaymentMethod existing = this.getById(paymentMethod.getId());
            if (existing == null || existing.getDeleted() == 1) {
                throw BusinessException.notFound("付款方式不存在");
            }

            // 系统内置的付款方式不允许修改编码
            if (existing.getIsSystem() == 1 && StringUtils.hasText(paymentMethod.getMethodCode())
                    && !paymentMethod.getMethodCode().equals(existing.getMethodCode())) {
                throw BusinessException.badRequest("系统内置付款方式不允许修改编码");
            }

            // 校验编码唯一性
            if (StringUtils.hasText(paymentMethod.getMethodCode()) && checkMethodCodeExists(paymentMethod.getMethodCode(), paymentMethod.getId())) {
                throw BusinessException.badRequest("付款方式编码已存在");
            }

            return this.updateById(paymentMethod);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("更新付款方式失败", e);
            throw BusinessException.systemError("更新付款方式失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deletePaymentMethod(Long id) {
        try {
            if (id == null) {
                throw BusinessException.badRequest("付款方式ID不能为空");
            }

            // 检查是否为系统内置
            BasePaymentMethod paymentMethod = this.getById(id);
            if (paymentMethod != null && paymentMethod.getIsSystem() == 1) {
                throw BusinessException.badRequest("系统内置付款方式不允许删除");
            }

            // 逻辑删除
            LambdaUpdateWrapper<BasePaymentMethod> updateWrapper = new LambdaUpdateWrapper<>();
            updateWrapper.eq(BasePaymentMethod::getId, id)
                    .set(BasePaymentMethod::getDeleted, 1);
            return this.update(updateWrapper);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("删除付款方式失败, id: {}", id, e);
            throw BusinessException.systemError("删除付款方式失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deletePaymentMethods(List<Long> ids) {
        try {
            if (ids == null || ids.isEmpty()) {
                throw BusinessException.badRequest("付款方式ID列表不能为空");
            }

            // 检查是否有系统内置项目
            LambdaQueryWrapper<BasePaymentMethod> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.in(BasePaymentMethod::getId, ids)
                    .eq(BasePaymentMethod::getIsSystem, 1);
            long systemCount = this.count(queryWrapper);
            if (systemCount > 0) {
                throw BusinessException.badRequest("选中的付款方式中包含系统内置项目，不允许删除");
            }

            // 批量逻辑删除
            LambdaUpdateWrapper<BasePaymentMethod> updateWrapper = new LambdaUpdateWrapper<>();
            updateWrapper.in(BasePaymentMethod::getId, ids)
                    .set(BasePaymentMethod::getDeleted, 1);
            return this.update(updateWrapper);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("批量删除付款方式失败", e);
            throw BusinessException.systemError("批量删除付款方式失败");
        }
    }

    @Override
    public boolean updatePaymentMethodStatus(Long id, Integer status) {
        try {
            if (id == null) {
                throw BusinessException.badRequest("付款方式ID不能为空");
            }
            if (status == null || (status != 0 && status != 1)) {
                throw BusinessException.badRequest("状态值无效");
            }

            LambdaUpdateWrapper<BasePaymentMethod> updateWrapper = new LambdaUpdateWrapper<>();
            updateWrapper.eq(BasePaymentMethod::getId, id)
                    .set(BasePaymentMethod::getStatus, status);
            return this.update(updateWrapper);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("更新付款方式状态失败, id: {}, status: {}", id, status, e);
            throw BusinessException.systemError("更新付款方式状态失败");
        }
    }

    @Override
    public boolean checkMethodCodeExists(String methodCode, Long excludeId) {
        try {
            if (!StringUtils.hasText(methodCode)) {
                return false;
            }
            LambdaQueryWrapper<BasePaymentMethod> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.eq(BasePaymentMethod::getMethodCode, methodCode)
                    .eq(BasePaymentMethod::getDeleted, 0);
            if (excludeId != null) {
                queryWrapper.ne(BasePaymentMethod::getId, excludeId);
            }
            return this.count(queryWrapper) > 0;
        } catch (Exception e) {
            log.error("检查付款方式编码是否存在失败, methodCode: {}", methodCode, e);
            return false;
        }
    }

    /**
     * 自动生成付款周期编码
     * 规则：周期类型前缀 + 6位时间戳
     */
    private String generateMethodCode(String cycleType) {
        String prefix = "PAY";
        if (StringUtils.hasText(cycleType)) {
            switch (cycleType) {
                case "MONTHLY": prefix = "PAY_M"; break;
                case "QUARTERLY": prefix = "PAY_Q"; break;
                case "HALF_YEARLY": prefix = "PAY_H"; break;
                case "YEARLY": prefix = "PAY_Y"; break;
                case "CUSTOM": prefix = "PAY_C"; break;
                case "ONE_TIME": prefix = "PAY_O"; break;
                default: prefix = "PAY";
            }
        }
        return prefix + "_" + System.currentTimeMillis() % 1000000;
    }
}
