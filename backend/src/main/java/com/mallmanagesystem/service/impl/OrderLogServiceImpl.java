package com.mallmanagesystem.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.mallmanagesystem.entity.OrderLog;
import com.mallmanagesystem.mapper.OrderLogMapper;
import com.mallmanagesystem.service.IOrderLogService;
import com.mallmanagesystem.util.SecurityUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 工单处理记录服务实现
 *
 * @author system
 * @since 2026-03-03
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class OrderLogServiceImpl extends ServiceImpl<OrderLogMapper, OrderLog>
        implements IOrderLogService {

    private final OrderLogMapper orderLogMapper;

    @Override
    public void addLog(Long orderId, String action, String oldStatus, String newStatus,
                       String remark, String images) {
        OrderLog logEntry = new OrderLog();
        logEntry.setOrderId(orderId);
        logEntry.setAction(action);
        logEntry.setOldStatus(oldStatus);
        logEntry.setNewStatus(newStatus);
        logEntry.setRemark(remark);
        logEntry.setImages(images);

        Long operatorId = SecurityUtils.getCurrentUserId();
        String operatorName = SecurityUtils.getCurrentUsername();
        logEntry.setOperatorId(operatorId != null ? operatorId : 0L);
        logEntry.setOperatorName(operatorName != null ? operatorName : "系统");

        this.save(logEntry);
    }

    @Override
    public List<OrderLog> getLogsByOrderId(Long orderId) {
        return orderLogMapper.selectByOrderId(orderId);
    }
}
