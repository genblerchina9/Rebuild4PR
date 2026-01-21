package com.mallmanagesystem.workflow.handler;

import com.mallmanagesystem.workflow.entity.WfTask;

import java.util.List;

/**
 * 工作流业务回调接口
 * 业务模块实现此接口以响应流程事件
 *
 * @author system
 * @version 1.0.0
 */
public interface WorkflowBusinessCallback {

    /**
     * 获取业务类型
     *
     * @return 业务类型标识
     */
    String getBusinessType();

    /**
     * 流程启动时回调
     *
     * @param businessId        业务ID
     * @param processInstanceId 流程实例ID
     */
    default void onProcessStart(Long businessId, Long processInstanceId) {
        // 默认空实现
    }

    /**
     * 流程完成时回调
     *
     * @param businessId 业务ID
     * @param result     审批结果（APPROVED/REJECTED）
     */
    default void onProcessComplete(Long businessId, String result) {
        // 默认空实现
    }

    /**
     * 任务完成时回调
     *
     * @param businessId 业务ID
     * @param task       完成的任务
     * @param action     操作动作
     */
    default void onTaskComplete(Long businessId, WfTask task, String action) {
        // 默认空实现
    }

    /**
     * 流程撤回时回调
     *
     * @param businessId 业务ID
     */
    default void onProcessWithdraw(Long businessId) {
        // 默认空实现
    }

    /**
     * 流程终止时回调
     *
     * @param businessId 业务ID
     */
    default void onProcessTerminate(Long businessId) {
        // 默认空实现
    }

    /**
     * 解析节点审批人
     * 根据业务逻辑动态确定某个节点的审批人
     *
     * @param businessId 业务ID
     * @param nodeId     节点ID
     * @return 审批人ID列表
     */
    default List<Long> resolveAssignees(Long businessId, String nodeId) {
        return null;
    }

    /**
     * 获取业务标题
     *
     * @param businessId 业务ID
     * @return 业务标题
     */
    default String getBusinessTitle(Long businessId) {
        return null;
    }

    /**
     * 获取业务详情URL
     *
     * @param businessId 业务ID
     * @return 业务详情URL
     */
    default String getBusinessUrl(Long businessId) {
        return null;
    }
}
