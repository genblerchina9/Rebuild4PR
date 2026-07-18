package com.mallmanagesystem.self.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.self.dto.SelfInventoryLossDTO;
import com.mallmanagesystem.self.dto.SelfInventoryLossQueryDTO;
import com.mallmanagesystem.self.entity.SelfInventoryLoss;
import com.mallmanagesystem.self.mapper.SelfInventoryLossMapper;
import com.mallmanagesystem.self.service.ISelfInventoryLossService;
import com.mallmanagesystem.self.service.ISelfStockService;
import com.mallmanagesystem.self.vo.SelfInventoryLossVO;
import com.mallmanagesystem.util.SecurityUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 自营库存损溢管理 Service 实现
 *
 * @author system
 * @since 2026-05-04
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SelfInventoryLossServiceImpl extends ServiceImpl<SelfInventoryLossMapper, SelfInventoryLoss>
        implements ISelfInventoryLossService {

    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final DateTimeFormatter LOSS_NO_DATE = DateTimeFormatter.ofPattern("yyyyMMdd");

    /** 损溢状态中文标签映射 */
    private static final Map<String, String> STATUS_LABELS = new HashMap<String, String>();
    static {
        STATUS_LABELS.put("DRAFT", "草稿");
        STATUS_LABELS.put("CONFIRMED", "已确认");
    }

    /** 损溢类型中文标签映射 */
    private static final Map<String, String> LOSS_TYPE_LABELS = new HashMap<String, String>();
    static {
        LOSS_TYPE_LABELS.put("STOCKTAKING", "盘点损溢");
        LOSS_TYPE_LABELS.put("DAMAGE", "报损");
        LOSS_TYPE_LABELS.put("OTHER", "其他");
    }

    private final ISelfStockService stockService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Long> create(SelfInventoryLossDTO dto) {
        SelfInventoryLoss entity = new SelfInventoryLoss();
        BeanUtils.copyProperties(dto, entity);

        // 生成损溢单号: LOS + yyyyMMdd + 4位序号
        entity.setLossNo(generateLossNo());
        entity.setStatus("DRAFT");
        entity.setCreateBy(SecurityUtils.getCurrentUsername());
        entity.setUpdateBy(SecurityUtils.getCurrentUsername());

        // 解析损溢日期
        if (StringUtils.hasText(dto.getLossDate())) {
            entity.setLossDate(LocalDate.parse(dto.getLossDate(), DATE_FORMATTER));
        }

        // 计算金额 = 数量 * 单价
        if (dto.getQty() != null && dto.getUnitCost() != null) {
            BigDecimal qty = new BigDecimal(dto.getQty());
            entity.setAmount(qty.multiply(dto.getUnitCost()));
        }

        baseMapper.insert(entity);
        return Result.success(entity.getId());
    }

    @Override
    public Result<SelfInventoryLossVO> detail(Long id) {
        SelfInventoryLoss entity = baseMapper.selectById(id);
        if (entity == null) {
            return Result.error("损溢单不存在");
        }

        SelfInventoryLossVO vo = convertToVO(entity);
        return Result.success(vo);
    }

    @Override
    public Result<PageResult<SelfInventoryLossVO>> page(SelfInventoryLossQueryDTO dto) {
        Page<SelfInventoryLoss> page = new Page<>(dto.getPageNum(), dto.getPageSize());

        LambdaQueryWrapper<SelfInventoryLoss> wrapper = new LambdaQueryWrapper<>();
        // 关键字搜索（损溢单号或SKU名称）
        if (StringUtils.hasText(dto.getKeyword())) {
            wrapper.and(w -> w
                    .like(SelfInventoryLoss::getLossNo, dto.getKeyword())
                    .or()
                    .like(SelfInventoryLoss::getSkuName, dto.getKeyword())
            );
        }
        if (dto.getWarehouseId() != null) {
            wrapper.eq(SelfInventoryLoss::getWarehouseId, dto.getWarehouseId());
        }
        if (StringUtils.hasText(dto.getLossType())) {
            wrapper.eq(SelfInventoryLoss::getLossType, dto.getLossType());
        }
        if (StringUtils.hasText(dto.getStatus())) {
            wrapper.eq(SelfInventoryLoss::getStatus, dto.getStatus());
        }
        // 日期范围筛选
        if (StringUtils.hasText(dto.getStartDate())) {
            wrapper.ge(SelfInventoryLoss::getLossDate, LocalDate.parse(dto.getStartDate(), DATE_FORMATTER));
        }
        if (StringUtils.hasText(dto.getEndDate())) {
            wrapper.le(SelfInventoryLoss::getLossDate, LocalDate.parse(dto.getEndDate(), DATE_FORMATTER));
        }
        wrapper.orderByDesc(SelfInventoryLoss::getCreateTime);

        baseMapper.selectPage(page, wrapper);

        java.util.List<SelfInventoryLossVO> voList = page.getRecords().stream()
                .map(this::convertToVO)
                .collect(Collectors.toList());

        PageResult<SelfInventoryLossVO> pageResult = new PageResult<>(
                voList, page.getTotal(), page.getSize(), page.getCurrent()
        );
        return Result.success(pageResult);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Void> confirm(Long id) {
        SelfInventoryLoss entity = baseMapper.selectById(id);
        if (entity == null) {
            return Result.error("损溢单不存在");
        }
        if (!"DRAFT".equals(entity.getStatus())) {
            return Result.error("仅草稿状态可确认");
        }

        // 根据数量正负触发库存增减
        if (entity.getQty() != null && entity.getQty() != 0) {
            LocalDate businessDate = entity.getLossDate() != null ? entity.getLossDate() : LocalDate.now();

            if (entity.getQty() > 0) {
                // 盘盈：增加库存
                stockService.increaseStock(
                        entity.getOrgId(),
                        entity.getDeptId(),
                        entity.getWarehouseId(),
                        entity.getSkuId(),
                        entity.getQty(),
                        entity.getUnitCost(),
                        null,  // batchNo
                        null,  // inboundId
                        null,  // inboundItemId
                        businessDate
                );
            } else {
                // 盘亏：减少库存（取绝对值）
                stockService.decreaseStock(
                        entity.getOrgId(),
                        entity.getDeptId(),
                        entity.getWarehouseId(),
                        entity.getSkuId(),
                        Math.abs(entity.getQty()),
                        entity.getUnitCost(),
                        null   // batchNo
                );
            }
        }

        // 更新状态为已确认
        SelfInventoryLoss updateEntity = new SelfInventoryLoss();
        updateEntity.setId(id);
        updateEntity.setStatus("CONFIRMED");
        updateEntity.setUpdateBy(SecurityUtils.getCurrentUsername());
        baseMapper.updateById(updateEntity);

        return Result.success();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Void> delete(Long id) {
        SelfInventoryLoss existing = baseMapper.selectById(id);
        if (existing == null) {
            return Result.error("损溢单不存在");
        }
        if (!"DRAFT".equals(existing.getStatus())) {
            return Result.error("仅草稿状态可删除");
        }

        baseMapper.deleteById(id);
        return Result.success();
    }

    // =================== 私有辅助方法 ===================

    /**
     * 生成损溢单号: LOS + yyyyMMdd + 4位序号
     */
    private String generateLossNo() {
        String datePart = LocalDate.now().format(LOSS_NO_DATE);
        String prefix = "LOS" + datePart;

        // 查询当天最大编号
        LambdaQueryWrapper<SelfInventoryLoss> wrapper = new LambdaQueryWrapper<>();
        wrapper.likeRight(SelfInventoryLoss::getLossNo, prefix)
                .orderByDesc(SelfInventoryLoss::getLossNo)
                .last("LIMIT 1");
        SelfInventoryLoss last = baseMapper.selectOne(wrapper);

        int seq = 1;
        if (last != null && last.getLossNo() != null) {
            String lastNo = last.getLossNo();
            String seqStr = lastNo.substring(prefix.length());
            try {
                seq = Integer.parseInt(seqStr) + 1;
            } catch (NumberFormatException e) {
                seq = 1;
            }
        }
        return prefix + String.format("%04d", seq);
    }

    /**
     * 实体转 VO
     */
    private SelfInventoryLossVO convertToVO(SelfInventoryLoss entity) {
        SelfInventoryLossVO vo = new SelfInventoryLossVO();
        BeanUtils.copyProperties(entity, vo);
        // 状态标签
        vo.setStatusLabel(STATUS_LABELS.get(entity.getStatus()));
        // 损溢类型标签
        vo.setLossTypeLabel(LOSS_TYPE_LABELS.get(entity.getLossType()));
        // 日期格式化
        if (entity.getLossDate() != null) {
            vo.setLossDate(entity.getLossDate().format(DATE_FORMATTER));
        }
        // 创建时间格式化
        if (entity.getCreateTime() != null) {
            vo.setCreateTime(entity.getCreateTime().format(FORMATTER));
        }
        return vo;
    }
}
