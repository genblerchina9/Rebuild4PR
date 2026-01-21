package com.mallmanagesystem.workflow.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mallmanagesystem.workflow.entity.WfApprovalRecord;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 审批记录Mapper接口
 *
 * @author system
 * @version 1.0.0
 */
@Mapper
public interface WfApprovalRecordMapper extends BaseMapper<WfApprovalRecord> {

    /**
     * 根据流程实例ID获取审批记录列表
     *
     * @param processInstanceId 流程实例ID
     * @return 审批记录列表
     */
    List<WfApprovalRecord> selectByProcessInstanceId(@Param("processInstanceId") Long processInstanceId);

    /**
     * 根据业务类型和业务ID获取审批记录列表
     *
     * @param businessType 业务类型
     * @param businessId   业务ID
     * @return 审批记录列表
     */
    List<WfApprovalRecord> selectByBusiness(@Param("businessType") String businessType,
                                             @Param("businessId") Long businessId);

    /**
     * 根据任务ID获取审批记录
     *
     * @param taskId 任务ID
     * @return 审批记录
     */
    WfApprovalRecord selectByTaskId(@Param("taskId") Long taskId);

    /**
     * 获取流程实例的最后一条审批记录
     *
     * @param processInstanceId 流程实例ID
     * @return 最后一条审批记录
     */
    WfApprovalRecord selectLastByProcessInstanceId(@Param("processInstanceId") Long processInstanceId);
}
