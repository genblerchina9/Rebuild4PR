package com.mallmanagesystem.workflow.handler;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import javax.annotation.PostConstruct;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 业务回调处理器
 * 管理和分发业务回调
 *
 * @author system
 * @version 1.0.0
 */
@Slf4j
@Component
public class BusinessCallbackHandler {

    @Autowired(required = false)
    private List<WorkflowBusinessCallback> callbacks;

    private final Map<String, WorkflowBusinessCallback> callbackMap = new HashMap<>();

    @PostConstruct
    public void init() {
        if (callbacks != null) {
            for (WorkflowBusinessCallback callback : callbacks) {
                String businessType = callback.getBusinessType();
                if (businessType != null) {
                    callbackMap.put(businessType, callback);
                    log.info("注册业务回调: {}", businessType);
                }
            }
        }
        log.info("业务回调处理器初始化完成，共注册 {} 个回调", callbackMap.size());
    }

    /**
     * 获取业务回调
     *
     * @param businessType 业务类型
     * @return 业务回调实现
     */
    public WorkflowBusinessCallback getCallback(String businessType) {
        return callbackMap.get(businessType);
    }

    /**
     * 触发流程启动回调
     *
     * @param businessType      业务类型
     * @param businessId        业务ID
     * @param processInstanceId 流程实例ID
     */
    public void onProcessStart(String businessType, Long businessId, Long processInstanceId) {
        WorkflowBusinessCallback callback = getCallback(businessType);
        if (callback != null) {
            try {
                callback.onProcessStart(businessId, processInstanceId);
            } catch (Exception e) {
                log.error("流程启动回调执行失败: businessType={}, businessId={}", businessType, businessId, e);
            }
        }
    }

    /**
     * 触发流程完成回调
     *
     * @param businessType 业务类型
     * @param businessId   业务ID
     * @param result       审批结果
     */
    public void onProcessComplete(String businessType, Long businessId, String result) {
        WorkflowBusinessCallback callback = getCallback(businessType);
        if (callback != null) {
            try {
                callback.onProcessComplete(businessId, result);
            } catch (Exception e) {
                log.error("流程完成回调执行失败: businessType={}, businessId={}", businessType, businessId, e);
            }
        }
    }

    /**
     * 触发流程撤回回调
     *
     * @param businessType 业务类型
     * @param businessId   业务ID
     */
    public void onProcessWithdraw(String businessType, Long businessId) {
        WorkflowBusinessCallback callback = getCallback(businessType);
        if (callback != null) {
            try {
                callback.onProcessWithdraw(businessId);
            } catch (Exception e) {
                log.error("流程撤回回调执行失败: businessType={}, businessId={}", businessType, businessId, e);
            }
        }
    }

    /**
     * 触发流程终止回调
     *
     * @param businessType 业务类型
     * @param businessId   业务ID
     */
    public void onProcessTerminate(String businessType, Long businessId) {
        WorkflowBusinessCallback callback = getCallback(businessType);
        if (callback != null) {
            try {
                callback.onProcessTerminate(businessId);
            } catch (Exception e) {
                log.error("流程终止回调执行失败: businessType={}, businessId={}", businessType, businessId, e);
            }
        }
    }

    /**
     * 解析节点审批人
     *
     * @param businessType 业务类型
     * @param businessId   业务ID
     * @param nodeId       节点ID
     * @return 审批人ID列表
     */
    public List<Long> resolveAssignees(String businessType, Long businessId, String nodeId) {
        WorkflowBusinessCallback callback = getCallback(businessType);
        if (callback != null) {
            try {
                return callback.resolveAssignees(businessId, nodeId);
            } catch (Exception e) {
                log.error("解析审批人失败: businessType={}, businessId={}, nodeId={}",
                        businessType, businessId, nodeId, e);
            }
        }
        return null;
    }
}
