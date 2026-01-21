package com.mallmanagesystem.workflow.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.mallmanagesystem.workflow.entity.WfApprovalRecord;

import java.util.List;

/**
 * 审批记录Service接口
 *
 * @author system
 * @version 1.0.0
 */
public interface IWfApprovalRecordService extends IService<WfApprovalRecord> {

    /**
     * 获取流程实例的审批记录列表
     *
     * @param processInstanceId 流程实例ID
     * @return 审批记录列表
     */
    List<WfApprovalRecord> getByProcessInstanceId(Long processInstanceId);

    /**
     * 获取业务的审批记录列表
     *
     * @param businessType 业务类型
     * @param businessId   业务ID
     * @return 审批记录列表
     */
    List<WfApprovalRecord> getByBusiness(String businessType, Long businessId);

    /**
     * 创建审批记录
     *
     * @param record 审批记录实体
     * @return 创建的审批记录
     */
    WfApprovalRecord createRecord(WfApprovalRecord record);

    /**
     * 获取流程实例的最后一条审批记录
     *
     * @param processInstanceId 流程实例ID
     * @return 最后一条审批记录
     */
    WfApprovalRecord getLastByProcessInstanceId(Long processInstanceId);
}
