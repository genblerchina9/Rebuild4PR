package com.mallmanagesystem.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.mallmanagesystem.common.BusinessException;
import com.mallmanagesystem.entity.AssetVisualizationConfig;
import com.mallmanagesystem.mapper.AssetVisualizationConfigMapper;
import com.mallmanagesystem.service.IAssetVisualizationConfigService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 资产可视化配置Service实现类
 *
 * @author system
 * @version 1.0.0
 * @since 2025-01-21
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AssetVisualizationConfigServiceImpl extends ServiceImpl<AssetVisualizationConfigMapper, AssetVisualizationConfig> implements IAssetVisualizationConfigService {

    @Override
    public List<AssetVisualizationConfig> getByFloorId(Long floorId) {
        try {
            if (floorId == null) {
                throw BusinessException.badRequest("楼层ID不能为空");
            }

            LambdaQueryWrapper<AssetVisualizationConfig> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.eq(AssetVisualizationConfig::getFloorId, floorId)
                      .eq(AssetVisualizationConfig::getDeleted, 0)
                      .eq(AssetVisualizationConfig::getStatus, 1)
                      .orderByAsc(AssetVisualizationConfig::getSortOrder);

            return this.list(queryWrapper);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("根据楼层ID获取可视化配置失败, floorId: {}", floorId, e);
            throw BusinessException.systemError("获取可视化配置失败");
        }
    }

    @Override
    public List<AssetVisualizationConfig> getByFloorIdAndAssetType(Long floorId, String assetType) {
        try {
            if (floorId == null) {
                throw BusinessException.badRequest("楼层ID不能为空");
            }
            if (!StringUtils.hasText(assetType)) {
                throw BusinessException.badRequest("资产类型不能为空");
            }

            LambdaQueryWrapper<AssetVisualizationConfig> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.eq(AssetVisualizationConfig::getFloorId, floorId)
                      .eq(AssetVisualizationConfig::getAssetType, assetType)
                      .eq(AssetVisualizationConfig::getDeleted, 0)
                      .eq(AssetVisualizationConfig::getStatus, 1)
                      .orderByAsc(AssetVisualizationConfig::getSortOrder);

            return this.list(queryWrapper);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("根据楼层ID和资产类型获取可视化配置失败, floorId: {}, assetType: {}", floorId, assetType, e);
            throw BusinessException.systemError("获取可视化配置失败");
        }
    }

    @Override
    public AssetVisualizationConfig getByAssetIdAndType(Long assetId, String assetType) {
        try {
            if (assetId == null) {
                throw BusinessException.badRequest("资产ID不能为空");
            }
            if (!StringUtils.hasText(assetType)) {
                throw BusinessException.badRequest("资产类型不能为空");
            }

            LambdaQueryWrapper<AssetVisualizationConfig> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.eq(AssetVisualizationConfig::getAssetId, assetId)
                      .eq(AssetVisualizationConfig::getAssetType, assetType)
                      .eq(AssetVisualizationConfig::getDeleted, 0);

            return this.getOne(queryWrapper);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("根据资产ID和类型获取可视化配置失败, assetId: {}, assetType: {}", assetId, assetType, e);
            throw BusinessException.systemError("获取可视化配置失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean saveOrUpdateConfig(AssetVisualizationConfig config) {
        try {
            if (config == null) {
                throw BusinessException.badRequest("配置信息不能为空");
            }
            if (config.getAssetId() == null) {
                throw BusinessException.badRequest("资产ID不能为空");
            }
            if (!StringUtils.hasText(config.getAssetType())) {
                throw BusinessException.badRequest("资产类型不能为空");
            }
            if (config.getFloorId() == null) {
                throw BusinessException.badRequest("楼层ID不能为空");
            }

            // 查找是否已存在配置
            AssetVisualizationConfig existing = getByAssetIdAndType(config.getAssetId(), config.getAssetType());

            if (existing != null) {
                // 更新
                config.setId(existing.getId());
                config.setCreateBy(existing.getCreateBy());
                config.setCreateTime(existing.getCreateTime());
                config.setUpdateTime(LocalDateTime.now());
                return this.updateById(config);
            } else {
                // 新增
                if (config.getStatus() == null) {
                    config.setStatus(1);
                }
                if (config.getSortOrder() == null) {
                    config.setSortOrder(0);
                }
                return this.save(config);
            }
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("保存或更新可视化配置失败", e);
            throw BusinessException.systemError("保存可视化配置失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deleteConfig(Long id) {
        try {
            if (id == null) {
                throw BusinessException.badRequest("配置ID不能为空");
            }

            AssetVisualizationConfig config = this.getById(id);
            if (config == null) {
                throw BusinessException.notFound("配置不存在");
            }

            config.setDeleted(1);
            config.setUpdateTime(LocalDateTime.now());
            return this.updateById(config);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("删除可视化配置失败, id: {}", id, e);
            throw BusinessException.systemError("删除可视化配置失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deleteByAssetIdAndType(Long assetId, String assetType) {
        try {
            if (assetId == null) {
                throw BusinessException.badRequest("资产ID不能为空");
            }
            if (!StringUtils.hasText(assetType)) {
                throw BusinessException.badRequest("资产类型不能为空");
            }

            AssetVisualizationConfig config = getByAssetIdAndType(assetId, assetType);
            if (config != null) {
                return deleteConfig(config.getId());
            }
            return true;
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("根据资产ID和类型删除可视化配置失败, assetId: {}, assetType: {}", assetId, assetType, e);
            throw BusinessException.systemError("删除可视化配置失败");
        }
    }
}
