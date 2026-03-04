package com.mallmanagesystem.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.mallmanagesystem.entity.BaseFeeItem;

import java.util.List;

/**
 * 费用项目Service接口
 *
 * @author system
 * @version 1.0.0
 * @since 2026-02-16
 */
public interface IBaseFeeItemService extends IService<BaseFeeItem> {

    /**
     * 分页查询费用项目
     *
     * @param page         分页参数
     * @param itemCategory 费用类别
     * @param calcType     计费方式
     * @param status       状态
     * @param keyword      关键词
     * @return 分页结果
     */
    Page<BaseFeeItem> getFeeItemPage(Page<BaseFeeItem> page, String itemCategory, String calcType, Integer status, String keyword);

    /**
     * 获取所有启用的费用项目列表
     *
     * @return 费用项目列表
     */
    List<BaseFeeItem> getActiveFeeItems();

    /**
     * 获取自动创建的费用项目列表
     *
     * @return 费用项目列表
     */
    List<BaseFeeItem> getAutoCreateFeeItems();

    /**
     * 根据类别获取费用项目列表
     *
     * @param itemCategory 费用类别
     * @return 费用项目列表
     */
    List<BaseFeeItem> getFeeItemsByCategory(String itemCategory);

    /**
     * 根据ID获取费用项目详情
     *
     * @param id 费用项目ID
     * @return 费用项目
     */
    BaseFeeItem getFeeItemById(Long id);

    /**
     * 创建费用项目
     *
     * @param feeItem 费用项目
     * @return 是否成功
     */
    boolean createFeeItem(BaseFeeItem feeItem);

    /**
     * 更新费用项目
     *
     * @param feeItem 费用项目
     * @return 是否成功
     */
    boolean updateFeeItem(BaseFeeItem feeItem);

    /**
     * 删除费用项目（逻辑删除）
     *
     * @param id 费用项目ID
     * @return 是否成功
     */
    boolean deleteFeeItem(Long id);

    /**
     * 批量删除费用项目
     *
     * @param ids 费用项目ID列表
     * @return 是否成功
     */
    boolean deleteFeeItems(List<Long> ids);

    /**
     * 更新费用项目状态
     *
     * @param id     费用项目ID
     * @param status 状态
     * @return 是否成功
     */
    boolean updateFeeItemStatus(Long id, Integer status);

    /**
     * 检查费用编码是否存在
     *
     * @param itemCode  费用编码
     * @param excludeId 排除的ID
     * @return 是否存在
     */
    boolean checkItemCodeExists(String itemCode, Long excludeId);

    /**
     * 根据费用编码获取费用项目
     */
    BaseFeeItem getByItemCode(String itemCode);
}
