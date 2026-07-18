package com.mallmanagesystem.self.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.self.dto.SelfStocktakingDTO;
import com.mallmanagesystem.self.dto.SelfStocktakingItemDTO;
import com.mallmanagesystem.self.dto.SelfStocktakingQueryDTO;
import com.mallmanagesystem.self.entity.SelfInventoryLoss;
import com.mallmanagesystem.self.entity.SelfStocktaking;
import com.mallmanagesystem.self.entity.SelfStocktakingItem;
import com.mallmanagesystem.self.mapper.SelfInventoryLossMapper;
import com.mallmanagesystem.self.mapper.SelfStocktakingItemMapper;
import com.mallmanagesystem.self.mapper.SelfStocktakingMapper;
import com.mallmanagesystem.self.service.ISelfStockService;
import com.mallmanagesystem.self.service.ISelfStocktakingService;
import com.mallmanagesystem.self.vo.SelfStocktakingItemVO;
import com.mallmanagesystem.self.vo.SelfStocktakingVO;
import com.mallmanagesystem.util.SecurityUtils;
import com.mallmanagesystem.workflow.service.IWorkflowService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 自营库存盘点 Service 实现
 *
 * @author system
 * @since 2026-05-04
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SelfStocktakingServiceImpl extends ServiceImpl<SelfStocktakingMapper, SelfStocktaking>
        implements ISelfStocktakingService {

    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final DateTimeFormatter STOCKTAKING_NO_DATE = DateTimeFormatter.ofPattern("yyyyMMdd");

    /** 盘点状态中文标签映射 */
    private static final Map<String, String> STATUS_LABELS = new HashMap<String, String>();
    static {
        STATUS_LABELS.put("DRAFT", "草稿");
        STATUS_LABELS.put("PENDING_APPROVAL", "审批中");
        STATUS_LABELS.put("APPROVED", "已审批");
        STATUS_LABELS.put("ADJUSTED", "已调整");
        STATUS_LABELS.put("CANCELLED", "已取消");
    }

    private final SelfStocktakingItemMapper stocktakingItemMapper;
    private final ISelfStockService stockService;
    private final SelfInventoryLossMapper inventoryLossMapper;
    @Lazy
    @Autowired
    private IWorkflowService workflowService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Long> create(SelfStocktakingDTO dto) {
        SelfStocktaking entity = new SelfStocktaking();
        BeanUtils.copyProperties(dto, entity);

        // 生成盘点单号: STK + yyyyMMdd + 4位序号
        entity.setStocktakingNo(generateStocktakingNo());
        entity.setStatus("DRAFT");
        entity.setOrgId(SecurityUtils.getCurrentOrgId());
        entity.setCreateBy(SecurityUtils.getCurrentUsername());
        entity.setUpdateBy(SecurityUtils.getCurrentUsername());

        // 解析盘点日期
        if (StringUtils.hasText(dto.getStocktakingDate())) {
            entity.setStocktakingDate(LocalDate.parse(dto.getStocktakingDate(), DATE_FORMATTER));
        }

        // 计算汇总数据
        calculateTotals(entity, dto.getItems());

        baseMapper.insert(entity);

        // 插入明细
        if (dto.getItems() != null && !dto.getItems().isEmpty()) {
            for (SelfStocktakingItemDTO itemDTO : dto.getItems()) {
                SelfStocktakingItem item = buildStocktakingItem(entity.getId(), itemDTO);
                stocktakingItemMapper.insert(item);
            }
        }

        return Result.success(entity.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Void> update(SelfStocktakingDTO dto) {
        if (dto.getId() == null) {
            return Result.error("盘点单ID不能为空");
        }
        SelfStocktaking existing = baseMapper.selectById(dto.getId());
        if (existing == null) {
            return Result.error("盘点单不存在");
        }
        if (!"DRAFT".equals(existing.getStatus())) {
            return Result.error("仅草稿状态可修改");
        }

        SelfStocktaking entity = new SelfStocktaking();
        BeanUtils.copyProperties(dto, entity);
        entity.setUpdateBy(SecurityUtils.getCurrentUsername());

        // 解析盘点日期
        if (StringUtils.hasText(dto.getStocktakingDate())) {
            entity.setStocktakingDate(LocalDate.parse(dto.getStocktakingDate(), DATE_FORMATTER));
        }

        // 重新计算汇总数据
        calculateTotals(entity, dto.getItems());

        baseMapper.updateById(entity);

        // 删除旧明细，插入新明细
        stocktakingItemMapper.delete(new LambdaQueryWrapper<SelfStocktakingItem>()
                .eq(SelfStocktakingItem::getStocktakingId, dto.getId()));
        if (dto.getItems() != null && !dto.getItems().isEmpty()) {
            for (SelfStocktakingItemDTO itemDTO : dto.getItems()) {
                SelfStocktakingItem item = buildStocktakingItem(dto.getId(), itemDTO);
                stocktakingItemMapper.insert(item);
            }
        }

        return Result.success();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Void> delete(Long id) {
        SelfStocktaking existing = baseMapper.selectById(id);
        if (existing == null) {
            return Result.error("盘点单不存在");
        }
        if (!"DRAFT".equals(existing.getStatus())) {
            return Result.error("仅草稿状态可删除");
        }

        // 先删除明细，再删除主表
        stocktakingItemMapper.delete(new LambdaQueryWrapper<SelfStocktakingItem>()
                .eq(SelfStocktakingItem::getStocktakingId, id));
        baseMapper.deleteById(id);
        return Result.success();
    }

    @Override
    public Result<SelfStocktakingVO> detail(Long id) {
        SelfStocktaking entity = baseMapper.selectById(id);
        if (entity == null) {
            return Result.error("盘点单不存在");
        }

        SelfStocktakingVO vo = convertToVO(entity);

        // 查询明细
        List<SelfStocktakingItem> items = stocktakingItemMapper.selectList(
                new LambdaQueryWrapper<SelfStocktakingItem>()
                        .eq(SelfStocktakingItem::getStocktakingId, id));
        List<SelfStocktakingItemVO> itemVOs = new ArrayList<>();
        for (SelfStocktakingItem item : items) {
            SelfStocktakingItemVO itemVO = new SelfStocktakingItemVO();
            BeanUtils.copyProperties(item, itemVO);
            itemVOs.add(itemVO);
        }
        vo.setItems(itemVOs);

        return Result.success(vo);
    }

    @Override
    public Result<PageResult<SelfStocktakingVO>> page(SelfStocktakingQueryDTO dto) {
        Page<SelfStocktaking> page = new Page<>(dto.getPageNum(), dto.getPageSize());

        LambdaQueryWrapper<SelfStocktaking> wrapper = new LambdaQueryWrapper<>();
        // 关键字搜索（盘点单号）
        if (StringUtils.hasText(dto.getKeyword())) {
            wrapper.like(SelfStocktaking::getStocktakingNo, dto.getKeyword());
        }
        if (dto.getWarehouseId() != null) {
            wrapper.eq(SelfStocktaking::getWarehouseId, dto.getWarehouseId());
        }
        if (StringUtils.hasText(dto.getStatus())) {
            wrapper.eq(SelfStocktaking::getStatus, dto.getStatus());
        }
        // 日期范围筛选
        if (StringUtils.hasText(dto.getStartDate())) {
            wrapper.ge(SelfStocktaking::getStocktakingDate, LocalDate.parse(dto.getStartDate(), DATE_FORMATTER));
        }
        if (StringUtils.hasText(dto.getEndDate())) {
            wrapper.le(SelfStocktaking::getStocktakingDate, LocalDate.parse(dto.getEndDate(), DATE_FORMATTER));
        }
        wrapper.orderByDesc(SelfStocktaking::getCreateTime);

        baseMapper.selectPage(page, wrapper);

        List<SelfStocktakingVO> voList = page.getRecords().stream()
                .map(this::convertToVO)
                .collect(Collectors.toList());

        PageResult<SelfStocktakingVO> pageResult = new PageResult<>(
                voList, page.getTotal(), page.getSize(), page.getCurrent()
        );
        return Result.success(pageResult);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Void> recordActual(Long id, List<SelfStocktakingItemDTO> items) {
        SelfStocktaking stocktaking = baseMapper.selectById(id);
        if (stocktaking == null) {
            return Result.error("盘点单不存在");
        }
        if (!"DRAFT".equals(stocktaking.getStatus())) {
            return Result.error("仅草稿状态可录入实盘");
        }

        // 更新每个明细的实盘数量
        for (SelfStocktakingItemDTO itemDTO : items) {
            // 查找现有明细
            LambdaQueryWrapper<SelfStocktakingItem> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(SelfStocktakingItem::getStocktakingId, id)
                    .eq(SelfStocktakingItem::getSkuId, itemDTO.getSkuId());
            SelfStocktakingItem existingItem = stocktakingItemMapper.selectOne(wrapper);

            if (existingItem != null) {
                // 更新实盘数量
                SelfStocktakingItem updateItem = new SelfStocktakingItem();
                updateItem.setId(existingItem.getId());
                updateItem.setActualQty(itemDTO.getActualQty());

                // 计算差异数量
                int diffQty = itemDTO.getActualQty() - existingItem.getSystemQty();
                updateItem.setDiffQty(diffQty);

                // 计算差异金额
                BigDecimal diffAmount = new BigDecimal(diffQty).multiply(existingItem.getUnitCost());
                updateItem.setDiffAmount(diffAmount);

                stocktakingItemMapper.updateById(updateItem);
            }
        }

        // 重新计算并更新主表汇总
        recalculateTotals(id);

        return Result.success();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Void> submit(Long id) {
        SelfStocktaking stocktaking = baseMapper.selectById(id);
        if (stocktaking == null) {
            return Result.error("盘点单不存在");
        }
        if (!"DRAFT".equals(stocktaking.getStatus())) {
            return Result.error("仅草稿状态可提交");
        }

        // 更新状态为审批中
        LambdaUpdateWrapper<SelfStocktaking> wrapper = new LambdaUpdateWrapper<>();
        wrapper.eq(SelfStocktaking::getId, id)
                .set(SelfStocktaking::getStatus, "PENDING_APPROVAL")
                .set(SelfStocktaking::getUpdateBy, SecurityUtils.getCurrentUsername());
        baseMapper.update(null, wrapper);

        // 启动工作流
        try {
            Map<String, Object> variables = new HashMap<>();
            Long processInstanceId = workflowService.startProcess(
                    "SELF_INVENTORY_ADJUSTMENT",
                    "SELF_INVENTORY_ADJUSTMENT",
                    id,
                    "库存盘点 - " + stocktaking.getStocktakingNo(),
                    variables
            );

            // 保存流程实例ID
            LambdaUpdateWrapper<SelfStocktaking> wrapper2 = new LambdaUpdateWrapper<>();
            wrapper2.eq(SelfStocktaking::getId, id)
                    .set(SelfStocktaking::getWorkflowInstanceId, processInstanceId);
            baseMapper.update(null, wrapper2);
        } catch (Exception e) {
            log.error("启动工作流失败", e);
            // 工作流启动失败，回退状态
            LambdaUpdateWrapper<SelfStocktaking> wrapper3 = new LambdaUpdateWrapper<>();
            wrapper3.eq(SelfStocktaking::getId, id)
                    .set(SelfStocktaking::getStatus, "DRAFT");
            baseMapper.update(null, wrapper3);
            return Result.error("启动工作流失败: " + e.getMessage());
        }

        return Result.success();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Void> adjustStock(Long id) {
        SelfStocktaking stocktaking = baseMapper.selectById(id);
        if (stocktaking == null) {
            return Result.error("盘点单不存在");
        }
        if (!"APPROVED".equals(stocktaking.getStatus())) {
            return Result.error("仅已审批状态可调整库存");
        }

        // 查询所有明细
        List<SelfStocktakingItem> items = stocktakingItemMapper.selectList(
                new LambdaQueryWrapper<SelfStocktakingItem>()
                        .eq(SelfStocktakingItem::getStocktakingId, id));

        LocalDate businessDate = stocktaking.getStocktakingDate() != null ? stocktaking.getStocktakingDate() : LocalDate.now();

        // 处理每个明细的差异
        for (SelfStocktakingItem item : items) {
            if (item.getDiffQty() != null && item.getDiffQty() != 0) {
                if (item.getDiffQty() > 0) {
                    // 盘盈：增加库存
                    stockService.increaseStock(
                            stocktaking.getOrgId(),
                            stocktaking.getDeptId(),
                            stocktaking.getWarehouseId(),
                            item.getSkuId(),
                            item.getDiffQty(),
                            item.getUnitCost(),
                            null,  // batchNo
                            null,  // inboundId
                            null,  // inboundItemId
                            businessDate
                    );
                } else {
                    // 盘亏：减少库存（取绝对值）
                    stockService.decreaseStock(
                            stocktaking.getOrgId(),
                            stocktaking.getDeptId(),
                            stocktaking.getWarehouseId(),
                            item.getSkuId(),
                            Math.abs(item.getDiffQty()),
                            item.getUnitCost(),
                            null   // batchNo
                    );
                }

                // 创建损溢记录（用于审计追踪）
                SelfInventoryLoss loss = new SelfInventoryLoss();
                loss.setOrgId(stocktaking.getOrgId());
                loss.setDeptId(stocktaking.getDeptId());
                loss.setWarehouseId(stocktaking.getWarehouseId());
                loss.setSkuId(item.getSkuId());
                loss.setSkuCode(item.getSkuCode());
                loss.setSkuName(item.getSkuName());
                loss.setLossType("STOCKTAKING");
                loss.setSourceId(id);
                loss.setLossDate(businessDate);
                loss.setQty(item.getDiffQty());
                loss.setUnitCost(item.getUnitCost());
                loss.setAmount(item.getDiffAmount());
                loss.setStatus("CONFIRMED");
                loss.setRemark("盘点自动生成: " + stocktaking.getStocktakingNo());
                loss.setCreateBy(SecurityUtils.getCurrentUsername());
                loss.setUpdateBy(SecurityUtils.getCurrentUsername());
                inventoryLossMapper.insert(loss);
            }
        }

        // 更新状态为已调整
        LambdaUpdateWrapper<SelfStocktaking> wrapper = new LambdaUpdateWrapper<>();
        wrapper.eq(SelfStocktaking::getId, id)
                .set(SelfStocktaking::getStatus, "ADJUSTED")
                .set(SelfStocktaking::getUpdateBy, SecurityUtils.getCurrentUsername());
        baseMapper.update(null, wrapper);

        return Result.success();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Void> cancel(Long id) {
        SelfStocktaking existing = baseMapper.selectById(id);
        if (existing == null) {
            return Result.error("盘点单不存在");
        }
        if (!"DRAFT".equals(existing.getStatus()) && !"PENDING_APPROVAL".equals(existing.getStatus())) {
            return Result.error("仅草稿或审批中状态可取消");
        }

        // 更新状态为已取消
        LambdaUpdateWrapper<SelfStocktaking> wrapper = new LambdaUpdateWrapper<>();
        wrapper.eq(SelfStocktaking::getId, id)
                .set(SelfStocktaking::getStatus, "CANCELLED")
                .set(SelfStocktaking::getUpdateBy, SecurityUtils.getCurrentUsername());
        baseMapper.update(null, wrapper);

        return Result.success();
    }

    // =================== 私有辅助方法 ===================

    /**
     * 生成盘点单号: STK + yyyyMMdd + 4位序号
     */
    private String generateStocktakingNo() {
        String datePart = LocalDate.now().format(STOCKTAKING_NO_DATE);
        String prefix = "STK" + datePart;

        // 查询当天最大编号
        LambdaQueryWrapper<SelfStocktaking> wrapper = new LambdaQueryWrapper<>();
        wrapper.likeRight(SelfStocktaking::getStocktakingNo, prefix)
                .orderByDesc(SelfStocktaking::getStocktakingNo)
                .last("LIMIT 1");
        SelfStocktaking last = baseMapper.selectOne(wrapper);

        int seq = 1;
        if (last != null && last.getStocktakingNo() != null) {
            String lastNo = last.getStocktakingNo();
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
     * 计算汇总数据
     */
    private void calculateTotals(SelfStocktaking stocktaking, List<SelfStocktakingItemDTO> items) {
        if (items == null || items.isEmpty()) {
            stocktaking.setTotalSystemQty(0);
            stocktaking.setTotalActualQty(0);
            stocktaking.setTotalDiffQty(0);
            stocktaking.setTotalDiffAmount(BigDecimal.ZERO);
            return;
        }

        int totalSystemQty = 0;
        int totalActualQty = 0;
        int totalDiffQty = 0;
        BigDecimal totalDiffAmount = BigDecimal.ZERO;

        for (SelfStocktakingItemDTO itemDTO : items) {
            totalSystemQty += itemDTO.getSystemQty();
            if (itemDTO.getActualQty() != null) {
                totalActualQty += itemDTO.getActualQty();
                int diffQty = itemDTO.getActualQty() - itemDTO.getSystemQty();
                totalDiffQty += diffQty;
                if (itemDTO.getUnitCost() != null) {
                    totalDiffAmount = totalDiffAmount.add(new BigDecimal(diffQty).multiply(itemDTO.getUnitCost()));
                }
            }
        }

        stocktaking.setTotalSystemQty(totalSystemQty);
        stocktaking.setTotalActualQty(totalActualQty);
        stocktaking.setTotalDiffQty(totalDiffQty);
        stocktaking.setTotalDiffAmount(totalDiffAmount);
    }

    /**
     * 重新计算并更新主表汇总
     */
    private void recalculateTotals(Long stocktakingId) {
        // 查询所有明细
        List<SelfStocktakingItem> items = stocktakingItemMapper.selectList(
                new LambdaQueryWrapper<SelfStocktakingItem>()
                        .eq(SelfStocktakingItem::getStocktakingId, stocktakingId));

        int totalSystemQty = 0;
        int totalActualQty = 0;
        int totalDiffQty = 0;
        BigDecimal totalDiffAmount = BigDecimal.ZERO;

        for (SelfStocktakingItem item : items) {
            totalSystemQty += item.getSystemQty();
            if (item.getActualQty() != null) {
                totalActualQty += item.getActualQty();
            }
            if (item.getDiffQty() != null) {
                totalDiffQty += item.getDiffQty();
            }
            if (item.getDiffAmount() != null) {
                totalDiffAmount = totalDiffAmount.add(item.getDiffAmount());
            }
        }

        // 更新主表
        SelfStocktaking updateEntity = new SelfStocktaking();
        updateEntity.setId(stocktakingId);
        updateEntity.setTotalSystemQty(totalSystemQty);
        updateEntity.setTotalActualQty(totalActualQty);
        updateEntity.setTotalDiffQty(totalDiffQty);
        updateEntity.setTotalDiffAmount(totalDiffAmount);
        baseMapper.updateById(updateEntity);
    }

    /**
     * 构建盘点明细实体
     */
    private SelfStocktakingItem buildStocktakingItem(Long stocktakingId, SelfStocktakingItemDTO itemDTO) {
        SelfStocktakingItem item = new SelfStocktakingItem();
        item.setStocktakingId(stocktakingId);
        item.setSkuId(itemDTO.getSkuId());
        item.setSkuCode(itemDTO.getSkuCode());
        item.setSkuName(itemDTO.getSkuName());
        item.setSpecValues(itemDTO.getSpecValues());
        item.setSystemQty(itemDTO.getSystemQty());
        item.setActualQty(itemDTO.getActualQty());
        item.setUnitCost(itemDTO.getUnitCost());

        // 计算差异
        if (itemDTO.getActualQty() != null) {
            int diffQty = itemDTO.getActualQty() - itemDTO.getSystemQty();
            item.setDiffQty(diffQty);
            if (itemDTO.getUnitCost() != null) {
                item.setDiffAmount(new BigDecimal(diffQty).multiply(itemDTO.getUnitCost()));
            }
        }

        return item;
    }

    /**
     * 实体转 VO
     */
    private SelfStocktakingVO convertToVO(SelfStocktaking entity) {
        SelfStocktakingVO vo = new SelfStocktakingVO();
        BeanUtils.copyProperties(entity, vo);
        // 状态标签
        vo.setStatusLabel(STATUS_LABELS.get(entity.getStatus()));
        // 日期格式化
        if (entity.getStocktakingDate() != null) {
            vo.setStocktakingDate(entity.getStocktakingDate().format(DATE_FORMATTER));
        }
        // 创建时间格式化
        if (entity.getCreateTime() != null) {
            vo.setCreateTime(entity.getCreateTime().format(FORMATTER));
        }
        return vo;
    }
}
