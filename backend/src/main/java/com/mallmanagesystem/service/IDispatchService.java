package com.mallmanagesystem.service;

import com.mallmanagesystem.entity.WorkOrder;

import java.util.List;
import java.util.Map;

/**
 * 派单服务接口
 *
 * @author system
 * @since 2026-03-03
 */
public interface IDispatchService {

    /**
     * 自动派单(负载最小优先)
     *
     * @param orderId 工单ID
     * @return 被分配的处理人ID，null表示无可用人员
     */
    Long autoAssign(Long orderId);

    /**
     * 获取可派单的处理人列表
     *
     * @param deptId 部门ID(可选)
     * @return 处理人列表 [{id, realname, deptName, processingCount}]
     */
    List<Map<String, Object>> getAvailableHandlers(Long deptId);
}
