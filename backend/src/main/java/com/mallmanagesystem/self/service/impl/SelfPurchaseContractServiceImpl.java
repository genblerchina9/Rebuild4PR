package com.mallmanagesystem.self.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.self.dto.SelfPurchaseContractDTO;
import com.mallmanagesystem.self.dto.SelfPurchaseContractQueryDTO;
import com.mallmanagesystem.self.entity.SelfPurchaseContract;
import com.mallmanagesystem.self.mapper.SelfPurchaseContractMapper;
import com.mallmanagesystem.self.service.ISelfPurchaseContractService;
import com.mallmanagesystem.self.vo.SelfPurchaseContractVO;
import com.mallmanagesystem.util.SecurityUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 自营采购合同 Service 实现
 *
 * @author system
 * @since 2026-05-04
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SelfPurchaseContractServiceImpl extends ServiceImpl<SelfPurchaseContractMapper, SelfPurchaseContract>
        implements ISelfPurchaseContractService {

    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final DateTimeFormatter CONTRACT_NO_DATE = DateTimeFormatter.ofPattern("yyyyMMdd");

    /** 合同状态中文标签映射 */
    private static final Map<String, String> STATUS_LABELS = new HashMap<>();
    static {
        STATUS_LABELS.put("DRAFT", "草稿");
        STATUS_LABELS.put("PENDING", "审批中");
        STATUS_LABELS.put("ACTIVE", "已生效");
        STATUS_LABELS.put("REJECTED", "已驳回");
        STATUS_LABELS.put("TERMINATED", "已终止");
        STATUS_LABELS.put("EXPIRED", "已到期");
        STATUS_LABELS.put("CANCELLED", "已取消");
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Long> create(SelfPurchaseContractDTO dto) {
        SelfPurchaseContract entity = new SelfPurchaseContract();
        BeanUtils.copyProperties(dto, entity);

        // 生成合同编号: PCG + yyyyMMdd + 4位序号
        entity.setContractNo(generateContractNo());

        entity.setStatus("DRAFT");
        entity.setCreateBy(SecurityUtils.getCurrentUsername());
        entity.setUpdateBy(SecurityUtils.getCurrentUsername());

        // 解析日期字符串
        if (StringUtils.hasText(dto.getStartDate())) {
            entity.setStartDate(LocalDate.parse(dto.getStartDate(), DATE_FORMATTER));
        }
        if (StringUtils.hasText(dto.getEndDate())) {
            entity.setEndDate(LocalDate.parse(dto.getEndDate(), DATE_FORMATTER));
        }

        baseMapper.insert(entity);
        return Result.success(entity.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Void> update(SelfPurchaseContractDTO dto) {
        if (dto.getId() == null) {
            return Result.error("合同ID不能为空");
        }
        SelfPurchaseContract existing = baseMapper.selectById(dto.getId());
        if (existing == null) {
            return Result.error("采购合同不存在");
        }
        if (!"DRAFT".equals(existing.getStatus())) {
            return Result.error("仅草稿状态可修改");
        }

        SelfPurchaseContract entity = new SelfPurchaseContract();
        BeanUtils.copyProperties(dto, entity);
        entity.setUpdateBy(SecurityUtils.getCurrentUsername());

        // 解析日期字符串
        if (StringUtils.hasText(dto.getStartDate())) {
            entity.setStartDate(LocalDate.parse(dto.getStartDate(), DATE_FORMATTER));
        }
        if (StringUtils.hasText(dto.getEndDate())) {
            entity.setEndDate(LocalDate.parse(dto.getEndDate(), DATE_FORMATTER));
        }

        baseMapper.updateById(entity);
        return Result.success();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Void> delete(Long id) {
        SelfPurchaseContract existing = baseMapper.selectById(id);
        if (existing == null) {
            return Result.error("采购合同不存在");
        }
        if (!"DRAFT".equals(existing.getStatus())) {
            return Result.error("仅草稿状态可删除");
        }
        baseMapper.deleteById(id);
        return Result.success();
    }

    @Override
    public Result<SelfPurchaseContractVO> detail(Long id) {
        SelfPurchaseContract entity = baseMapper.selectById(id);
        if (entity == null) {
            return Result.error("采购合同不存在");
        }
        return Result.success(convertToVO(entity));
    }

    @Override
    public Result<PageResult<SelfPurchaseContractVO>> page(SelfPurchaseContractQueryDTO dto) {
        Page<SelfPurchaseContract> page = new Page<>(dto.getPageNum(), dto.getPageSize());

        LambdaQueryWrapper<SelfPurchaseContract> wrapper = new LambdaQueryWrapper<>();
        // 关键字搜索（合同编号或供应商名称）
        if (StringUtils.hasText(dto.getKeyword())) {
            wrapper.and(w -> w
                    .like(SelfPurchaseContract::getContractNo, dto.getKeyword())
                    .or()
                    .like(SelfPurchaseContract::getSupplierName, dto.getKeyword())
            );
        }
        if (dto.getSupplierId() != null) {
            wrapper.eq(SelfPurchaseContract::getSupplierId, dto.getSupplierId());
        }
        if (StringUtils.hasText(dto.getPurchaseMode())) {
            wrapper.eq(SelfPurchaseContract::getPurchaseMode, dto.getPurchaseMode());
        }
        if (StringUtils.hasText(dto.getStatus())) {
            wrapper.eq(SelfPurchaseContract::getStatus, dto.getStatus());
        }
        // 日期范围过滤（按合同开始日期）
        if (StringUtils.hasText(dto.getStartDate())) {
            wrapper.ge(SelfPurchaseContract::getStartDate, LocalDate.parse(dto.getStartDate(), DATE_FORMATTER));
        }
        if (StringUtils.hasText(dto.getEndDate())) {
            wrapper.le(SelfPurchaseContract::getEndDate, LocalDate.parse(dto.getEndDate(), DATE_FORMATTER));
        }
        wrapper.orderByDesc(SelfPurchaseContract::getCreateTime);

        baseMapper.selectPage(page, wrapper);

        List<SelfPurchaseContractVO> voList = page.getRecords().stream()
                .map(this::convertToVO)
                .collect(Collectors.toList());

        PageResult<SelfPurchaseContractVO> pageResult = new PageResult<>(
                voList, page.getTotal(), page.getSize(), page.getCurrent()
        );
        return Result.success(pageResult);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Void> submit(Long id) {
        SelfPurchaseContract existing = baseMapper.selectById(id);
        if (existing == null) {
            return Result.error("采购合同不存在");
        }
        if (!"DRAFT".equals(existing.getStatus())) {
            return Result.error("仅草稿状态可提交");
        }

        SelfPurchaseContract entity = new SelfPurchaseContract();
        entity.setId(id);
        entity.setStatus("PENDING");
        entity.setUpdateBy(SecurityUtils.getCurrentUsername());
        baseMapper.updateById(entity);
        return Result.success();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Void> cancel(Long id) {
        SelfPurchaseContract existing = baseMapper.selectById(id);
        if (existing == null) {
            return Result.error("采购合同不存在");
        }
        if (!"DRAFT".equals(existing.getStatus()) && !"PENDING".equals(existing.getStatus())) {
            return Result.error("仅草稿或审批中状态可取消");
        }

        SelfPurchaseContract entity = new SelfPurchaseContract();
        entity.setId(id);
        entity.setStatus("CANCELLED");
        entity.setWorkflowInstanceId(null);
        entity.setUpdateBy(SecurityUtils.getCurrentUsername());
        baseMapper.updateById(entity);
        return Result.success();
    }

    /**
     * 生成合同编号: PCG + yyyyMMdd + 4位序号
     */
    private String generateContractNo() {
        String datePart = LocalDate.now().format(CONTRACT_NO_DATE);
        String prefix = "PCG" + datePart;

        // 查询当天最大编号
        LambdaQueryWrapper<SelfPurchaseContract> wrapper = new LambdaQueryWrapper<>();
        wrapper.likeRight(SelfPurchaseContract::getContractNo, prefix)
                .orderByDesc(SelfPurchaseContract::getContractNo)
                .last("LIMIT 1");
        SelfPurchaseContract last = baseMapper.selectOne(wrapper);

        int seq = 1;
        if (last != null && last.getContractNo() != null) {
            String lastNo = last.getContractNo();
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
    private SelfPurchaseContractVO convertToVO(SelfPurchaseContract entity) {
        SelfPurchaseContractVO vo = new SelfPurchaseContractVO();
        BeanUtils.copyProperties(entity, vo);
        // 状态标签
        vo.setStatusLabel(STATUS_LABELS.get(entity.getStatus()));
        // 日期格式化
        if (entity.getStartDate() != null) {
            vo.setStartDate(entity.getStartDate().format(DATE_FORMATTER));
        }
        if (entity.getEndDate() != null) {
            vo.setEndDate(entity.getEndDate().format(DATE_FORMATTER));
        }
        // 创建时间格式化
        if (entity.getCreateTime() != null) {
            vo.setCreateTime(entity.getCreateTime().format(FORMATTER));
        }
        return vo;
    }
}
