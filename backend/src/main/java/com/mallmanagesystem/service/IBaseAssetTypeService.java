package com.mallmanagesystem.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.mallmanagesystem.entity.BaseAssetType;

import java.util.List;

/**
 * 资产类型Service接口
 *
 * @author system
 * @version 1.0.0
 * @since 2025-01-11
 */
public interface IBaseAssetTypeService extends IService<BaseAssetType> {

    /**
     * 获取所有启用的资产类型列表
     *
     * @return 资产类型列表
     */
    List<BaseAssetType> getActiveAssetTypes();

    /**
     * 根据ID获取资产类型
     *
     * @param id 资产类型ID
     * @return 资产类型
     */
    BaseAssetType getAssetTypeById(Long id);
}
