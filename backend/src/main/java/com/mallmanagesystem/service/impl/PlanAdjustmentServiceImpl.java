package com.mallmanagesystem.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.mallmanagesystem.common.BusinessException;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.entity.PlanAdjustment;
import com.mallmanagesystem.entity.PlanDeptTarget;
import com.mallmanagesystem.mapper.PlanAdjustmentMapper;
import com.mallmanagesystem.service.IPlanAdjustmentService;
import com.mallmanagesystem.service.IPlanDeptTargetService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;

@Slf4j
@Service
@RequiredArgsConstructor
public class PlanAdjustmentServiceImpl extends ServiceImpl<PlanAdjustmentMapper, PlanAdjustment> implements IPlanAdjustmentService {

    private final IPlanDeptTargetService planDeptTargetService;

    @Override
    public PageResult<PlanAdjustment> getAdjustmentPage(Integer page, Integer size, Long annualPlanId, String adjustmentStatus) {
        LambdaQueryWrapper<PlanAdjustment> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(PlanAdjustment::getDeleted, 0);
        if (annualPlanId != null) {
            wrapper.eq(PlanAdjustment::getAnnualPlanId, annualPlanId);
        }
        if (StringUtils.hasText(adjustmentStatus)) {
            wrapper.eq(PlanAdjustment::getAdjustmentStatus, adjustmentStatus);
        }
        wrapper.orderByDesc(PlanAdjustment::getCreateTime);
        IPage<PlanAdjustment> pageInfo = new Page<>(page, size);
        pageInfo = this.page(pageInfo, wrapper);
        return PageResult.of(pageInfo);
    }

    @Override
    public PlanAdjustment getAdjustmentById(Long id) {
        PlanAdjustment adj = this.getById(id);
        if (adj == null || adj.getDeleted() == 1) {
            throw BusinessException.notFound("调整记录不存在");
        }
        return adj;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean createAdjustment(PlanAdjustment adjustment) {
        if (adjustment.getDeptTargetId() == null) {
            throw BusinessException.badRequest("目标ID不能为空");
        }
        // 记录原始值
        PlanDeptTarget target = planDeptTargetService.getTargetById(adjustment.getDeptTargetId());
        adjustment.setOriginalValue(target.getAnnualTarget());
        adjustment.setAdjustmentStatus("DRAFT");
        return this.save(adjustment);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean submitForApproval(Long id) {
        PlanAdjustment adj = getAdjustmentById(id);
        adj.setAdjustmentStatus("PENDING_APPROVAL");
        adj.setUpdateTime(LocalDateTime.now());
        return this.updateById(adj);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean approveAdjustment(Long id, boolean approved, String approvalComments) {
        PlanAdjustment adj = getAdjustmentById(id);
        adj.setApprovalComments(approvalComments);
        adj.setApprovalDate(LocalDateTime.now());
        if (approved) {
            adj.setAdjustmentStatus("APPROVED");
            // 更新目标值
            PlanDeptTarget target = planDeptTargetService.getTargetById(adj.getDeptTargetId());
            target.setAnnualTarget(adj.getProposedValue());
            target.setTargetStatus("ADJUSTED");
            planDeptTargetService.updateTarget(target);
        } else {
            adj.setAdjustmentStatus("REJECTED");
        }
        return this.updateById(adj);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deleteAdjustment(Long id) {
        PlanAdjustment adj = getAdjustmentById(id);
        if (!"DRAFT".equals(adj.getAdjustmentStatus())) {
            throw BusinessException.badRequest("仅草稿状态可删除");
        }
        adj.setDeleted(1);
        return this.updateById(adj);
    }
}
