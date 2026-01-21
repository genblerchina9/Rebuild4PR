package com.mallmanagesystem.workflow.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.mallmanagesystem.common.BusinessException;
import com.mallmanagesystem.workflow.entity.WfApprovalRecord;
import com.mallmanagesystem.workflow.mapper.WfApprovalRecordMapper;
import com.mallmanagesystem.workflow.service.IWfApprovalRecordService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 审批记录Service实现类
 *
 * @author system
 * @version 1.0.0
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class WfApprovalRecordServiceImpl extends ServiceImpl<WfApprovalRecordMapper, WfApprovalRecord>
        implements IWfApprovalRecordService {

    private final WfApprovalRecordMapper approvalRecordMapper;

    @Override
    public List<WfApprovalRecord> getByProcessInstanceId(Long processInstanceId) {
        try {
            if (processInstanceId == null) {
                throw BusinessException.badRequest("流程实例ID不能为空");
            }
            return approvalRecordMapper.selectByProcessInstanceId(processInstanceId);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("获取流程实例的审批记录列表失败, processInstanceId: {}", processInstanceId, e);
            throw BusinessException.systemError("获取审批记录失败");
        }
    }

    @Override
    public List<WfApprovalRecord> getByBusiness(String businessType, Long businessId) {
        try {
            return approvalRecordMapper.selectByBusiness(businessType, businessId);
        } catch (Exception e) {
            log.error("获取业务的审批记录列表失败, businessType: {}, businessId: {}", businessType, businessId, e);
            throw BusinessException.systemError("获取审批记录失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public WfApprovalRecord createRecord(WfApprovalRecord record) {
        try {
            if (record == null) {
                throw BusinessException.badRequest("审批记录不能为空");
            }
            this.save(record);
            return record;
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("创建审批记录失败", e);
            throw BusinessException.systemError("创建审批记录失败");
        }
    }

    @Override
    public WfApprovalRecord getLastByProcessInstanceId(Long processInstanceId) {
        try {
            if (processInstanceId == null) {
                return null;
            }
            return approvalRecordMapper.selectLastByProcessInstanceId(processInstanceId);
        } catch (Exception e) {
            log.error("获取流程实例的最后一条审批记录失败, processInstanceId: {}", processInstanceId, e);
            return null;
        }
    }
}
