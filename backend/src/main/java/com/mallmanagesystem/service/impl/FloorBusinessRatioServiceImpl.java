package com.mallmanagesystem.service.impl;

import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.mallmanagesystem.common.BusinessException;
import com.mallmanagesystem.entity.AssetFloor;
import com.mallmanagesystem.entity.BaseBusinessType;
import com.mallmanagesystem.entity.FloorBusinessRatio;
import com.mallmanagesystem.entity.OrgBusinessRatio;
import com.mallmanagesystem.mapper.FloorBusinessRatioMapper;
import com.mallmanagesystem.service.IAssetFloorService;
import com.mallmanagesystem.service.IBaseBusinessTypeService;
import com.mallmanagesystem.service.IFloorBusinessRatioService;
import com.mallmanagesystem.service.IOrgBusinessRatioService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 楼层业态配比Service实现类
 *
 * @author system
 * @version 1.0.0
 * @since 2026-02-14
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class FloorBusinessRatioServiceImpl extends ServiceImpl<FloorBusinessRatioMapper, FloorBusinessRatio> implements IFloorBusinessRatioService {

    private final IBaseBusinessTypeService businessTypeService;
    private final IOrgBusinessRatioService orgBusinessRatioService;
    private final IAssetFloorService assetFloorService;

    @Override
    public List<FloorBusinessRatio> getByFloorId(Long floorId, Integer year) {
        try {
            if (floorId == null) {
                throw BusinessException.badRequest("楼层ID不能为空");
            }
            List<FloorBusinessRatio> ratios = baseMapper.selectByFloorId(floorId, year);
            // 计算偏差
            ratios.forEach(this::calculateDeviation);
            return ratios;
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("获取楼层业态配比失败, floorId: {}, year: {}", floorId, year, e);
            throw BusinessException.systemError("获取楼层业态配比失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean batchSave(List<FloorBusinessRatio> list) {
        try {
            if (list == null || list.isEmpty()) {
                return true;
            }

            // 设置默认值
            for (FloorBusinessRatio ratio : list) {
                if (ratio.getTargetRatio() == null) {
                    ratio.setTargetRatio(BigDecimal.ZERO);
                }
                if (ratio.getMinRatio() == null) {
                    ratio.setMinRatio(BigDecimal.ZERO);
                }
                if (ratio.getMaxRatio() == null) {
                    ratio.setMaxRatio(new BigDecimal("100.00"));
                }
                if (ratio.getTargetArea() == null) {
                    ratio.setTargetArea(BigDecimal.ZERO);
                }
                if (ratio.getTargetCount() == null) {
                    ratio.setTargetCount(0);
                }
                if (ratio.getStatus() == null) {
                    ratio.setStatus(1);
                }
            }

            return baseMapper.batchInsertOrUpdate(list) > 0;
        } catch (Exception e) {
            log.error("批量保存楼层业态配比失败", e);
            throw BusinessException.systemError("批量保存楼层业态配比失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public List<FloorBusinessRatio> initFloorRatio(Long floorId, Long orgId, boolean copyFromOrg) {
        try {
            if (floorId == null) {
                throw BusinessException.badRequest("楼层ID不能为空");
            }

            // 获取当前年份
            int currentYear = java.time.Year.now().getValue();

            // 获取所有一级业态分类
            List<BaseBusinessType> level1Types = businessTypeService.getBusinessTypesByLevel(1);
            if (level1Types.isEmpty()) {
                log.warn("没有找到一级业态分类，无法初始化配比");
                return new ArrayList<>();
            }

            // 删除现有配比
            baseMapper.deleteByFloorId(floorId);

            List<FloorBusinessRatio> ratios = new ArrayList<>();

            if (copyFromOrg && orgId != null) {
                // 从项目级复制配比
                List<OrgBusinessRatio> orgRatios = orgBusinessRatioService.getRatiosByOrgId(orgId, currentYear);
                for (BaseBusinessType type : level1Types) {
                    FloorBusinessRatio ratio = new FloorBusinessRatio();
                    ratio.setFloorId(floorId);
                    ratio.setBusinessTypeId(type.getId());
                    ratio.setYear(currentYear);
                    ratio.setStatus(1);

                    // 查找项目级配比
                    OrgBusinessRatio orgRatio = orgRatios.stream()
                            .filter(or -> or.getBusinessTypeId().equals(type.getId()))
                            .findFirst()
                            .orElse(null);

                    if (orgRatio != null) {
                        ratio.setTargetRatio(orgRatio.getTargetRatio());
                        ratio.setMinRatio(orgRatio.getMinRatio());
                        ratio.setMaxRatio(orgRatio.getMaxRatio());
                    } else {
                        // 平均分配
                        BigDecimal avgRatio = BigDecimal.valueOf(100.0 / level1Types.size())
                                .setScale(2, RoundingMode.HALF_UP);
                        ratio.setTargetRatio(avgRatio);
                        ratio.setMinRatio(BigDecimal.ZERO);
                        ratio.setMaxRatio(new BigDecimal("100.00"));
                    }

                    ratio.setCurrentRatio(BigDecimal.ZERO);
                    ratio.setCurrentArea(BigDecimal.ZERO);
                    ratio.setCurrentCount(0);
                    ratio.setTargetArea(BigDecimal.ZERO);
                    ratio.setTargetCount(0);

                    ratios.add(ratio);
                }
            } else {
                // 平均分配
                BigDecimal avgRatio = BigDecimal.valueOf(100.0 / level1Types.size())
                        .setScale(2, RoundingMode.HALF_UP);

                for (BaseBusinessType type : level1Types) {
                    FloorBusinessRatio ratio = new FloorBusinessRatio();
                    ratio.setFloorId(floorId);
                    ratio.setBusinessTypeId(type.getId());
                    ratio.setYear(currentYear);
                    ratio.setTargetRatio(avgRatio);
                    ratio.setMinRatio(BigDecimal.ZERO);
                    ratio.setMaxRatio(new BigDecimal("100.00"));
                    ratio.setCurrentRatio(BigDecimal.ZERO);
                    ratio.setCurrentArea(BigDecimal.ZERO);
                    ratio.setCurrentCount(0);
                    ratio.setTargetArea(BigDecimal.ZERO);
                    ratio.setTargetCount(0);
                    ratio.setStatus(1);

                    ratios.add(ratio);
                }
            }

            // 批量保存
            if (!ratios.isEmpty()) {
                baseMapper.batchInsertOrUpdate(ratios);
            }

            log.info("成功初始化楼层{}业态配比{}个", floorId, ratios.size());
            return getByFloorId(floorId, currentYear);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("初始化楼层业态配比失败, floorId: {}", floorId, e);
            throw BusinessException.systemError("初始化楼层业态配比失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean refreshCurrentRatio(Long floorId) {
        try {
            if (floorId == null) {
                throw BusinessException.badRequest("楼层ID不能为空");
            }

            // 1. 按业态统计该楼层下铺位面积和数量
            List<Map<String, Object>> shopStats = baseMapper.selectShopStatsByFloor(floorId);

            // 2. 获取楼层可租赁面积作为基数
            BigDecimal totalRentable = BigDecimal.ZERO;
            AssetFloor floor = assetFloorService.getById(floorId);
            if (floor != null && floor.getRentableArea() != null && floor.getRentableArea().compareTo(BigDecimal.ZERO) > 0) {
                totalRentable = floor.getRentableArea();
            } else if (floor != null && floor.getTotalArea() != null && floor.getTotalArea().compareTo(BigDecimal.ZERO) > 0) {
                totalRentable = floor.getTotalArea();
            } else {
                // 没有配置楼层面积时，用所有铺位面积之和
                Map<String, Object> floorTotal = baseMapper.selectFloorTotalStats(floorId);
                totalRentable = floorTotal != null ? new BigDecimal(String.valueOf(floorTotal.get("totalArea"))) : BigDecimal.ZERO;
            }

            // 3. 获取当前年度配比记录
            int currentYear = java.time.Year.now().getValue();
            List<FloorBusinessRatio> ratios = this.getByFloorId(floorId, currentYear);

            // 4. 逐条更新 currentRatio / currentArea / currentCount
            for (FloorBusinessRatio ratio : ratios) {
                BigDecimal typeArea = BigDecimal.ZERO;
                int typeCount = 0;

                for (Map<String, Object> stat : shopStats) {
                    Object btId = stat.get("businessTypeId");
                    if (btId != null && ratio.getBusinessTypeId().equals(Long.valueOf(String.valueOf(btId)))) {
                        typeArea = new BigDecimal(String.valueOf(stat.get("totalArea")));
                        typeCount = ((Number) stat.get("totalCount")).intValue();
                        break;
                    }
                }

                BigDecimal currentRatio = BigDecimal.ZERO;
                if (totalRentable.compareTo(BigDecimal.ZERO) > 0) {
                    currentRatio = typeArea.multiply(BigDecimal.valueOf(100))
                            .divide(totalRentable, 2, RoundingMode.HALF_UP);
                }

                LambdaUpdateWrapper<FloorBusinessRatio> updateWrapper = new LambdaUpdateWrapper<>();
                updateWrapper.eq(FloorBusinessRatio::getId, ratio.getId())
                        .set(FloorBusinessRatio::getCurrentRatio, currentRatio)
                        .set(FloorBusinessRatio::getCurrentArea, typeArea)
                        .set(FloorBusinessRatio::getCurrentCount, typeCount);
                this.update(updateWrapper);
            }

            log.info("刷新楼层业态实际占比完成, floorId: {}, 统计{}个业态", floorId, shopStats.size());
            return true;
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("刷新楼层业态实际占比失败, floorId: {}", floorId, e);
            throw BusinessException.systemError("刷新实际占比失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public List<FloorBusinessRatio> resetToAverage(Long floorId) {
        try {
            if (floorId == null) {
                throw BusinessException.badRequest("楼层ID不能为空");
            }

            return initFloorRatio(floorId, null, false);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("重置楼层业态配比失败, floorId: {}", floorId, e);
            throw BusinessException.systemError("重置楼层业态配比失败");
        }
    }

    @Override
    public FloorBusinessRatio calculateDeviation(FloorBusinessRatio ratio) {
        if (ratio == null) {
            return null;
        }

        BigDecimal target = ratio.getTargetRatio() != null ? ratio.getTargetRatio() : BigDecimal.ZERO;
        BigDecimal current = ratio.getCurrentRatio() != null ? ratio.getCurrentRatio() : BigDecimal.ZERO;

        ratio.setDeviation(current.subtract(target).setScale(2, RoundingMode.HALF_UP));
        return ratio;
    }

    @Override
    public Map<String, Object> getFloorStats(Long floorId) {
        try {
            if (floorId == null) {
                throw BusinessException.badRequest("楼层ID不能为空");
            }

            Map<String, Object> result = new HashMap<>();

            // 获取楼层铺位统计
            Map<String, Object> shopStats = baseMapper.selectFloorTotalStats(floorId);
            if (shopStats != null) {
                result.put("shopCount", shopStats.get("totalCount"));
                result.put("totalArea", shopStats.get("totalArea"));
            } else {
                result.put("shopCount", 0);
                result.put("totalArea", BigDecimal.ZERO);
            }

            // 获取楼层信息
            AssetFloor floor = assetFloorService.getById(floorId);
            if (floor != null) {
                result.put("floorName", floor.getFloorName());
                result.put("floorArea", floor.getTotalArea());
                result.put("rentableArea", floor.getRentableArea());
            }

            return result;
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("获取楼层统计信息失败, floorId: {}", floorId, e);
            throw BusinessException.systemError("获取楼层统计信息失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean createRatio(FloorBusinessRatio ratio) {
        try {
            if (ratio == null) {
                throw BusinessException.badRequest("配比信息不能为空");
            }
            if (ratio.getFloorId() == null) {
                throw BusinessException.badRequest("楼层ID不能为空");
            }
            if (ratio.getBusinessTypeId() == null) {
                throw BusinessException.badRequest("业态类型ID不能为空");
            }

            // 检查是否已存在相同记录
            List<FloorBusinessRatio> existing = baseMapper.selectByFloorId(ratio.getFloorId(), ratio.getYear());
            boolean alreadyExists = existing.stream()
                    .anyMatch(r -> r.getBusinessTypeId().equals(ratio.getBusinessTypeId()));
            if (alreadyExists) {
                throw BusinessException.badRequest("该楼层已存在此业态类型的配比记录");
            }

            // 设置默认值
            if (ratio.getTargetRatio() == null) {
                ratio.setTargetRatio(BigDecimal.ZERO);
            }
            if (ratio.getMinRatio() == null) {
                ratio.setMinRatio(BigDecimal.ZERO);
            }
            if (ratio.getMaxRatio() == null) {
                ratio.setMaxRatio(new BigDecimal("100.00"));
            }
            if (ratio.getStatus() == null) {
                ratio.setStatus(1);
            }

            return this.save(ratio);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("创建楼层业态配比失败", e);
            throw BusinessException.systemError("创建楼层业态配比失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deleteRatio(Long id) {
        try {
            if (id == null) {
                throw BusinessException.badRequest("配比ID不能为空");
            }
            return this.removeById(id);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("删除楼层业态配比失败, id: {}", id, e);
            throw BusinessException.systemError("删除楼层业态配比失败");
        }
    }
}
