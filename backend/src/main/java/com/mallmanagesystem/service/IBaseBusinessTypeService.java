package com.mallmanagesystem.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.mallmanagesystem.entity.BaseBusinessType;

import java.util.List;

/**
 * 业态类型Service接口
 *
 * @author system
 * @version 1.0.0
 * @since 2026-02-14
 */
public interface IBaseBusinessTypeService extends IService<BaseBusinessType> {

    /**
     * 获取业态类型树形结构
     *
     * @return 树形结构的业态类型列表
     */
    List<BaseBusinessType> getBusinessTypeTree();

    /**
     * 获取所有启用的业态类型列表（扁平列表）
     *
     * @return 业态类型列表
     */
    List<BaseBusinessType> getActiveBusinessTypes();

    /**
     * 获取指定层级的业态类型
     *
     * @param level 层级
     * @return 业态类型列表
     */
    List<BaseBusinessType> getBusinessTypesByLevel(Integer level);

    /**
     * 获取子业态类型列表
     *
     * @param parentId 父类型ID
     * @return 子业态类型列表
     */
    List<BaseBusinessType> getChildrenByParentId(Long parentId);

    /**
     * 根据ID获取业态类型详情
     *
     * @param id 业态类型ID
     * @return 业态类型
     */
    BaseBusinessType getBusinessTypeById(Long id);

    /**
     * 创建业态类型
     *
     * @param businessType 业态类型
     * @return 是否成功
     */
    boolean createBusinessType(BaseBusinessType businessType);

    /**
     * 更新业态类型
     *
     * @param businessType 业态类型
     * @return 是否成功
     */
    boolean updateBusinessType(BaseBusinessType businessType);

    /**
     * 删除业态类型（逻辑删除）
     *
     * @param id 业态类型ID
     * @return 是否成功
     */
    boolean deleteBusinessType(Long id);

    /**
     * 批量删除业态类型
     *
     * @param ids 业态类型ID列表
     * @return 是否成功
     */
    boolean deleteBusinessTypes(List<Long> ids);

    /**
     * 更新业态类型状态
     *
     * @param id     业态类型ID
     * @param status 状态
     * @return 是否成功
     */
    boolean updateBusinessTypeStatus(Long id, Integer status);

    /**
     * 检查业态类型编码是否存在
     *
     * @param typeCode  业态类型编码
     * @param excludeId 排除的ID
     * @return 是否存在
     */
    boolean checkTypeCodeExists(String typeCode, Long excludeId);

    /**
     * 检查是否有子业态类型
     *
     * @param id 业态类型ID
     * @return 是否有子节点
     */
    boolean hasChildren(Long id);
}
