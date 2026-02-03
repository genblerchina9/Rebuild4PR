package com.mallmanagesystem.workflow.handler;

import com.mallmanagesystem.workflow.entity.WfTask;

import java.util.List;
import java.util.Map;

/**
 * 工作流业务回调接口
 *
 * 业务模块实现此接口以响应流程事件，实现与工作流引擎的标准化集成
 *
 * <p>使用示例：</p>
 * <pre>
 * {@code
 * @Component
 * public class ContractWorkflowCallback implements WorkflowBusinessCallback {
 *
 *     @Autowired
 *     private ContractService contractService;
 *
 *     @Override
 *     public String getBusinessType() {
 *         return "CONTRACT";  // 对应流程定义中的businessType
 *     }
 *
 *     @Override
 *     public void onApproved(Long businessId, String comment, Map<String, Object> variables) {
 *         // 合同审批通过后的业务处理
 *         contractService.approve(businessId);
 *     }
 *
 *     @Override
 *     public void onRejected(Long businessId, String comment, Map<String, Object> variables) {
 *         // 合同审批拒绝后的业务处理
 *         contractService.reject(businessId, comment);
 *     }
 * }
 * }
 * </pre>
 *
 * @author system
 * @version 2.0.0
 */
public interface WorkflowBusinessCallback {

    /**
     * 获取业务类型标识
     * 用于匹配流程定义中的businessType字段
     *
     * @return 业务类型，如 CONTRACT, TENANT, ASSET 等
     */
    String getBusinessType();

    // ==================== 核心回调方法（强烈建议实现） ====================

    /**
     * 流程审批通过回调
     * 当流程完成且最终结果为通过时触发
     *
     * @param businessId 业务ID
     * @param comment    最终审批意见
     * @param variables  流程变量（包含审批过程中收集的数据）
     */
    void onApproved(Long businessId, String comment, Map<String, Object> variables);

    /**
     * 流程审批拒绝回调
     * 当流程被拒绝时触发
     *
     * @param businessId 业务ID
     * @param comment    拒绝原因
     * @param variables  流程变量
     */
    void onRejected(Long businessId, String comment, Map<String, Object> variables);

    // ==================== 可选回调方法 ====================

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
     * 流程完成时回调（通过或拒绝）
     * 注意：此方法在 onApproved 或 onRejected 之前调用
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
     * 任务创建时回调
     * 可用于发送待办通知、消息推送等
     *
     * @param businessId   业务ID
     * @param nodeName     节点名称
     * @param assigneeId   审批人ID
     * @param assigneeName 审批人姓名
     */
    default void onTaskCreated(Long businessId, String nodeName, Long assigneeId, String assigneeName) {
        // 默认空实现
    }

    /**
     * 流程撤回时回调
     *
     * @param businessId 业务ID
     * @param comment    撤回原因
     */
    default void onProcessWithdraw(Long businessId, String comment) {
        // 默认空实现
    }

    /**
     * 流程撤回时回调（无原因）
     * @deprecated 请使用 {@link #onProcessWithdraw(Long, String)}
     */
    @Deprecated
    default void onProcessWithdraw(Long businessId) {
        onProcessWithdraw(businessId, null);
    }

    /**
     * 流程终止时回调
     *
     * @param businessId 业务ID
     * @param comment    终止原因
     */
    default void onProcessTerminate(Long businessId, String comment) {
        // 默认空实现
    }

    /**
     * 流程终止时回调（无原因）
     * @deprecated 请使用 {@link #onProcessTerminate(Long, String)}
     */
    @Deprecated
    default void onProcessTerminate(Long businessId) {
        onProcessTerminate(businessId, null);
    }

    // ==================== 业务扩展方法 ====================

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

    /**
     * 获取回调优先级
     * 数值越小优先级越高，默认为0
     *
     * @return 优先级
     */
    default int getOrder() {
        return 0;
    }
}
