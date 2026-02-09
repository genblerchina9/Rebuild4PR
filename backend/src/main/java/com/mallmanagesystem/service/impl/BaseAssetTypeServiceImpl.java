package com.mallmanagesystem.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.mallmanagesystem.common.BusinessException;
import com.mallmanagesystem.entity.BaseAssetType;
import com.mallmanagesystem.mapper.BaseAssetTypeMapper;
import com.mallmanagesystem.service.IBaseAssetTypeService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 资产类型Service实现类
 *
 * @author system
 * @version 1.0.0
 * @since 2025-01-11
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class BaseAssetTypeServiceImpl extends ServiceImpl<BaseAssetTypeMapper, BaseAssetType> implements IBaseAssetTypeService {

    @Override
    public List<BaseAssetType> getActiveAssetTypes() {
        try {
            LambdaQueryWrapper<BaseAssetType> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.eq(BaseAssetType::getStatus, 1)
                    .eq(BaseAssetType::getDeleted, 0)
                    .orderByAsc(BaseAssetType::getSortOrder);
            return this.list(queryWrapper);
        } catch (Exception e) {
            log.error("获取资产类型列表失败", e);
            throw BusinessException.systemError("获取资产类型列表失败");
        }
    }

    @Override
    public BaseAssetType getAssetTypeById(Long id) {
        try {
            if (id == null) {
                throw BusinessException.badRequest("资产类型ID不能为空");
            }
            BaseAssetType assetType = this.getById(id);
            if (assetType == null || assetType.getDeleted() == 1) {
                throw BusinessException.notFound("资产类型不存在");
            }
            return assetType;
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("根据ID获取资产类型失败, id: {}", id, e);
            throw BusinessException.systemError("获取资产类型失败");
        }
    }
}
