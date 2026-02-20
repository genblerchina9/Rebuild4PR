package com.mallmanagesystem.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.mallmanagesystem.entity.BasePaymentMethod;

import java.util.List;

/**
 * 付款方式Service接口
 *
 * @author system
 * @version 1.0.0
 * @since 2026-02-16
 */
public interface IBasePaymentMethodService extends IService<BasePaymentMethod> {

    /**
     * 分页查询付款方式
     *
     * @param page      分页参数
     * @param cycleType 周期类型
     * @param status    状态
     * @param keyword   关键词
     * @return 分页结果
     */
    Page<BasePaymentMethod> getPaymentMethodPage(Page<BasePaymentMethod> page, String cycleType, Integer status, String keyword);

    /**
     * 获取所有启用的付款方式列表
     *
     * @return 付款方式列表
     */
    List<BasePaymentMethod> getActivePaymentMethods();

    /**
     * 根据周期类型获取付款方式列表
     *
     * @param cycleType 周期类型
     * @return 付款方式列表
     */
    List<BasePaymentMethod> getPaymentMethodsByCycleType(String cycleType);

    /**
     * 根据ID获取付款方式详情
     *
     * @param id 付款方式ID
     * @return 付款方式
     */
    BasePaymentMethod getPaymentMethodById(Long id);

    /**
     * 创建付款方式
     *
     * @param paymentMethod 付款方式
     * @return 是否成功
     */
    boolean createPaymentMethod(BasePaymentMethod paymentMethod);

    /**
     * 更新付款方式
     *
     * @param paymentMethod 付款方式
     * @return 是否成功
     */
    boolean updatePaymentMethod(BasePaymentMethod paymentMethod);

    /**
     * 删除付款方式（逻辑删除）
     *
     * @param id 付款方式ID
     * @return 是否成功
     */
    boolean deletePaymentMethod(Long id);

    /**
     * 批量删除付款方式
     *
     * @param ids 付款方式ID列表
     * @return 是否成功
     */
    boolean deletePaymentMethods(List<Long> ids);

    /**
     * 更新付款方式状态
     *
     * @param id     付款方式ID
     * @param status 状态
     * @return 是否成功
     */
    boolean updatePaymentMethodStatus(Long id, Integer status);

    /**
     * 检查编码是否存在
     *
     * @param methodCode 编码
     * @param excludeId  排除的ID
     * @return 是否存在
     */
    boolean checkMethodCodeExists(String methodCode, Long excludeId);
}
