package com.mallmanagesystem.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.mallmanagesystem.common.BusinessException;
import com.mallmanagesystem.entity.BaseBusinessType;
import com.mallmanagesystem.entity.OrgBusinessRatio;
import com.mallmanagesystem.entity.SysOrganization;
import com.mallmanagesystem.mapper.OrgBusinessRatioMapper;
import com.mallmanagesystem.mapper.SysOrganizationMapper;
import com.mallmanagesystem.service.IBaseBusinessTypeService;
import com.mallmanagesystem.service.IOrgBusinessRatioService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * 项目业态配比Service实现类
 *
 * @author system
 * @version 1.0.0
 * @since 2026-02-14
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class OrgBusinessRatioServiceImpl extends ServiceImpl<OrgBusinessRatioMapper, OrgBusinessRatio> implements IOrgBusinessRatioService {

    private final IBaseBusinessTypeService businessTypeService;
    private final SysOrganizationMapper sysOrganizationMapper;

    @Override
    public List<OrgBusinessRatio> getRatiosByOrgId(Long orgId, Integer year) {
        try {
            return baseMapper.selectByOrgIdWithTypeInfo(orgId, year);
        } catch (Exception e) {
            log.error("获取项目业态配比失败, orgId: {}, year: {}", orgId, year, e);
            throw BusinessException.systemError("获取业态配比失败");
        }
    }

    @Override
    public OrgBusinessRatio getRatioById(Long id) {
        try {
            if (id == null) {
                throw BusinessException.badRequest("配比ID不能为空");
            }
            OrgBusinessRatio ratio = this.getById(id);
            if (ratio == null || ratio.getDeleted() == 1) {
                throw BusinessException.notFound("业态配比不存在");
            }
            return ratio;
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("获取业态配比详情失败, id: {}", id, e);
            throw BusinessException.systemError("获取业态配比失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean createRatio(OrgBusinessRatio ratio) {
        try {
            // 检查是否已存在
            LambdaQueryWrapper<OrgBusinessRatio> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.eq(OrgBusinessRatio::getOrgId, ratio.getOrgId())
                    .eq(OrgBusinessRatio::getBusinessTypeId, ratio.getBusinessTypeId())
                    .eq(OrgBusinessRatio::getYear, ratio.getYear())
                    .eq(OrgBusinessRatio::getDeleted, 0);
            if (this.count(queryWrapper) > 0) {
                throw BusinessException.badRequest("该业态配比已存在");
            }

            ratio.setDeleted(0);
            if (ratio.getStatus() == null) {
                ratio.setStatus(1);
            }
            if (ratio.getCurrentRatio() == null) {
                ratio.setCurrentRatio(BigDecimal.ZERO);
            }
            if (ratio.getTotalArea() == null) {
                ratio.setTotalArea(BigDecimal.ZERO);
            }
            if (ratio.getTotalCount() == null) {
                ratio.setTotalCount(0);
            }

            return this.save(ratio);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("创建业态配比失败", e);
            throw BusinessException.systemError("创建业态配比失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean updateRatio(OrgBusinessRatio ratio) {
        try {
            if (ratio.getId() == null) {
                throw BusinessException.badRequest("配比ID不能为空");
            }

            OrgBusinessRatio existing = this.getById(ratio.getId());
            if (existing == null || existing.getDeleted() == 1) {
                throw BusinessException.notFound("业态配比不存在");
            }

            return this.updateById(ratio);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("更新业态配比失败", e);
            throw BusinessException.systemError("更新业态配比失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deleteRatio(Long id) {
        try {
            LambdaUpdateWrapper<OrgBusinessRatio> updateWrapper = new LambdaUpdateWrapper<>();
            updateWrapper.eq(OrgBusinessRatio::getId, id)
                    .set(OrgBusinessRatio::getDeleted, 1);
            return this.update(updateWrapper);
        } catch (Exception e) {
            log.error("删除业态配比失败, id: {}", id, e);
            throw BusinessException.systemError("删除业态配比失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean batchSaveRatios(Long orgId, Integer year, List<OrgBusinessRatio> ratios) {
        try {
            // 物理删除现有配比（唯一索引 uk_org_type_year 不含 deleted，逻辑删除会冲突）
            baseMapper.physicalDeleteByOrgAndYear(orgId, year);

            // 保存新配比
            if (ratios != null && !ratios.isEmpty()) {
                for (OrgBusinessRatio ratio : ratios) {
                    ratio.setId(null); // 确保是新增
                    ratio.setOrgId(orgId);
                    ratio.setYear(year);
                    ratio.setDeleted(0);
                    if (ratio.getStatus() == null) {
                        ratio.setStatus(1);
                    }
                }
                return this.saveBatch(ratios);
            }
            return true;
        } catch (Exception e) {
            log.error("批量保存业态配比失败, orgId: {}, year: {}", orgId, year, e);
            throw BusinessException.systemError("批量保存业态配比失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean initRatiosForOrg(Long orgId, Integer year) {
        try {
            // 获取所有一级业态分类
            List<BaseBusinessType> level1Types = businessTypeService.getBusinessTypesByLevel(1);
            if (level1Types.isEmpty()) {
                log.warn("没有找到一级业态分类，无法初始化配比");
                return false;
            }

            // 获取已有配比的业态ID集合
            LambdaQueryWrapper<OrgBusinessRatio> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.eq(OrgBusinessRatio::getOrgId, orgId)
                    .eq(OrgBusinessRatio::getYear, year)
                    .eq(OrgBusinessRatio::getDeleted, 0);
            List<OrgBusinessRatio> existingList = this.list(queryWrapper);
            List<Long> existingTypeIds = new java.util.ArrayList<>();
            for (OrgBusinessRatio r : existingList) {
                if (r.getBusinessTypeId() != null) {
                    existingTypeIds.add(r.getBusinessTypeId());
                }
            }

            // 筛选出尚未配比的业态，增量补充
            List<BaseBusinessType> missingTypes = new java.util.ArrayList<>();
            for (BaseBusinessType type : level1Types) {
                if (!existingTypeIds.contains(type.getId())) {
                    missingTypes.add(type);
                }
            }

            if (missingTypes.isEmpty()) {
                log.info("项目{}年度{}业态配比已完整，无需补充", orgId, year);
                return true;
            }

            // 为缺失业态创建配比（目标占比默认0，由用户手动调整）
            for (BaseBusinessType type : missingTypes) {
                OrgBusinessRatio ratio = new OrgBusinessRatio();
                ratio.setOrgId(orgId);
                ratio.setBusinessTypeId(type.getId());
                ratio.setYear(year);
                ratio.setTargetRatio(BigDecimal.ZERO);
                ratio.setMinRatio(BigDecimal.ZERO);
                ratio.setMaxRatio(new BigDecimal("100.00"));
                ratio.setCurrentRatio(BigDecimal.ZERO);
                ratio.setTotalArea(BigDecimal.ZERO);
                ratio.setTotalCount(0);
                ratio.setStatus(1);
                ratio.setDeleted(0);
                this.save(ratio);
            }

            // 首次初始化（无任何已有配比）时平均分配
            if (existingList.isEmpty() && !level1Types.isEmpty()) {
                BigDecimal targetRatio = BigDecimal.valueOf(100.0 / level1Types.size())
                        .setScale(2, BigDecimal.ROUND_HALF_UP);
                LambdaUpdateWrapper<OrgBusinessRatio> updateWrapper = new LambdaUpdateWrapper<>();
                updateWrapper.eq(OrgBusinessRatio::getOrgId, orgId)
                        .eq(OrgBusinessRatio::getYear, year)
                        .set(OrgBusinessRatio::getTargetRatio, targetRatio);
                this.update(updateWrapper);
            }

            log.info("为项目{}年度{}补充了{}个业态配比", orgId, year, missingTypes.size());
            return true;
        } catch (Exception e) {
            log.error("初始化项目业态配比失败, orgId: {}, year: {}", orgId, year, e);
            throw BusinessException.systemError("初始化业态配比失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean updateCurrentRatios(Long orgId, Integer year) {
        try {
            // 1. 按业态统计该项目下所有铺位面积和数量（含未分配业态的铺位，businessTypeId 为 null）
            List<Map<String, Object>> shopStats = baseMapper.selectShopStatsByOrg(orgId);

            // 2. 计算总可租赁面积基数
            BigDecimal totalRentable;
            SysOrganization org = sysOrganizationMapper.selectById(orgId);
            if (org != null && org.getRentableArea() != null && org.getRentableArea().compareTo(BigDecimal.ZERO) > 0) {
                totalRentable = org.getRentableArea();
            } else {
                // 没有配置可租赁面积时，用所有铺位面积之和作为基数
                Map<String, Object> summary = baseMapper.selectShopSummaryByOrg(orgId);
                totalRentable = summary != null ? new BigDecimal(String.valueOf(summary.get("totalArea"))) : BigDecimal.ZERO;
            }

            // 3. 获取当前配比记录
            List<OrgBusinessRatio> ratios = this.getRatiosByOrgId(orgId, year);

            // 4. 逐条更新 currentRatio / totalArea / totalCount
            for (OrgBusinessRatio ratio : ratios) {
                BigDecimal typeArea = BigDecimal.ZERO;
                int typeCount = 0;

                for (Map<String, Object> stat : shopStats) {
                    Object btId = stat.get("businessTypeId");
                    // 匹配已分配业态的铺位（btId 为 null 的是未分配，跳过）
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

                LambdaUpdateWrapper<OrgBusinessRatio> updateWrapper = new LambdaUpdateWrapper<>();
                updateWrapper.eq(OrgBusinessRatio::getId, ratio.getId())
                        .set(OrgBusinessRatio::getCurrentRatio, currentRatio)
                        .set(OrgBusinessRatio::getTotalArea, typeArea)
                        .set(OrgBusinessRatio::getTotalCount, typeCount);
                this.update(updateWrapper);
            }

            log.info("更新项目业态实际占比完成, orgId: {}, year: {}, 统计{}个业态", orgId, year, shopStats.size());
            return true;
        } catch (Exception e) {
            log.error("更新实际占比失败, orgId: {}, year: {}", orgId, year, e);
            throw BusinessException.systemError("更新实际占比失败");
        }
    }

    @Override
    public Map<String, Object> getShopSummary(Long orgId) {
        Map<String, Object> summary = baseMapper.selectShopSummaryByOrg(orgId);
        if (summary == null) {
            summary = new java.util.HashMap<>();
            summary.put("totalArea", BigDecimal.ZERO);
            summary.put("totalCount", 0);
        }
        return summary;
    }
}
