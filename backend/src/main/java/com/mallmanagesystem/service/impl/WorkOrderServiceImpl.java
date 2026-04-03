package com.mallmanagesystem.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.dto.WorkOrderAssignDTO;
import com.mallmanagesystem.dto.WorkOrderCreateDTO;
import com.mallmanagesystem.dto.WorkOrderProcessDTO;
import com.mallmanagesystem.dto.WorkOrderVerifyDTO;
import com.mallmanagesystem.entity.OrderLog;
import com.mallmanagesystem.entity.RepairDetail;
import com.mallmanagesystem.entity.WorkOrder;
import com.mallmanagesystem.mapper.OrderLogMapper;
import com.mallmanagesystem.mapper.RepairDetailMapper;
import com.mallmanagesystem.mapper.WorkOrderMapper;
import com.mallmanagesystem.notification.NotificationHelper;
import com.mallmanagesystem.service.IDispatchService;
import com.mallmanagesystem.service.IOrderLogService;
import com.mallmanagesystem.service.IWorkOrderService;
import com.mallmanagesystem.util.DataScopeHelper;
import com.mallmanagesystem.util.SecurityUtils;
import com.mallmanagesystem.vo.WorkOrderStatisticsVO;
import com.mallmanagesystem.vo.WorkOrderVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

