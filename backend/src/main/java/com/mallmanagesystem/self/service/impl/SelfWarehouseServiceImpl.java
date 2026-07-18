package com.mallmanagesystem.self.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.self.dto.SelfWarehouseDTO;
import com.mallmanagesystem.self.dto.SelfWarehouseQueryDTO;
import com.mallmanagesystem.entity.SysDept;
import com.mallmanagesystem.mapper.SysDeptMapper;
import com.mallmanagesystem.self.entity.SelfWarehouse;
import com.mallmanagesystem.self.entity.SelfWarehouseLocation;
import com.mallmanagesystem.self.mapper.SelfWarehouseLocationMapper;
import com.mallmanagesystem.self.mapper.SelfWarehouseMapper;
import com.mallmanagesystem.self.service.ISelfWarehouseService;
import com.mallmanagesystem.self.vo.SelfWarehouseLocationVO;
import com.mallmanagesystem.self.vo.SelfWarehouseVO;
import com.mallmanagesystem.util.SecurityUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 自营仓库管理 Service 实现
 *
 * @author system
 * @since 2026-05-04
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SelfWarehouseServiceImpl extends ServiceImpl<SelfWarehouseMapper, SelfWarehouse>
        implements ISelfWarehouseService {

    private final SelfWarehouseLocationMapper locationMapper;
    private final SysDeptMapper deptMapper;

    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    /** 库存地点类型中文标签映射 */
    private static final Map<String, String> LOCATION_TYPE_LABELS = new HashMap<>();
    static {
        LOCATION_TYPE_LABELS.put("WAREHOUSE", "仓库");
        LOCATION_TYPE_LABELS.put("COUNTER", "柜台");
        LOCATION_TYPE_LABELS.put("DISTRIBUTION_CENTER", "采配中心");
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Long> create(SelfWarehouseDTO dto) {
        // 校验仓库编码唯一
        Long count = baseMapper.selectCount(
                new LambdaQueryWrapper<SelfWarehouse>()
                        .eq(SelfWarehouse::getWarehouseCode, dto.getWarehouseCode())
        );
        if (count > 0) {
            return Result.error("仓库编码已存在: " + dto.getWarehouseCode());
        }

        SelfWarehouse entity = new SelfWarehouse();
        BeanUtils.copyProperties(dto, entity);
        entity.setOrgId(SecurityUtils.getCurrentOrgId());
        entity.setCreateBy(SecurityUtils.getCurrentUsername());
        entity.setUpdateBy(SecurityUtils.getCurrentUsername());
        baseMapper.insert(entity);
        return Result.success(entity.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Void> update(SelfWarehouseDTO dto) {
        if (dto.getId() == null) {
            return Result.error("仓库ID不能为空");
        }
        SelfWarehouse existing = baseMapper.selectById(dto.getId());
        if (existing == null) {
            return Result.error("仓库不存在");
        }

        // 校验仓库编码唯一（排除自身）
        Long count = baseMapper.selectCount(
                new LambdaQueryWrapper<SelfWarehouse>()
                        .eq(SelfWarehouse::getWarehouseCode, dto.getWarehouseCode())
                        .ne(SelfWarehouse::getId, dto.getId())
        );
        if (count > 0) {
            return Result.error("仓库编码已存在: " + dto.getWarehouseCode());
        }

        SelfWarehouse entity = new SelfWarehouse();
        BeanUtils.copyProperties(dto, entity);
        entity.setUpdateBy(SecurityUtils.getCurrentUsername());
        baseMapper.updateById(entity);
        return Result.success();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Void> delete(Long id) {
        SelfWarehouse existing = baseMapper.selectById(id);
        if (existing == null) {
            return Result.error("仓库不存在");
        }

        // 检查是否有库位关联
        Long locationCount = locationMapper.selectCount(
                new LambdaQueryWrapper<SelfWarehouseLocation>()
                        .eq(SelfWarehouseLocation::getWarehouseId, id)
        );
        if (locationCount > 0) {
            return Result.error("该仓库下存在 " + locationCount + " 个库位，请先删除库位");
        }

        // 部门-库存地点绑定校验：检查删除后部门是否仍满足最低地点要求
        if (existing.getDeptId() != null) {
            SysDept dept = deptMapper.selectById(existing.getDeptId());
            if (dept != null && dept.getDeptCategory() != null) {
                String category = dept.getDeptCategory();
                // SALES/PURCHASE/WAREHOUSE 类型的部门必须至少有一个库存地点
                boolean requiresLocation = "SALES".equals(category)
                        || "PURCHASE".equals(category)
                        || "WAREHOUSE".equals(category);

                if (requiresLocation) {
                    // Count remaining active locations for this department (excluding the one being deleted)
                    Long remainingCount = baseMapper.selectCount(
                            new LambdaQueryWrapper<SelfWarehouse>()
                                    .eq(SelfWarehouse::getDeptId, existing.getDeptId())
                                    .ne(SelfWarehouse::getId, id)
                                    .eq(SelfWarehouse::getStatus, 1)
                    );
                    if (remainingCount == 0) {
                        return Result.error("该库存地点是所属部门的唯一地点，不能删除。请先为该部门创建其他库存地点。");
                    }

                    // SALES 部门额外校验：必须至少保留一个 COUNTER 类型地点
                    if ("SALES".equals(category) && "COUNTER".equals(existing.getLocationType())) {
                        Long counterCount = baseMapper.selectCount(
                                new LambdaQueryWrapper<SelfWarehouse>()
                                        .eq(SelfWarehouse::getDeptId, existing.getDeptId())
                                        .ne(SelfWarehouse::getId, id)
                                        .eq(SelfWarehouse::getLocationType, "COUNTER")
                                        .eq(SelfWarehouse::getStatus, 1)
                        );
                        if (counterCount == 0) {
                            return Result.error("该柜台是所属销售部门的唯一柜台，不能删除。销售部门必须至少有一个柜台。");
                        }
                    }
                }
            }
        }

        baseMapper.deleteById(id);
        return Result.success();
    }

    @Override
    public Result<SelfWarehouseVO> detail(Long id) {
        SelfWarehouse warehouse = baseMapper.selectById(id);
        if (warehouse == null) {
            return Result.error("仓库不存在");
        }

        SelfWarehouseVO vo = convertToVO(warehouse);

        // 加载关联库位
        List<SelfWarehouseLocation> locations = locationMapper.selectList(
                new LambdaQueryWrapper<SelfWarehouseLocation>()
                        .eq(SelfWarehouseLocation::getWarehouseId, id)
                        .orderByAsc(SelfWarehouseLocation::getLocationCode)
        );
        List<SelfWarehouseLocationVO> locationVOs = new ArrayList<>();
        for (SelfWarehouseLocation loc : locations) {
            SelfWarehouseLocationVO locVO = new SelfWarehouseLocationVO();
            BeanUtils.copyProperties(loc, locVO);
            if (loc.getCreateTime() != null) {
                locVO.setCreateTime(loc.getCreateTime().format(FORMATTER));
            }
            locationVOs.add(locVO);
        }
        vo.setLocations(locationVOs);

        return Result.success(vo);
    }

    @Override
    public Result<PageResult<SelfWarehouseVO>> page(SelfWarehouseQueryDTO dto) {
        Page<SelfWarehouse> page = new Page<>(dto.getPageNum(), dto.getPageSize());

        LambdaQueryWrapper<SelfWarehouse> wrapper = new LambdaQueryWrapper<>();
        // 关键字搜索（编码或名称）
        if (StringUtils.hasText(dto.getKeyword())) {
            wrapper.and(w -> w
                    .like(SelfWarehouse::getWarehouseCode, dto.getKeyword())
                    .or()
                    .like(SelfWarehouse::getWarehouseName, dto.getKeyword())
            );
        }
        if (StringUtils.hasText(dto.getLocationType())) {
            wrapper.eq(SelfWarehouse::getLocationType, dto.getLocationType());
        }
        if (dto.getOrgId() != null) {
            wrapper.eq(SelfWarehouse::getOrgId, dto.getOrgId());
        }
        if (dto.getDeptId() != null) {
            wrapper.eq(SelfWarehouse::getDeptId, dto.getDeptId());
        }
        if (dto.getStatus() != null) {
            wrapper.eq(SelfWarehouse::getStatus, dto.getStatus());
        }
        wrapper.orderByDesc(SelfWarehouse::getCreateTime);

        baseMapper.selectPage(page, wrapper);

        List<SelfWarehouseVO> voList = page.getRecords().stream()
                .map(this::convertToVO)
                .collect(Collectors.toList());

        PageResult<SelfWarehouseVO> pageResult = new PageResult<>(
                voList, page.getTotal(), page.getSize(), page.getCurrent()
        );
        return Result.success(pageResult);
    }

    @Override
    public Result<List<SelfWarehouseVO>> listAll() {
        List<SelfWarehouse> list = baseMapper.selectList(
                new LambdaQueryWrapper<SelfWarehouse>()
                        .eq(SelfWarehouse::getStatus, 1)
                        .orderByAsc(SelfWarehouse::getWarehouseCode)
        );
        List<SelfWarehouseVO> voList = list.stream()
                .map(this::convertToVO)
                .collect(Collectors.toList());
        return Result.success(voList);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Void> updateStatus(Long id, Integer status) {
        SelfWarehouse existing = baseMapper.selectById(id);
        if (existing == null) {
            return Result.error("仓库不存在");
        }
        SelfWarehouse entity = new SelfWarehouse();
        entity.setId(id);
        entity.setStatus(status);
        entity.setUpdateBy(SecurityUtils.getCurrentUsername());
        baseMapper.updateById(entity);
        return Result.success();
    }

    @Override
    public Result<List<SelfWarehouseVO>> listByDept(Long deptId) {
        if (deptId == null) {
            return Result.error("部门ID不能为空");
        }
        List<SelfWarehouse> list = baseMapper.selectList(
                new LambdaQueryWrapper<SelfWarehouse>()
                        .eq(SelfWarehouse::getDeptId, deptId)
                        .eq(SelfWarehouse::getStatus, 1)
                        .orderByAsc(SelfWarehouse::getLocationType)
                        .orderByAsc(SelfWarehouse::getWarehouseCode)
        );
        List<SelfWarehouseVO> voList = list.stream()
                .map(this::convertToVO)
                .collect(Collectors.toList());
        return Result.success(voList);
    }

    /**
     * 实体转 VO
     */
    private SelfWarehouseVO convertToVO(SelfWarehouse warehouse) {
        SelfWarehouseVO vo = new SelfWarehouseVO();
        BeanUtils.copyProperties(warehouse, vo);
        vo.setLocationTypeLabel(LOCATION_TYPE_LABELS.get(warehouse.getLocationType()));
        if (warehouse.getCreateTime() != null) {
            vo.setCreateTime(warehouse.getCreateTime().format(FORMATTER));
        }
        return vo;
    }
}
