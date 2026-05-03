package com.mallmanagesystem.workflow.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.mallmanagesystem.common.BusinessException;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.workflow.dto.ProcessProgressDTO;
import com.mallmanagesystem.workflow.dto.ProcessStartDTO;
import com.mallmanagesystem.workflow.engine.GraphParser.GraphNode;
import com.mallmanagesystem.workflow.engine.WorkflowEngine;
import com.mallmanagesystem.workflow.entity.*;
import com.mallmanagesystem.workflow.handler.BusinessCallbackHandler;
import com.mallmanagesystem.workflow.mapper.WfBusinessProcessMapper;
import com.mallmanagesystem.workflow.mapper.WfNodeConfigMapper;
import com.mallmanagesystem.workflow.mapper.WfProcessInstanceMapper;
import com.mallmanagesystem.workflow.mapper.WfTaskMapper;
import com.mallmanagesystem.workflow.service.IWfApprovalRecordService;
import com.mallmanagesystem.workflow.service.IWfBusinessTypeService;
import com.mallmanagesystem.workflow.service.IWfProcessDefinitionService;
import com.mallmanagesystem.workflow.service.IWfProcessInstanceService;
import com.mallmanagesystem.workflow.service.IWfTaskService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.*;

/**
 * 流程实例Service实现类（轻量级引擎）
 *
 * @author system
 * @version 1.0.0
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class WfProcessInstanceServiceImpl extends ServiceImpl<WfProcessInstanceMapper, WfProcessInstance>
        implements IWfProcessInstanceService {

    private final WfProcessInstanceMapper processInstanceMapper;
    private final IWfProcessDefinitionService processDefinitionService;
    private final WfNodeConfigMapper nodeConfigMapper;
    private final WorkflowEngine workflowEngine;
    private final BusinessCallbackHandler callbackHandler;
    private final WfBusinessProcessMapper businessProcessMapper;
    private final IWfBusinessTypeService wfBusinessTypeService;
    private final WfTaskMapper taskMapper;

    private IWfTaskService taskService;

    private IWfApprovalRecordService approvalRecordService;

    private IWfProcessInstanceService self;

    @Autowired
    @Lazy
    public void setTaskService(IWfTaskService taskService) {
        this.taskService = taskService;
    }

    @Autowired
    @Lazy
    public void setApprovalRecordService(IWfApprovalRecordService approvalRecordService) {
        this.approvalRecordService = approvalRecordService;
    }

    @Autowired
    @Lazy
    public void setSelf(IWfProcessInstanceService self) {
        this.self = self;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long startProcess(ProcessStartDTO dto) {
        try {
            if (dto == null) {
                throw BusinessException.badRequest("流程启动信息不能为空");
            }

            // 如果未指定 processKey，根据 businessType 自动查找
            if (!StringUtils.hasText(dto.getProcessKey())) {
                List<WfBusinessProcess> bpList = businessProcessMapper.selectActiveByBusinessType(dto.getBusinessType());
                // 父类型回退：通过业务类型字典表查找父级编码
                if ((bpList == null || bpList.isEmpty()) && dto.getBusinessType() != null) {
                    String parentType = wfBusinessTypeService.getParentCode(dto.getBusinessType());
                    if (parentType != null) {
                        bpList = businessProcessMapper.selectActiveByBusinessType(parentType);
                        if (bpList != null && !bpList.isEmpty()) {
                            log.info("流程配置父类型回退: {} → {}, processKey={}", dto.getBusinessType(), parentType, bpList.get(0).getProcessKey());
                        }
                    }
                }
                if (bpList == null || bpList.isEmpty()) {
                    throw BusinessException.notFound("未找到业务类型[" + dto.getBusinessType() + "]对应的流程配置");
                }
                dto.setProcessKey(bpList.get(0).getProcessKey());
            }

            // 获取流程定义
            WfProcessDefinition definition = processDefinitionService.getLatestByProcessKey(dto.getProcessKey());
            if (definition == null) {
                throw BusinessException.notFound("流程定义不存在");
            }
            if (definition.getStatus() != 1) {
                throw BusinessException.badRequest("流程定义未启用");
            }
            if (definition.getDeployed() != 1) {
                throw BusinessException.badRequest("流程定义未发布");
            }
            if (!StringUtils.hasText(definition.getGraphData())) {
                throw BusinessException.badRequest("流程定义缺少流程图数据");
            }

            // 检查是否有进行中的流程
            WfProcessInstance existingInstance = getByBusiness(dto.getBusinessType(), dto.getBusinessId());
            if (existingInstance != null && "RUNNING".equals(existingInstance.getInstanceStatus())) {
                throw BusinessException.badRequest("该业务已有进行中的流程");
            }

            // 标记该业务下旧的已驳回流程为废弃状态（当新流程启动时）
            markSupersededByBusiness(dto.getBusinessType(), dto.getBusinessId());

            // 获取当前用户信息
            Long initiatorId = getCurrentUserId();
            String initiatorName = getCurrentUserName();

            // 创建流程实例记录
            WfProcessInstance instance = new WfProcessInstance();
            instance.setProcessDefinitionId(definition.getId());
            instance.setProcessKey(dto.getProcessKey());
            instance.setProcessName(definition.getProcessName());
            instance.setBusinessType(dto.getBusinessType());
            instance.setBusinessId(dto.getBusinessId());
            instance.setBusinessTitle(dto.getBusinessTitle());
            instance.setBusinessUrl(dto.getBusinessUrl());
            instance.setInitiatorId(initiatorId);
            instance.setInitiatorName(initiatorName);
            instance.setMerchantId(dto.getMerchantId());
            instance.setInstanceStatus("RUNNING");
            instance.setStartTime(LocalDateTime.now());
            // 保存流程图快照
            instance.setGraphSnapshot(definition.getGraphData());

            // 保存流程变量
            if (dto.getVariables() != null && !dto.getVariables().isEmpty()) {
                instance.setVariables(com.alibaba.fastjson.JSON.toJSONString(dto.getVariables()));
            }

            this.save(instance);

            // 创建发起审批记录
            WfApprovalRecord startRecord = new WfApprovalRecord();
            startRecord.setProcessInstanceId(instance.getId());
            startRecord.setBusinessType(dto.getBusinessType());
            startRecord.setBusinessId(dto.getBusinessId());
            startRecord.setOperatorId(initiatorId);
            startRecord.setOperatorName(initiatorName);
            startRecord.setAction("START");
            startRecord.setActionName("发起流程");
            startRecord.setComment("提交审批");
            startRecord.setOperateTime(LocalDateTime.now());
            approvalRecordService.createRecord(startRecord);

            // 获取第一个任务节点并创建任务
            GraphNode firstTaskNode = workflowEngine.getFirstTaskNode(definition.getGraphData());
            if (firstTaskNode != null) {
                createTaskForNode(firstTaskNode, instance, definition);
                instance.setCurrentNodeId(firstTaskNode.getId());
                instance.setCurrentNodeName(firstTaskNode.getName());
                this.updateById(instance);
            } else {
                // 没有任务节点，直接结束流程
                instance.setInstanceStatus("COMPLETED");
                instance.setResult("APPROVED");
                instance.setEndTime(LocalDateTime.now());
                this.updateById(instance);
            }

            // 触发业务回调（使用增强方法传递完整上下文）
            callbackHandler.onProcessStart(
                    dto.getBusinessType(),
                    dto.getBusinessId(),
                    instance.getId(),
                    instance.getBusinessTitle(),
                    dto.getVariables(),
                    definition.getId(),
                    definition.getProcessKey(),
                    initiatorId,
                    initiatorName
            );

            log.info("流程启动成功: processKey={}, businessType={}, businessId={}, instanceId={}",
                    dto.getProcessKey(), dto.getBusinessType(), dto.getBusinessId(), instance.getId());

            return instance.getId();
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("启动流程失败", e);
            throw BusinessException.systemError("启动流程失败: " + e.getMessage());
        }
    }

    private void createTaskForNode(GraphNode node, WfProcessInstance instance, WfProcessDefinition definition) {
        // 查找节点配置
        WfNodeConfig nodeConfig = nodeConfigMapper.selectByDefinitionAndNodeId(
                definition.getId(), node.getId());

        // 创建任务
        List<WfTask> tasks = workflowEngine.createTasksFromNode(node, nodeConfig, instance, definition);
        for (WfTask task : tasks) {
            taskService.createTask(task);
        }
    }

    @Override
    public PageResult<WfProcessInstance> getMyInitiatedPage(Integer page, Integer size,
                                                             Long initiatorId, String status, String keyword) {
        try {
            IPage<WfProcessInstance> pageInfo = processInstanceMapper.selectPageByInitiator(
                    new Page<>(page, size), initiatorId, status, keyword);
            return PageResult.of(pageInfo.getRecords(), pageInfo.getTotal(), page, size);
        } catch (Exception e) {
            log.error("分页查询我发起的流程失败", e);
            throw BusinessException.systemError("查询流程列表失败");
        }
    }

    @Override
    public WfProcessInstance getProcessInstanceById(Long id) {
        try {
            if (id == null) {
                throw BusinessException.badRequest("流程实例ID不能为空");
            }

            WfProcessInstance instance = this.getById(id);
            if (instance == null || instance.getDeleted() == 1) {
                throw BusinessException.notFound("流程实例不存在");
            }

            return instance;
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("根据ID获取流程实例详情失败, id: {}", id, e);
            throw BusinessException.systemError("获取流程实例详情失败");
        }
    }

    @Override
    public WfProcessInstance getByBusiness(String businessType, Long businessId) {
        try {
            return processInstanceMapper.selectByBusiness(businessType, businessId);
        } catch (Exception e) {
            log.error("根据业务获取流程实例失败, businessType: {}, businessId: {}", businessType, businessId, e);
            return null;
        }
    }

    @Override
    public boolean hasRunningProcessByBusinessId(Long businessId) {
        try {
            long count = this.count(
                new com.baomidou.mybatisplus.core.conditions.query.QueryWrapper<WfProcessInstance>()
                    .eq("business_id", businessId)
                    .eq("instance_status", "RUNNING")
                    .eq("deleted", 0)
            );
            return count > 0;
        } catch (Exception e) {
            log.error("根据业务ID检查进行中流程失败, businessId: {}", businessId, e);
            return false;
        }
    }

    /**
     * 标记该业务下旧的已驳回/已取消流程为废弃状态
     * 当新流程启动时调用，确保旧流程不再可操作
     */
    @Transactional(rollbackFor = Exception.class)
    public void markSupersededByBusiness(String businessType, Long businessId) {
        try {
            com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper<WfProcessInstance> wrapper =
                new com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper<WfProcessInstance>()
                    .eq(WfProcessInstance::getBusinessType, businessType)
                    .eq(WfProcessInstance::getBusinessId, businessId)
                    .in(WfProcessInstance::getInstanceStatus, Arrays.asList("REJECTED", "CANCELLED"))
                    .eq(WfProcessInstance::getDeleted, 0)
                    .set(WfProcessInstance::getInstanceStatus, "SUPERSEDED");
            this.update(wrapper);
        } catch (Exception e) {
            log.error("标记废弃流程失败, businessType: {}, businessId: {}", businessType, businessId, e);
        }
    }

    @Override
    public ProcessProgressDTO getProcessProgress(Long processInstanceId) {
        try {
            WfProcessInstance instance = getProcessInstanceById(processInstanceId);

            ProcessProgressDTO progress = new ProcessProgressDTO();
            progress.setProcessInstance(instance);

            // 获取当前待处理任务
            List<WfTask> allTasks = taskService.getTasksByProcessInstanceId(processInstanceId);
            List<WfTask> pendingTasks = new ArrayList<>();
            for (WfTask task : allTasks) {
                if ("PENDING".equals(task.getTaskStatus())) {
                    pendingTasks.add(task);
                }
            }
            progress.setCurrentTasks(pendingTasks);

            // 获取审批记录
            List<WfApprovalRecord> approvalRecords = approvalRecordService.getByProcessInstanceId(processInstanceId);
            progress.setApprovalRecords(approvalRecords);

            // 构建节点进度列表
            progress.setNodeList(buildNodeList(instance, allTasks, approvalRecords));

            return progress;
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("获取流程进度失败, processInstanceId: {}", processInstanceId, e);
            throw BusinessException.systemError("获取流程进度失败");
        }
    }

    /**
     * 构建节点进度列表：从流程定义中提取所有审批节点，结合任务和审批记录计算每个节点的状态
     */
    private List<ProcessProgressDTO.NodeProgressDTO> buildNodeList(
            WfProcessInstance instance, List<WfTask> allTasks, List<WfApprovalRecord> approvalRecords) {

        List<ProcessProgressDTO.NodeProgressDTO> nodeList = new ArrayList<>();

        // 获取流程定义的所有审批节点（已按顺序排列）
        WfProcessDefinition definition = processDefinitionService.getById(instance.getProcessDefinitionId());
        if (definition == null || !StringUtils.hasText(definition.getGraphData())) {
            return nodeList;
        }
        List<GraphNode> taskNodes = workflowEngine.getAllTaskNodes(definition.getGraphData());

        // 按 nodeId 索引任务（取最新的一条）
        Map<String, WfTask> taskByNodeId = new HashMap<>();
        for (WfTask task : allTasks) {
            taskByNodeId.put(task.getNodeId(), task);
        }

        // 按 nodeId 索引审批记录（排除 START，取最新）
        Map<String, WfApprovalRecord> recordByNodeId = new HashMap<>();
        for (WfApprovalRecord record : approvalRecords) {
            if (record.getNodeId() != null && !"START".equals(record.getAction())) {
                recordByNodeId.put(record.getNodeId(), record);
            }
        }

        String currentNodeId = instance.getCurrentNodeId();
        boolean isCompleted = "COMPLETED".equals(instance.getInstanceStatus());
        boolean isCancelled = "CANCELLED".equals(instance.getInstanceStatus());

        for (GraphNode node : taskNodes) {
            ProcessProgressDTO.NodeProgressDTO dto = new ProcessProgressDTO.NodeProgressDTO();
            dto.setNodeId(node.getId());
            dto.setNodeName(node.getName());

            WfTask task = taskByNodeId.get(node.getId());
            WfApprovalRecord record = recordByNodeId.get(node.getId());

            if (record != null) {
                // 有审批记录 → 已处理
                if ("REJECT".equals(record.getAction())) {
                    dto.setStatus("REJECTED");
                } else {
                    dto.setStatus("COMPLETED");
                }
                dto.setAssigneeName(record.getOperatorName());
                dto.setCompleteTime(record.getOperateTime() != null ? record.getOperateTime().toString() : null);
                dto.setComment(record.getComment());
            } else if (task != null && "PENDING".equals(task.getTaskStatus())) {
                // 有待处理任务 → 当前节点
                dto.setStatus("CURRENT");
                dto.setAssigneeName(task.getAssigneeName());
            } else if (isCompleted || isCancelled) {
                // 流程已结束但该节点无记录 → 跳过的节点标记为 PENDING
                dto.setStatus("PENDING");
            } else {
                // 未到达
                dto.setStatus("PENDING");
            }

            nodeList.add(dto);
        }

        return nodeList;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean withdrawProcess(Long processInstanceId, String reason) {
        try {
            WfProcessInstance instance = getProcessInstanceById(processInstanceId);

            if (!"RUNNING".equals(instance.getInstanceStatus())) {
                throw BusinessException.badRequest("只有进行中的流程可以撤回");
            }

            Long currentUserId = getCurrentUserId();
            if (!instance.getInitiatorId().equals(currentUserId)) {
                throw BusinessException.badRequest("只有发起人可以撤回流程");
            }

            // 更新流程实例状态
            instance.setInstanceStatus("CANCELLED");
            instance.setEndTime(LocalDateTime.now());
            if (instance.getStartTime() != null) {
                instance.setDuration(java.time.Duration.between(instance.getStartTime(), LocalDateTime.now()).toMillis());
            }
            this.updateById(instance);

            // 取消所有待处理任务
            taskService.cancelTasksByProcessInstanceId(processInstanceId);

            // 创建撤回审批记录
            WfApprovalRecord record = new WfApprovalRecord();
            record.setProcessInstanceId(processInstanceId);
            record.setBusinessType(instance.getBusinessType());
            record.setBusinessId(instance.getBusinessId());
            record.setOperatorId(currentUserId);
            record.setOperatorName(getCurrentUserName());
            record.setAction("WITHDRAW");
            record.setActionName("撤回流程");
            record.setComment(reason);
            record.setOperateTime(LocalDateTime.now());
            approvalRecordService.createRecord(record);

            // 触发业务回调
            callbackHandler.onProcessWithdraw(instance.getBusinessType(), instance.getBusinessId());

            return true;
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("撤回流程失败, processInstanceId: {}", processInstanceId, e);
            throw BusinessException.systemError("撤回流程失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean terminateProcess(Long processInstanceId, String reason) {
        try {
            WfProcessInstance instance = getProcessInstanceById(processInstanceId);

            if (!"RUNNING".equals(instance.getInstanceStatus())) {
                throw BusinessException.badRequest("只有进行中的流程可以终止");
            }

            // 更新流程实例状态
            instance.setInstanceStatus("CANCELLED");
            instance.setEndTime(LocalDateTime.now());
            if (instance.getStartTime() != null) {
                instance.setDuration(java.time.Duration.between(instance.getStartTime(), LocalDateTime.now()).toMillis());
            }
            this.updateById(instance);

            // 取消所有待处理任务
            taskService.cancelTasksByProcessInstanceId(processInstanceId);

            // 创建终止审批记录
            WfApprovalRecord record = new WfApprovalRecord();
            record.setProcessInstanceId(processInstanceId);
            record.setBusinessType(instance.getBusinessType());
            record.setBusinessId(instance.getBusinessId());
            record.setOperatorId(getCurrentUserId());
            record.setOperatorName(getCurrentUserName());
            record.setAction("CANCEL");
            record.setActionName("终止流程");
            record.setComment(reason);
            record.setOperateTime(LocalDateTime.now());
            approvalRecordService.createRecord(record);

            // 触发业务回调
            callbackHandler.onProcessTerminate(instance.getBusinessType(), instance.getBusinessId());

            return true;
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("终止流程失败, processInstanceId: {}", processInstanceId, e);
            throw BusinessException.systemError("终止流程失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean suspendProcess(Long processInstanceId) {
        try {
            WfProcessInstance instance = getProcessInstanceById(processInstanceId);

            if (!"RUNNING".equals(instance.getInstanceStatus())) {
                throw BusinessException.badRequest("只有进行中的流程可以挂起");
            }

            instance.setInstanceStatus("SUSPENDED");
            return this.updateById(instance);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("挂起流程失败, processInstanceId: {}", processInstanceId, e);
            throw BusinessException.systemError("挂起流程失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean activateProcess(Long processInstanceId) {
        try {
            WfProcessInstance instance = getProcessInstanceById(processInstanceId);

            if (!"SUSPENDED".equals(instance.getInstanceStatus())) {
                throw BusinessException.badRequest("只有已挂起的流程可以激活");
            }

            instance.setInstanceStatus("RUNNING");
            return this.updateById(instance);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("激活流程失败, processInstanceId: {}", processInstanceId, e);
            throw BusinessException.systemError("激活流程失败");
        }
    }

    @Override
    public Map<String, Object> countByStatus(Long initiatorId) {
        try {
            List<Map<String, Object>> list = processInstanceMapper.countByStatus(initiatorId);
            Map<String, Object> result = new HashMap<>();
            for (Map<String, Object> item : list) {
                result.put((String) item.get("status"), item.get("count"));
            }
            return result;
        } catch (Exception e) {
            log.error("统计各状态的流程实例数量失败", e);
            return new HashMap<>();
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateCurrentNode(Long processInstanceId, String nodeId, String nodeName) {
        try {
            WfProcessInstance instance = getProcessInstanceById(processInstanceId);
            instance.setCurrentNodeId(nodeId);
            instance.setCurrentNodeName(nodeName);
            this.updateById(instance);
        } catch (Exception e) {
            log.error("更新流程实例当前节点失败, processInstanceId: {}", processInstanceId, e);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void completeProcessInstance(Long processInstanceId, String result) {
        completeProcessInstance(processInstanceId, result, null);
    }

    /**
     * 完成流程实例（带审批意见）
     */
    @Transactional(rollbackFor = Exception.class)
    public void completeProcessInstance(Long processInstanceId, String result, String comment) {
        WfProcessInstance instance = getProcessInstanceById(processInstanceId);
        if (instance == null) {
            throw BusinessException.notFound("流程实例不存在");
        }
        instance.setInstanceStatus("REJECTED".equals(result) ? "REJECTED" : "COMPLETED");
        instance.setResult(result);
        instance.setEndTime(LocalDateTime.now());
        if (instance.getStartTime() != null) {
            instance.setDuration(java.time.Duration.between(instance.getStartTime(), LocalDateTime.now()).toMillis());
        }
        this.updateById(instance);

        // 解析流程变量
        Map<String, Object> parsedVariables = null;
        if (instance.getVariables() != null && !instance.getVariables().isEmpty()) {
            try {
                parsedVariables = com.alibaba.fastjson.JSON.parseObject(instance.getVariables(),
                        new com.alibaba.fastjson.TypeReference<Map<String, Object>>() {});
            } catch (Exception e) {
                log.warn("解析流程变量失败: {}", e.getMessage());
            }
        }
        final Map<String, Object> variables = parsedVariables != null ? parsedVariables : new HashMap<String, Object>();

        // 查询上一个完成任务的审批人ID
        Long prevAssigneeId = taskMapper.selectLastCompletedAssigneeId(processInstanceId);
        if (prevAssigneeId != null) {
            variables.put("prevAssigneeId", prevAssigneeId);
        }

        log.info("流程实例完成: processInstanceId={}, businessType={}, businessId={}, result={}",
                processInstanceId, instance.getBusinessType(), instance.getBusinessId(), result);

        // 业务回调放到事务提交后异步执行（回调内部异常不会影响流程状态更新）
        final String businessType = instance.getBusinessType();
        final Long businessId = instance.getBusinessId();
        final Long instanceId = instance.getId();
        final String businessTitle = instance.getBusinessTitle();
        final Long duration = instance.getDuration();

        org.springframework.transaction.support.TransactionSynchronizationManager.registerSynchronization(
                new org.springframework.transaction.support.TransactionSynchronization() {
                    @Override
                    public void afterCommit() {
                        try {
                            callbackHandler.onProcessComplete(
                                    businessType, businessId, result, instanceId,
                                    businessTitle, variables, comment, duration);
                        } catch (Exception e) {
                            log.error("流程完成回调异步执行失败: processInstanceId={}, businessType={}, businessId={}",
                                    processInstanceId, businessType, businessId, e);
                        }
                    }
                }
        );
    }

    /**
     * 推进流程到下一个节点
     */
    @Transactional(rollbackFor = Exception.class)
    public void advanceProcess(Long processInstanceId, String currentNodeId, Map<String, Object> variables) {
        advanceProcess(processInstanceId, currentNodeId, variables, null);
    }

    /**
     * 推进流程到下一个节点（带审批意见）
     */
    @Transactional(rollbackFor = Exception.class)
    public void advanceProcess(Long processInstanceId, String currentNodeId,
                                Map<String, Object> variables, String comment) {
        try {
            WfProcessInstance instance = getProcessInstanceById(processInstanceId);
            WfProcessDefinition definition = processDefinitionService.getById(instance.getProcessDefinitionId());

            String graphData = instance.getGraphSnapshot();
            if (!StringUtils.hasText(graphData)) {
                graphData = definition.getGraphData();
            }

            // 获取下一个任务节点
            GraphNode nextNode = workflowEngine.getNextTaskNode(graphData, currentNodeId, variables);

            if (nextNode == null) {
                // 流程结束，在新事务中完成流程（回调异常不影响审批主事务）
                try {
                    self.doCompleteProcessInNewTransaction(processInstanceId, "APPROVED", comment);
                } catch (Exception e) {
                    log.error("流程完成回调执行异常（审批已通过，流程状态更新可能在回调中失败）, processInstanceId={}", processInstanceId, e);
                }
            } else {
                // 创建下一个任务
                createTaskForNode(nextNode, instance, definition);
                updateCurrentNode(processInstanceId, nextNode.getId(), nextNode.getName());
            }
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("推进流程失败, processInstanceId: {}", processInstanceId, e);
            throw BusinessException.systemError("推进流程失败");
        }
    }

    /**
     * 在新事务中完成流程实例（回调异常不影响外层审批事务）
     */
    @Override
    @Transactional(rollbackFor = Exception.class, propagation = Propagation.REQUIRES_NEW)
    public void doCompleteProcessInNewTransaction(Long processInstanceId, String result, String comment) {
        completeProcessInstance(processInstanceId, result, comment);
    }

    private Long getCurrentUserId() {
        try {
            Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
            if (authentication != null && authentication.getPrincipal() != null) {
                Object principal = authentication.getPrincipal();
                if (principal instanceof com.mallmanagesystem.security.LoginUser) {
                    return ((com.mallmanagesystem.security.LoginUser) principal).getUserId();
                }
            }
        } catch (Exception e) {
            log.warn("获取当前用户ID失败", e);
        }
        return 1L;
    }

    private String getCurrentUserName() {
        try {
            Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
            if (authentication != null && authentication.getPrincipal() != null) {
                Object principal = authentication.getPrincipal();
                if (principal instanceof com.mallmanagesystem.security.LoginUser) {
                    return ((com.mallmanagesystem.security.LoginUser) principal).getUsername();
                }
            }
        } catch (Exception e) {
            log.warn("获取当前用户名失败", e);
        }
        return "系统管理员";
    }
}