/**
 * 工单服务实现
 *
 * @author system
 * @since 2026-03-03
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class WorkOrderServiceImpl extends ServiceImpl<WorkOrderMapper, WorkOrder>
        implements IWorkOrderService {

    private final WorkOrderMapper workOrderMapper;
    private final RepairDetailMapper repairDetailMapper;
    private final OrderLogMapper orderLogMapper;
    private final IOrderLogService orderLogService;
    private final IDispatchService dispatchService;
    private final NotificationHelper notificationHelper;
    private final DataScopeHelper dataScopeHelper;

    /** 允许的状态转换表 */
    private static final Map<String, List<String>> ALLOWED_TRANSITIONS;

    static {
        ALLOWED_TRANSITIONS = new HashMap<String, List<String>>();
        ALLOWED_TRANSITIONS.put("PENDING", Arrays.asList("PENDING_APPROVAL", "ASSIGNED", "POOL", "CANCELLED"));
        ALLOWED_TRANSITIONS.put("PENDING_APPROVAL", Arrays.asList("PENDING", "ASSIGNED"));
        ALLOWED_TRANSITIONS.put("POOL", Arrays.asList("ASSIGNED", "CANCELLED"));
        ALLOWED_TRANSITIONS.put("ASSIGNED", Arrays.asList("PROCESSING", "PENDING"));
        ALLOWED_TRANSITIONS.put("PROCESSING", Arrays.asList("SUSPENDED", "COMPLETED", "ASSIGNED"));
        ALLOWED_TRANSITIONS.put("SUSPENDED", Arrays.asList("PROCESSING"));
        ALLOWED_TRANSITIONS.put("COMPLETED", Arrays.asList("VERIFIED", "PROCESSING"));
        ALLOWED_TRANSITIONS.put("VERIFIED", Arrays.asList("CLOSED"));
        ALLOWED_TRANSITIONS.put("CANCELLED", Arrays.asList("CLOSED"));
    }

    // ==================== 创建/编辑/删除 ====================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public WorkOrder createOrder(WorkOrderCreateDTO dto) {
        WorkOrder order = new WorkOrder();
        BeanUtils.copyProperties(dto, order, "repairType", "faultLocation", "faultDescription", "images");

        // 处理图片列表转JSON字符串
        if (dto.getImages() != null && !dto.getImages().isEmpty()) {
            order.setImages(cn.hutool.json.JSONUtil.toJsonStr(dto.getImages()));
        }

        order.setOrderNo(generateOrderNo());
        order.setStatus("PENDING");
        // 设置默认值
        if (order.getOrderType() == null || order.getOrderType().isEmpty()) {
            order.setOrderType("REPAIR");
        }
        if (order.getSource() == null) {
            order.setSource("INTERNAL");
        }
        if (order.getPriority() == null) {
            order.setPriority("NORMAL");
        }

        // 设置创建人
        Long userId = SecurityUtils.getCurrentUserId();
        String username = SecurityUtils.getCurrentUsername();
        order.setCreatorId(userId);
        order.setCreatorName(username);

        this.save(order);

        // 保存报修扩展
        if ("REPAIR".equals(dto.getOrderType()) && dto.getRepairType() != null) {
            saveRepairDetail(order.getId(), dto);
        }

        // 记录日志
        orderLogService.addLog(order.getId(), "CREATE", null, "PENDING", "创建工单", null);

        // 通知物业主管
        try {
            notificationHelper.notify("WORK_ORDER_CREATED", order.getId(), order.getOrderNo());
        } catch (Exception e) {
            log.warn("发送工单创建通知失败: {}", e.getMessage());
        }

        return order;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public WorkOrder createPublicOrder(WorkOrderCreateDTO dto) {
        WorkOrder order = new WorkOrder();
        BeanUtils.copyProperties(dto, order, "repairType", "faultLocation", "faultDescription", "images");

        // 处理图片列表转JSON字符串
        if (dto.getImages() != null && !dto.getImages().isEmpty()) {
            order.setImages(cn.hutool.json.JSONUtil.toJsonStr(dto.getImages()));
        }

        order.setOrderNo(generateOrderNo());
        order.setStatus("PENDING");
        order.setSource("PUBLIC");
        if (order.getPriority() == null) {
            order.setPriority("NORMAL");
        }

        // 生成6位查询码
        order.setQueryCode(generateQueryCode());

        this.save(order);

        if ("REPAIR".equals(dto.getOrderType()) && dto.getRepairType() != null) {
            saveRepairDetail(order.getId(), dto);
        }

        // 匿名创建用系统身份记录日志
        OrderLog logEntry = new OrderLog();
        logEntry.setOrderId(order.getId());
        logEntry.setAction("CREATE");
        logEntry.setNewStatus("PENDING");
        logEntry.setOperatorId(0L);
        logEntry.setOperatorName(dto.getCreatorPhone() != null ? dto.getCreatorPhone() : "匿名用户");
        logEntry.setRemark("顾客扫码提交");
        orderLogService.save(logEntry);

        try {
            notificationHelper.notify("WORK_ORDER_CREATED", order.getId(), order.getOrderNo());
        } catch (Exception e) {
            log.warn("发送工单创建通知失败: {}", e.getMessage());
        }

        return order;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateOrder(Long id, WorkOrderCreateDTO dto) {
        WorkOrder order = getById(id);
        checkNotNull(order, "工单不存在");
        checkStatus(order, "PENDING", "仅待处理状态可编辑");

        if (dto.getTitle() != null) order.setTitle(dto.getTitle());
        if (dto.getDescription() != null) order.setDescription(dto.getDescription());
        if (dto.getPriority() != null) order.setPriority(dto.getPriority());
        if (dto.getSubtype() != null) order.setSubtype(dto.getSubtype());
        if (dto.getBuildingId() != null) order.setBuildingId(dto.getBuildingId());
        if (dto.getFloorId() != null) order.setFloorId(dto.getFloorId());
        if (dto.getShopId() != null) order.setShopId(dto.getShopId());
        if (dto.getLocationDesc() != null) order.setLocationDesc(dto.getLocationDesc());
        if (dto.getMerchantId() != null) order.setMerchantId(dto.getMerchantId());
        if (dto.getDeadline() != null) order.setDeadline(dto.getDeadline());
        if (dto.getImages() != null && !dto.getImages().isEmpty()) {
            order.setImages(cn.hutool.json.JSONUtil.toJsonStr(dto.getImages()));
        }

        this.updateById(order);

        // 更新报修扩展
        if ("REPAIR".equals(order.getOrderType())) {
            saveRepairDetail(order.getId(), dto);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteOrder(Long id) {
        WorkOrder order = getById(id);
        checkNotNull(order, "工单不存在");
        checkStatus(order, "PENDING", "仅待处理状态可删除");
        this.removeById(id);
    }

    // ==================== 派单 ====================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void assignOrder(Long id, WorkOrderAssignDTO dto) {
        WorkOrder order = getById(id);
        checkNotNull(order, "工单不存在");
        checkTransition(order.getStatus(), "ASSIGNED");

        String oldStatus = order.getStatus();
        order.setStatus("ASSIGNED");
        order.setAssignedTo(dto.getAssignedTo());
        order.setAssignedDeptId(dto.getAssignedDeptId());
        order.setAssignedAt(LocalDateTime.now());

        // 查询处理人姓名
        String handlerName = getHandlerName(dto.getAssignedTo());
        order.setAssignedName(handlerName);

        this.updateById(order);

        orderLogService.addLog(id, "ASSIGN", oldStatus, "ASSIGNED",
                "派单给: " + handlerName + (dto.getRemark() != null ? " - " + dto.getRemark() : ""),
                null);

        // 通知处理人
        try {
            notificationHelper.notifyUsers("WORK_ORDER_ASSIGNED",
                    Collections.singletonList(dto.getAssignedTo()), id, order.getOrderNo());
        } catch (Exception e) {
            log.warn("发送派单通知失败: {}", e.getMessage());
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void autoAssignOrder(Long id) {
        WorkOrder order = getById(id);
        checkNotNull(order, "工单不存在");
        checkTransition(order.getStatus(), "ASSIGNED");

        Long handlerId = dispatchService.autoAssign(id);

        if (handlerId == null) {
            // 无可用人员，降级到抢单池
            putToPool(id);
            return;
        }

        WorkOrderAssignDTO dto = new WorkOrderAssignDTO();
        dto.setAssignedTo(handlerId);
        dto.setRemark("自动派单");
        assignOrder(id, dto);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void putToPool(Long id) {
        WorkOrder order = getById(id);
        checkNotNull(order, "工单不存在");
        checkTransition(order.getStatus(), "POOL");

        String oldStatus = order.getStatus();
        order.setStatus("POOL");
        this.updateById(order);

        orderLogService.addLog(id, "POOL", oldStatus, "POOL", "放入抢单池", null);
    }

    // ==================== 处理 ====================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void acceptOrder(Long id) {
        WorkOrder order = getById(id);
        checkNotNull(order, "工单不存在");
        checkTransition(order.getStatus(), "PROCESSING");

        String oldStatus = order.getStatus();
        order.setStatus("PROCESSING");
        order.setAcceptedAt(LocalDateTime.now());
        this.updateById(order);

        orderLogService.addLog(id, "ACCEPT", oldStatus, "PROCESSING", "接单处理", null);

        // 通知创建人
        if (order.getCreatorId() != null) {
            try {
                notificationHelper.notifyUsers("WORK_ORDER_ACCEPTED",
                        Collections.singletonList(order.getCreatorId()), id, order.getOrderNo());
            } catch (Exception e) {
                log.warn("发送接单通知失败: {}", e.getMessage());
            }
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void addProcessLog(Long id, WorkOrderProcessDTO dto) {
        WorkOrder order = getById(id);
        checkNotNull(order, "工单不存在");
        if (!"PROCESSING".equals(order.getStatus())) {
            throw new RuntimeException("仅处理中状态可添加处理记录");
        }

        orderLogService.addLog(id, "PROCESS", "PROCESSING", "PROCESSING",
                dto.getRemark(), dto.getImages());

        // 更新报修扩展(如有)
        updateRepairDetailIfNeeded(id, dto);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void completeOrder(Long id, WorkOrderProcessDTO dto) {
        WorkOrder order = getById(id);
        checkNotNull(order, "工单不存在");
        checkTransition(order.getStatus(), "COMPLETED");

        String oldStatus = order.getStatus();
        order.setStatus("COMPLETED");
        order.setCompletedAt(LocalDateTime.now());
        this.updateById(order);

        orderLogService.addLog(id, "COMPLETE", oldStatus, "COMPLETED",
                dto != null ? dto.getRemark() : "处理完成",
                dto != null ? dto.getImages() : null);

        if (dto != null) {
            updateRepairDetailIfNeeded(id, dto);
        }

        // 通知创建人和物业主管
        try {
            notificationHelper.notify("WORK_ORDER_COMPLETED", id, order.getOrderNo(),
                    order.getCreateBy());
        } catch (Exception e) {
            log.warn("发送完成通知失败: {}", e.getMessage());
        }
    }

    // ==================== 验收/关闭 ====================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void verifyOrder(Long id, WorkOrderVerifyDTO dto) {
        WorkOrder order = getById(id);
        checkNotNull(order, "工单不存在");

        if ("PASSED".equals(dto.getResult())) {
            checkTransition(order.getStatus(), "VERIFIED");
            order.setStatus("VERIFIED");
            orderLogService.addLog(id, "VERIFY", "COMPLETED", "VERIFIED",
                    "验收通过" + (dto.getRemark() != null ? ": " + dto.getRemark() : ""), null);
            this.updateById(order);
            // 验收通过通知：通知工单创建人
            notificationHelper.notify("WORK_ORDER_VERIFIED", id, order.getOrderNo(), order.getCreateBy());
        } else {
            // 验收不通过 → 返工
            checkTransition(order.getStatus(), "PROCESSING");
            order.setStatus("PROCESSING");
            order.setCompletedAt(null);
            orderLogService.addLog(id, "REJECT", "COMPLETED", "PROCESSING",
                    "验收不通过: " + dto.getRemark(), null);
            this.updateById(order);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void closeOrder(Long id) {
        WorkOrder order = getById(id);
        checkNotNull(order, "工单不存在");
        checkTransition(order.getStatus(), "CLOSED");

        order.setStatus("CLOSED");
        order.setClosedAt(LocalDateTime.now());
        this.updateById(order);

        orderLogService.addLog(id, "CLOSE", "VERIFIED", "CLOSED", "归档关闭", null);
    }

    // ==================== 撤回/强制关闭 ====================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void cancelOrder(Long id) {
        WorkOrder order = getById(id);
        checkNotNull(order, "工单不存在");

        // 仅PENDING或POOL状态可撤回
        if (!"PENDING".equals(order.getStatus()) && !"POOL".equals(order.getStatus())) {
            throw new RuntimeException("仅待处理或抢单池中的工单可撤回");
        }

        // 校验操作人是否为创建者
        Long currentUserId = SecurityUtils.getCurrentUserId();
        if (!currentUserId.equals(order.getCreatorId())) {
            throw new RuntimeException("仅创建者可撤回工单");
        }

        String oldStatus = order.getStatus();
        order.setStatus("CANCELLED");
        order.setClosedAt(LocalDateTime.now());
        this.updateById(order);

        orderLogService.addLog(id, "CANCEL", oldStatus, "CANCELLED", "创建者撤回工单", null);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void forceCloseOrder(Long id, String remark) {
        WorkOrder order = getById(id);
        checkNotNull(order, "工单不存在");

        // 不允许关闭已关闭或已取消的工单
        if ("CLOSED".equals(order.getStatus()) || "CANCELLED".equals(order.getStatus())) {
            throw new RuntimeException("工单已关闭或已取消");
        }

        Long currentUserId = SecurityUtils.getCurrentUserId();
        String currentUsername = SecurityUtils.getCurrentUsername();

        // 权限校验：创建者、当前处理人、或有wo:close权限的管理员
        boolean isCreator = currentUserId.equals(order.getCreatorId());
        boolean isHandler = currentUserId.equals(order.getAssignedTo());
        // 管理员权限由Controller层@PreAuthorize控制

        if (!isCreator && !isHandler) {
            throw new RuntimeException("您没有权限关闭此工单");
        }

        String oldStatus = order.getStatus();
        order.setStatus("CLOSED");
        order.setClosedAt(LocalDateTime.now());
        this.updateById(order);

        String logRemark = "强制关闭工单";
        if (remark != null && !remark.isEmpty()) {
            logRemark = logRemark + ": " + remark;
        }
        orderLogService.addLog(id, "FORCE_CLOSE", oldStatus, "CLOSED", logRemark, null);

        // 通知相关人员
        try {
            // 通知创建人
            if (order.getCreatorId() != null && !order.getCreatorId().equals(currentUserId)) {
                notificationHelper.notifyUsers("WORK_ORDER_CLOSED",
                        Collections.singletonList(order.getCreatorId()), id, order.getOrderNo());
            }
            // 通知处理人
            if (order.getAssignedTo() != null && !order.getAssignedTo().equals(currentUserId)) {
                notificationHelper.notifyUsers("WORK_ORDER_CLOSED",
                        Collections.singletonList(order.getAssignedTo()), id, order.getOrderNo());
            }
        } catch (Exception e) {
            log.warn("发送工单关闭通知失败: {}", e.getMessage());
        }
    }

    // ==================== 转单/挂起/恢复/催办/认领 ====================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void transferOrder(Long id, WorkOrderAssignDTO dto) {
        WorkOrder order = getById(id);
        checkNotNull(order, "工单不存在");
        checkTransition(order.getStatus(), "ASSIGNED");

        String oldHandler = order.getAssignedName();
        order.setStatus("ASSIGNED");
        order.setAssignedTo(dto.getAssignedTo());
        order.setAssignedDeptId(dto.getAssignedDeptId());
        order.setAssignedAt(LocalDateTime.now());
        order.setAcceptedAt(null);

        String newHandler = getHandlerName(dto.getAssignedTo());
        order.setAssignedName(newHandler);
        this.updateById(order);

        orderLogService.addLog(id, "TRANSFER", "PROCESSING", "ASSIGNED",
                "转单: " + oldHandler + " → " + newHandler +
                        (dto.getRemark() != null ? " - " + dto.getRemark() : ""),
                null);

        // 通知新处理人
        try {
            notificationHelper.notifyUsers("WORK_ORDER_ASSIGNED",
                    Collections.singletonList(dto.getAssignedTo()), id, order.getOrderNo());
        } catch (Exception e) {
            log.warn("发送转单通知失败: {}", e.getMessage());
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void suspendOrder(Long id, String remark) {
        WorkOrder order = getById(id);
        checkNotNull(order, "工单不存在");
        checkTransition(order.getStatus(), "SUSPENDED");

        order.setStatus("SUSPENDED");
        this.updateById(order);

        orderLogService.addLog(id, "SUSPEND", "PROCESSING", "SUSPENDED",
                remark != null ? remark : "挂起", null);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void resumeOrder(Long id) {
        WorkOrder order = getById(id);
        checkNotNull(order, "工单不存在");
        checkTransition(order.getStatus(), "PROCESSING");

        order.setStatus("PROCESSING");
        this.updateById(order);

        orderLogService.addLog(id, "RESUME", "SUSPENDED", "PROCESSING", "恢复处理", null);
    }

    @Override
    public void urgeOrder(Long id) {
        WorkOrder order = getById(id);
        checkNotNull(order, "工单不存在");

        orderLogService.addLog(id, "URGE", order.getStatus(), order.getStatus(), "催办", null);

        // 通知处理人
        if (order.getAssignedTo() != null) {
            try {
                notificationHelper.notifyUsers("WORK_ORDER_URGED",
                        Collections.singletonList(order.getAssignedTo()), id, order.getOrderNo());
            } catch (Exception e) {
                log.warn("发送催办通知失败: {}", e.getMessage());
            }
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void claimOrder(Long id) {
        WorkOrder order = getById(id);
        checkNotNull(order, "工单不存在");
        if (!"POOL".equals(order.getStatus())) {
            throw new RuntimeException("仅抢单池中的工单可认领");
        }

        Long userId = SecurityUtils.getCurrentUserId();
        String username = SecurityUtils.getCurrentUsername();

        order.setStatus("ASSIGNED");
        order.setAssignedTo(userId);
        order.setAssignedName(username);
        order.setAssignedAt(LocalDateTime.now());
        this.updateById(order);

        orderLogService.addLog(id, "CLAIM", "POOL", "ASSIGNED",
                username + " 认领工单", null);
    }

    // ==================== 审批 ====================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void submitForApproval(Long id) {
        WorkOrder order = getById(id);
        checkNotNull(order, "工单不存在");
        checkTransition(order.getStatus(), "PENDING_APPROVAL");

        order.setStatus("PENDING_APPROVAL");
        order.setApprovalStatus("PENDING");
        this.updateById(order);

        orderLogService.addLog(id, "SUBMIT_APPROVAL", "PENDING", "PENDING_APPROVAL",
                "提交审批", null);

        // 通过工作流引擎启动审批流程(如果配置了)
        // 这里先记录状态，工作流回调会处理后续
    }

    // ==================== 查询 ====================

    @Override
    public PageResult<WorkOrder> getPage(int page, int size, String orderType, String status,
                                         String priority, String keyword,
                                         String startTime, String endTime,
                                         Long assignedTo, Long creatorId) {
        String dataScopeSql = resolveWorkOrderOrgFilter();
        Page<WorkOrder> pageParam = new Page<WorkOrder>(page, size);
        IPage<WorkOrder> result = workOrderMapper.selectPageWithJoin(pageParam,
                orderType, status, priority, keyword, startTime, endTime, assignedTo, creatorId, dataScopeSql);
        return PageResult.of(result);
    }

    @Override
    public PageResult<WorkOrder> getPageByCreatorAndSource(int page, int size, Long creatorId, String sources) {
        log.info("getPageByCreatorAndSource: creatorId={}, sources={}", creatorId, sources);
        String dataScopeSql = resolveWorkOrderOrgFilter();
        Page<WorkOrder> pageParam = new Page<WorkOrder>(page, size);
        IPage<WorkOrder> result = workOrderMapper.selectPageByCreatorAndSource(pageParam, creatorId, sources, dataScopeSql);
        log.info("getPageByCreatorAndSource result: total={}, records={}", result.getTotal(), result.getRecords().size());
        return PageResult.of(result);
    }

    @Override
    public WorkOrderVO getDetail(Long id) {
        WorkOrder order = workOrderMapper.selectDetailById(id);
        if (order == null) {
            return null;
        }

        WorkOrderVO vo = new WorkOrderVO();
        BeanUtils.copyProperties(order, vo);

        // 查询报修扩展
        if ("REPAIR".equals(order.getOrderType())) {
            LambdaQueryWrapper<RepairDetail> wrapper = new LambdaQueryWrapper<RepairDetail>()
                    .eq(RepairDetail::getOrderId, id)
                    .eq(RepairDetail::getDeleted, 0);
            RepairDetail detail = repairDetailMapper.selectOne(wrapper);
            if (detail != null) {
                WorkOrderVO.RepairDetailVO detailVO = new WorkOrderVO.RepairDetailVO();
                BeanUtils.copyProperties(detail, detailVO);
                vo.setRepairDetail(detailVO);
            }
        }

        // 查询处理记录
        List<OrderLog> logs = orderLogMapper.selectByOrderId(id);
        List<WorkOrderVO.OrderLogVO> logVOs = new ArrayList<WorkOrderVO.OrderLogVO>();
        for (OrderLog logEntry : logs) {
            WorkOrderVO.OrderLogVO logVO = new WorkOrderVO.OrderLogVO();
            BeanUtils.copyProperties(logEntry, logVO);
            logVOs.add(logVO);
        }
        vo.setLogs(logVOs);

        return vo;
    }

    @Override
    public WorkOrderStatisticsVO getStatistics() {
        WorkOrderStatisticsVO stats = new WorkOrderStatisticsVO();

        List<Map<String, Object>> statusCounts = workOrderMapper.selectStatusCounts();
        int total = 0;
        int pending = 0;
        int processing = 0;
        int completed = 0;

        for (Map<String, Object> row : statusCounts) {
            String status = (String) row.get("status");
            int count = ((Number) row.get("count")).intValue();
            total += count;

            if ("PENDING".equals(status) || "POOL".equals(status) || "PENDING_APPROVAL".equals(status)) {
                pending += count;
            } else if ("ASSIGNED".equals(status) || "PROCESSING".equals(status) || "SUSPENDED".equals(status)) {
                processing += count;
            } else if ("COMPLETED".equals(status) || "VERIFIED".equals(status) || "CLOSED".equals(status)) {
                completed += count;
            }
        }

        stats.setTotalCount(total);
        stats.setPendingCount(pending);
        stats.setProcessingCount(processing);
        stats.setCompletedCount(completed);
        stats.setOverdueCount(workOrderMapper.selectOverdueCount());
        stats.setTodayCreated(workOrderMapper.selectTodayCreatedCount());
        stats.setTodayCompleted(workOrderMapper.selectTodayCompletedCount());
        stats.setUrgentCount(workOrderMapper.selectUrgentCount());

        return stats;
    }

    @Override
    public WorkOrderVO getByQueryCode(String queryCode) {
        LambdaQueryWrapper<WorkOrder> wrapper = new LambdaQueryWrapper<WorkOrder>()
                .eq(WorkOrder::getQueryCode, queryCode)
                .eq(WorkOrder::getDeleted, 0);
        WorkOrder order = this.getOne(wrapper);
        if (order == null) {
            return null;
        }

        // 返回脱敏信息
        WorkOrderVO vo = new WorkOrderVO();
        vo.setOrderNo(order.getOrderNo());
        vo.setTitle(order.getTitle());
        vo.setStatus(order.getStatus());
        vo.setPriority(order.getPriority());
        vo.setCreateTime(order.getCreateTime());
        vo.setCompletedAt(order.getCompletedAt());
        return vo;
    }

    // ==================== 数据权限 ====================

    /**
     * 解析工单的组织过滤SQL片段。
     * WorkOrder无org_id，通过 building_id → asset_building.primary_dept_id 关联组织。
     * 非总部用户只能看到本组织下楼栋关联的工单。
     */
    private String resolveWorkOrderOrgFilter() {
        Long orgId = SecurityUtils.getCurrentOrgId();
        Integer orgLevel = SecurityUtils.getCurrentOrgLevel();

        // 超级管理员或总部用户不过滤
        if (orgId == null || (orgLevel != null && orgLevel == 1)) {
            return null;
        }

        // 通过 building_id 关联 asset_building 的 primary_dept_id 过滤
        // 对于没有 building_id 的工单（如公共报修），也允许看到（NULL安全）
        return "(w.building_id IS NULL OR w.building_id IN " +
               "(SELECT ab.id FROM asset_building ab WHERE ab.primary_dept_id = " + orgId + " AND ab.deleted = 0))";
    }

    // ==================== 内部方法 ====================

    private String generateOrderNo() {
        String dateStr = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        String prefix = "WO" + dateStr;
        Integer maxSeq = workOrderMapper.selectMaxSeqToday(prefix);
        int nextSeq = (maxSeq != null ? maxSeq : 0) + 1;
        return prefix + String.format("%04d", nextSeq);
    }

    private String generateQueryCode() {
        Random random = new Random();
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 6; i++) {
            sb.append(random.nextInt(10));
        }
        // 检查唯一性
        String code = sb.toString();
        LambdaQueryWrapper<WorkOrder> wrapper = new LambdaQueryWrapper<WorkOrder>()
                .eq(WorkOrder::getQueryCode, code)
                .eq(WorkOrder::getDeleted, 0);
        if (this.count(wrapper) > 0) {
            return generateQueryCode(); // 重试
        }
        return code;
    }

    private void saveRepairDetail(Long orderId, WorkOrderCreateDTO dto) {
        // 删除旧记录
        LambdaQueryWrapper<RepairDetail> delWrapper = new LambdaQueryWrapper<RepairDetail>()
                .eq(RepairDetail::getOrderId, orderId);
        repairDetailMapper.delete(delWrapper);

        if (dto.getRepairType() != null) {
            RepairDetail detail = new RepairDetail();
            detail.setOrderId(orderId);
            detail.setRepairType(dto.getRepairType());
            detail.setFaultLocation(dto.getFaultLocation());
            detail.setFaultDescription(dto.getFaultDescription());
            repairDetailMapper.insert(detail);
        }
    }

    private void updateRepairDetailIfNeeded(Long orderId, WorkOrderProcessDTO dto) {
        if (dto.getRepairMethod() == null && dto.getMaterialCost() == null
                && dto.getLaborCost() == null && dto.getRepairResult() == null) {
            return;
        }

        LambdaQueryWrapper<RepairDetail> wrapper = new LambdaQueryWrapper<RepairDetail>()
                .eq(RepairDetail::getOrderId, orderId);
        RepairDetail detail = repairDetailMapper.selectOne(wrapper);
        if (detail == null) {
            return;
        }

        if (dto.getRepairMethod() != null) detail.setRepairMethod(dto.getRepairMethod());
        if (dto.getMaterialCost() != null) detail.setMaterialCost(dto.getMaterialCost());
        if (dto.getLaborCost() != null) detail.setLaborCost(dto.getLaborCost());
        if (dto.getRepairResult() != null) detail.setRepairResult(dto.getRepairResult());

        // 计算总费用
        if (detail.getMaterialCost() != null || detail.getLaborCost() != null) {
            java.math.BigDecimal mat = detail.getMaterialCost() != null ? detail.getMaterialCost() : java.math.BigDecimal.ZERO;
            java.math.BigDecimal lab = detail.getLaborCost() != null ? detail.getLaborCost() : java.math.BigDecimal.ZERO;
            detail.setTotalCost(mat.add(lab));
        }

        repairDetailMapper.updateById(detail);
    }

    private void checkNotNull(WorkOrder order, String message) {
        if (order == null) {
            throw new RuntimeException(message);
        }
    }

    private void checkStatus(WorkOrder order, String expectedStatus, String message) {
        if (!expectedStatus.equals(order.getStatus())) {
            throw new RuntimeException(message + "，当前状态: " + order.getStatus());
        }
    }

    private void checkTransition(String currentStatus, String targetStatus) {
        List<String> allowed = ALLOWED_TRANSITIONS.get(currentStatus);
        if (allowed == null || !allowed.contains(targetStatus)) {
            throw new RuntimeException("不允许的状态转换: " + currentStatus + " → " + targetStatus);
        }
    }

    private String getHandlerName(Long userId) {
        if (userId == null) return null;
        try {
            List<Map<String, Object>> handlers = dispatchService.getAvailableHandlers(null);
            for (Map<String, Object> h : handlers) {
                if (userId.equals(((Number) h.get("userId")).longValue())) {
                    String realname = (String) h.get("realname");
                    return realname != null ? realname : (String) h.get("username");
                }
            }
        } catch (Exception e) {
            log.warn("查询处理人姓名失败: {}", e.getMessage());
        }
        return String.valueOf(userId);
    }
}
