package com.mallmanagesystem.workflow.event;

import lombok.Getter;
import org.springframework.context.ApplicationEvent;

import java.util.Map;

/**
 * 工作流事件基类
 *
 * 业务模块可以通过监听这些事件来响应工作流状态变化
 *
 * 使用示例：
 * <pre>
 * @Component
 * public class ContractWorkflowEventListener {
 *
 *     @EventListener
 *     public void onProcessCompleted(ProcessCompletedEvent event) {
 *         if ("CONTRACT".equals(event.getBusinessType())) {
 *             // 处理合同审批完成事件
 *         }
 *     }
 * }
 * </pre>
 *
 * @author system
 * @version 1.0.0
 */
@Getter
public abstract class WorkflowEvent extends ApplicationEvent {

    /**
     * 流程实例ID
     */
    private final Long processInstanceId;

    /**
     * 业务类型
     */
    private final String businessType;

    /**
     * 业务ID
     */
    private final Long businessId;

    /**
     * 业务标题
     */
    private final String businessTitle;

    /**
     * 流程变量
     */
    private final Map<String, Object> variables;

    public WorkflowEvent(Object source, Long processInstanceId, String businessType,
                         Long businessId, String businessTitle, Map<String, Object> variables) {
        super(source);
        this.processInstanceId = processInstanceId;
        this.businessType = businessType;
        this.businessId = businessId;
        this.businessTitle = businessTitle;
        this.variables = variables;
    }

    /**
     * 获取事件类型名称
     */
    public abstract String getEventType();
}
