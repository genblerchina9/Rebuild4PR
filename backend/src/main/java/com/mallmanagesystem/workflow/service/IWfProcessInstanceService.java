package com.mallmanagesystem.workflow.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.workflow.dto.ProcessProgressDTO;
import com.mallmanagesystem.workflow.dto.ProcessStartDTO;
import com.mallmanagesystem.workflow.entity.WfProcessInstance;

import java.util.Map;

/**
 * 流程实例Service接口
 *
 * @author system
 * @version 1.0.0
 */
public interface IWfProcessInstanceService extends IService<WfProcessInstance> {

    /**
     * 启动流程
     *
     * @param dto 流程启动DTO
     * @return 流程实例ID
     */
    Long startProcess(ProcessStartDTO dto);

    /**
     * 分页查询我发起的流程
     *
     * @param page        页码
     * @param size        每页大小
     * @param initiatorId 发起人ID
     * @param status      流程状态
     * @param keyword     关键词
     * @return 分页结果
     */
    PageResult<WfProcessInstance> getMyInitiatedPage(Integer page, Integer size,
                                                      Long initiatorId, String status, String keyword);

    /**
     * 根据ID获取流程实例详情
     *
     * @param id 流程实例ID
     * @return 流程实例详情
     */
    WfProcessInstance getProcessInstanceById(Long id);

    /**
     * 根据业务类型和业务ID获取流程实例
     *
     * @param businessType 业务类型
     * @param businessId   业务ID
     * @return 流程实例
     */
    WfProcessInstance getByBusiness(String businessType, Long businessId);

    /**
     * 获取流程进度
     *
     * @param processInstanceId 流程实例ID
     * @return 流程进度
     */
    ProcessProgressDTO getProcessProgress(Long processInstanceId);

    /**
     * 撤回流程
     *
     * @param processInstanceId 流程实例ID
     * @param reason            撤回原因
     * @return 撤回结果
     */
    boolean withdrawProcess(Long processInstanceId, String reason);

    /**
     * 终止流程
     *
     * @param processInstanceId 流程实例ID
     * @param reason            终止原因
     * @return 终止结果
     */
    boolean terminateProcess(Long processInstanceId, String reason);

    /**
     * 挂起流程
     *
     * @param processInstanceId 流程实例ID
     * @return 挂起结果
     */
    boolean suspendProcess(Long processInstanceId);

    /**
     * 激活流程
     *
     * @param processInstanceId 流程实例ID
     * @return 激活结果
     */
    boolean activateProcess(Long processInstanceId);

    /**
     * 统计各状态的流程实例数量
     *
     * @param initiatorId 发起人ID
     * @return 统计结果
     */
    Map<String, Object> countByStatus(Long initiatorId);

    /**
     * 根据业务ID检查是否有进行中的流程（不限业务类型）
     *
     * @param businessId 业务ID
     * @return 是否有进行中的流程
     */
    boolean hasRunningProcessByBusinessId(Long businessId);

    /**
     * 更新流程实例当前节点
     *
     * @param processInstanceId 流程实例ID
     * @param nodeId            节点ID
     * @param nodeName          节点名称
     */
    void updateCurrentNode(Long processInstanceId, String nodeId, String nodeName);

    /**
     * 完成流程实例
     *
     * @param processInstanceId 流程实例ID
     * @param result            审批结果
     */
    void completeProcessInstance(Long processInstanceId, String result);

    /**
     * 完成流程实例（带审批意见）
     *
     * @param processInstanceId 流程实例ID
     * @param result            审批结果
     * @param comment           审批意见
     */
    void completeProcessInstance(Long processInstanceId, String result, String comment);

    /**
     * 推进流程到下一个节点
     */
    void advanceProcess(Long processInstanceId, String currentNodeId, Map<String, Object> variables);

    /**
     * 推进流程到下一个节点（带审批意见）
     */
    void advanceProcess(Long processInstanceId, String currentNodeId, Map<String, Object> variables, String comment);

    /**
     * 在新事务中完成流程实例（回调异常不影响外层审批事务）
     */
    void doCompleteProcessInNewTransaction(Long processInstanceId, String result, String comment);
}
