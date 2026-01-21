package com.mallmanagesystem.workflow.dto;

import com.mallmanagesystem.workflow.entity.WfApprovalRecord;
import com.mallmanagesystem.workflow.entity.WfProcessInstance;
import com.mallmanagesystem.workflow.entity.WfTask;
import lombok.Data;

import java.util.List;

/**
 * 流程进度DTO
 *
 * @author system
 * @version 1.0.0
 */
@Data
public class ProcessProgressDTO {

    /**
     * 流程实例
     */
    private WfProcessInstance processInstance;

    /**
     * 当前待处理任务列表
     */
    private List<WfTask> currentTasks;

    /**
     * 审批记录列表
     */
    private List<WfApprovalRecord> approvalRecords;

    /**
     * 流程节点列表（用于流程图高亮）
     */
    private List<NodeProgressDTO> nodeList;

    /**
     * 节点进度DTO
     */
    @Data
    public static class NodeProgressDTO {
        /**
         * 节点ID
         */
        private String nodeId;

        /**
         * 节点名称
         */
        private String nodeName;

        /**
         * 节点状态（PENDING待处理 CURRENT当前 COMPLETED已完成 REJECTED已驳回）
         */
        private String status;

        /**
         * 处理人
         */
        private String assigneeName;

        /**
         * 处理时间
         */
        private String completeTime;

        /**
         * 审批意见
         */
        private String comment;
    }
}
