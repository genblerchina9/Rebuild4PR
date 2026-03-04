package com.mallmanagesystem.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.mallmanagesystem.entity.OrderLog;

import java.util.List;

/**
 * 工单处理记录服务接口
 *
 * @author system
 * @since 2026-03-03
 */
public interface IOrderLogService extends IService<OrderLog> {

    /**
     * 记录操作日志
     */
    void addLog(Long orderId, String action, String oldStatus, String newStatus,
                String remark, String images);

    /**
     * 查询工单所有日志
     */
    List<OrderLog> getLogsByOrderId(Long orderId);
}
