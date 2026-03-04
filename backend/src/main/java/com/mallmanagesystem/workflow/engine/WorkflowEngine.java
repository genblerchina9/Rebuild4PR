package com.mallmanagesystem.workflow.engine;

import com.mallmanagesystem.entity.SysRole;
import com.mallmanagesystem.entity.SysUser;
import com.mallmanagesystem.mapper.SysRoleMapper;
import com.mallmanagesystem.mapper.SysUserMapper;
import com.mallmanagesystem.workflow.engine.GraphParser.*;
import com.mallmanagesystem.workflow.entity.WfNodeConfig;
import com.mallmanagesystem.workflow.entity.WfProcessDefinition;
import com.mallmanagesystem.workflow.entity.WfProcessInstance;
import com.mallmanagesystem.workflow.entity.WfTask;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.*;

/**
 * 轻量级工作流引擎
 * 负责流程的启动、推进和任务创建
 *
 * @author system
 * @version 1.0.0
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class WorkflowEngine {

    private final GraphParser graphParser;
    private final SysRoleMapper sysRoleMapper;
    private final SysUserMapper sysUserMapper;

    /**
     * 获取流程的第一个任务节点
     *
     * @param graphData 流程图JSON数据
     * @return 第一个任务节点
     */
    public GraphNode getFirstTaskNode(String graphData) {
        ProcessGraph graph = graphParser.parse(graphData);
        GraphNode startNode = graph.getStartNode();
        if (startNode == null) {
            throw new RuntimeException("流程图缺少开始节点");
        }
        return findNextTaskNode(graph, startNode.getId(), null);
    }

    /**
     * 获取下一个任务节点
     *
     * @param graphData     流程图JSON数据
     * @param currentNodeId 当前节点ID
     * @param variables     流程变量（用于条件判断）
     * @return 下一个任务节点，如果是结束节点则返回null
     */
    public GraphNode getNextTaskNode(String graphData, String currentNodeId, Map<String, Object> variables) {
        ProcessGraph graph = graphParser.parse(graphData);
        return findNextTaskNode(graph, currentNodeId, variables);
    }

    /**
     * 检查流程是否到达结束节点
     *
     * @param graphData     流程图JSON数据
     * @param currentNodeId 当前节点ID
     * @param variables     流程变量
     * @return 是否到达结束
     */
    public boolean isProcessEnd(String graphData, String currentNodeId, Map<String, Object> variables) {
        ProcessGraph graph = graphParser.parse(graphData);
        List<GraphEdge> outgoing = graph.getOutgoingEdges(currentNodeId);

        for (GraphEdge edge : outgoing) {
            GraphNode targetNode = graph.getNode(edge.getTargetNodeId());
            if (targetNode != null && targetNode.isEndNode()) {
                return true;
            }
        }

        // 递归检查下一个节点
        GraphNode nextNode = findNextTaskNode(graph, currentNodeId, variables);
        return nextNode == null;
    }

    /**
     * 解析流程图获取所有任务节点
     *
     * @param graphData 流程图JSON数据
     * @return 任务节点列表
     */
    public List<GraphNode> getAllTaskNodes(String graphData) {
        ProcessGraph graph = graphParser.parse(graphData);
        return graph.getTaskNodes();
    }

    /**
     * 创建任务实体
     *
     * @param node            节点信息
     * @param nodeConfig      节点配置（可选）
     * @param processInstance 流程实例
     * @param definition      流程定义
     * @return 任务实体
     */
    public WfTask createTaskFromNode(GraphNode node, WfNodeConfig nodeConfig,
                                      WfProcessInstance processInstance, WfProcessDefinition definition) {
        WfTask task = new WfTask();
        task.setProcessInstanceId(processInstance.getId());
        task.setProcessDefinitionId(definition.getId());
        task.setNodeId(node.getId());
        task.setTaskName(node.getName() != null ? node.getName() : "审批任务");
        task.setTaskType("APPROVAL");
        task.setBusinessType(processInstance.getBusinessType());
        task.setBusinessId(processInstance.getBusinessId());
        task.setBusinessTitle(processInstance.getBusinessTitle());
        task.setTaskStatus("PENDING");
        task.setReceiveTime(LocalDateTime.now());
        task.setPriority(50);

        // 设置审批人（优先使用节点配置，其次使用节点属性）
        if (nodeConfig != null) {
            setAssigneeFromConfig(task, nodeConfig, processInstance);
        } else if (node.getAssigneeIds() != null) {
            setAssigneeFromNode(task, node, processInstance);
        }

        return task;
    }

    /**
     * 创建多个任务（用于并行审批）
     *
     * @param node            节点信息
     * @param nodeConfig      节点配置
     * @param processInstance 流程实例
     * @param definition      流程定义
     * @return 任务列表
     */
    public List<WfTask> createTasksFromNode(GraphNode node, WfNodeConfig nodeConfig,
                                             WfProcessInstance processInstance, WfProcessDefinition definition) {
        List<WfTask> tasks = new ArrayList<>();

        // 获取审批人列表
        List<Long> assigneeIds = new ArrayList<>();
        List<String> assigneeNames = new ArrayList<>();

        String assigneeType = nodeConfig != null ? nodeConfig.getAssigneeType() :
                (node.getAssigneeType() != null ? node.getAssigneeType() : "USER");
        String rawIds = nodeConfig != null ? nodeConfig.getAssigneeIds() : node.getAssigneeIds();

        if ("ROLE".equals(assigneeType) && StringUtils.hasText(rawIds)) {
            // 角色类型：解析角色key获取用户列表
            String[] roleKeys = rawIds.split(",");
            for (String roleKey : roleKeys) {
                SysRole role = sysRoleMapper.selectRoleByKey(roleKey.trim());
                if (role != null) {
                    List<SysUser> users = sysUserMapper.selectUsersByRoleId(role.getId());
                    for (SysUser user : users) {
                        if (!assigneeIds.contains(user.getId())) {
                            assigneeIds.add(user.getId());
                            assigneeNames.add(user.getRealname() != null ? user.getRealname() : user.getUsername());
                        }
                    }
                } else {
                    log.warn("未找到角色: {}", roleKey.trim());
                }
            }
        } else if ("INITIATOR".equals(assigneeType)) {
            assigneeIds.add(processInstance.getInitiatorId());
            assigneeNames.add(processInstance.getInitiatorName() != null ? processInstance.getInitiatorName() : "");
        } else if (StringUtils.hasText(rawIds)) {
            // 指定用户：支持用户ID或用户名
            String rawNames = nodeConfig != null ? nodeConfig.getAssigneeNames() : node.getAssigneeNames();
            String[] ids = rawIds.split(",");
            String[] names = rawNames != null ? rawNames.split(",") : new String[ids.length];

            for (int i = 0; i < ids.length; i++) {
                String idOrName = ids[i].trim();
                try {
                    assigneeIds.add(Long.parseLong(idOrName));
                    assigneeNames.add(i < names.length ? names[i].trim() : "");
                } catch (NumberFormatException e) {
                    // 非数字，尝试按用户名查找
                    SysUser user = sysUserMapper.selectUserByUsername(idOrName);
                    if (user != null) {
                        assigneeIds.add(user.getId());
                        assigneeNames.add(user.getRealname() != null ? user.getRealname() : user.getUsername());
                        log.info("审批人用户名解析成功: {} → userId={}", idOrName, user.getId());
                    } else {
                        log.warn("无效的审批人，未找到用户: {}", idOrName);
                    }
                }
            }
        }

        // 检查多实例类型
        String multiInstanceType = nodeConfig != null ? nodeConfig.getMultiInstanceType() : null;

        if ("PARALLEL".equals(multiInstanceType) && assigneeIds.size() > 1) {
            // 并行审批：为每个审批人创建一个任务
            for (int i = 0; i < assigneeIds.size(); i++) {
                WfTask task = new WfTask();
                task.setProcessInstanceId(processInstance.getId());
                task.setProcessDefinitionId(definition.getId());
                task.setNodeId(node.getId());
                task.setTaskName(node.getName() != null ? node.getName() : "审批任务");
                task.setTaskType("COUNTERSIGN"); // 会签
                task.setBusinessType(processInstance.getBusinessType());
                task.setBusinessId(processInstance.getBusinessId());
                task.setBusinessTitle(processInstance.getBusinessTitle());
                task.setTaskStatus("PENDING");
                task.setReceiveTime(LocalDateTime.now());
                task.setPriority(50);
                task.setAssigneeId(assigneeIds.get(i));
                task.setAssigneeName(i < assigneeNames.size() ? assigneeNames.get(i) : "");
                tasks.add(task);
            }
        } else {
            // 单人或顺序审批：只创建一个任务
            WfTask task = createTaskFromNode(node, nodeConfig, processInstance, definition);
            if (!assigneeIds.isEmpty()) {
                task.setAssigneeId(assigneeIds.get(0));
                task.setAssigneeName(!assigneeNames.isEmpty() ? assigneeNames.get(0) : "");
            }
            tasks.add(task);
        }

        return tasks;
    }

    private GraphNode findNextTaskNode(ProcessGraph graph, String currentNodeId, Map<String, Object> variables) {
        List<GraphEdge> outgoing = graph.getOutgoingEdges(currentNodeId);

        if (outgoing.isEmpty()) {
            return null;
        }

        // 选择符合条件的边
        GraphEdge selectedEdge = selectEdge(outgoing, variables);
        if (selectedEdge == null) {
            return null;
        }

        GraphNode targetNode = graph.getNode(selectedEdge.getTargetNodeId());
        if (targetNode == null) {
            return null;
        }

        // 如果是结束节点
        if (targetNode.isEndNode()) {
            return null;
        }

        // 如果是任务节点
        if (targetNode.isTaskNode()) {
            return targetNode;
        }

        // 如果是条件节点，继续查找
        if (targetNode.isConditionNode()) {
            return findNextTaskNode(graph, targetNode.getId(), variables);
        }

        // 其他情况，继续查找
        return findNextTaskNode(graph, targetNode.getId(), variables);
    }

    private GraphEdge selectEdge(List<GraphEdge> edges, Map<String, Object> variables) {
        if (edges.isEmpty()) {
            return null;
        }

        if (edges.size() == 1) {
            return edges.get(0);
        }

        // 多条边时，根据条件选择
        for (GraphEdge edge : edges) {
            if (evaluateCondition(edge.getConditionExpression(), variables)) {
                return edge;
            }
        }

        // 如果没有匹配的条件，返回第一条边（默认路径）
        return edges.get(0);
    }

    private boolean evaluateCondition(String expression, Map<String, Object> variables) {
        if (!StringUtils.hasText(expression)) {
            return true;
        }

        if (variables == null) {
            return true;
        }

        expression = expression.trim().toLowerCase();

        // 简单条件解析
        // 支持格式: ${approved == true}, ${amount > 1000}, approved, reject
        if (expression.equals("approved") || expression.equals("通过") || expression.equals("同意")) {
            Object approved = variables.get("approved");
            return Boolean.TRUE.equals(approved) || "true".equals(String.valueOf(approved));
        }

        if (expression.equals("rejected") || expression.equals("reject") || expression.equals("驳回") || expression.equals("不同意")) {
            Object approved = variables.get("approved");
            return Boolean.FALSE.equals(approved) || "false".equals(String.valueOf(approved));
        }

        // 处理 ${xxx} 格式
        if (expression.startsWith("${") && expression.endsWith("}")) {
            expression = expression.substring(2, expression.length() - 1).trim();
        }

        // 处理简单的比较表达式
        if (expression.contains("==")) {
            String[] parts = expression.split("==");
            if (parts.length == 2) {
                String varName = parts[0].trim();
                String expectedValue = parts[1].trim().replace("'", "").replace("\"", "");
                Object actualValue = variables.get(varName);
                return expectedValue.equalsIgnoreCase(String.valueOf(actualValue));
            }
        }

        // 处理 true/false
        if (expression.equals("true")) {
            return true;
        }
        if (expression.equals("false")) {
            return false;
        }

        // 默认返回true
        return true;
    }

    private void setAssigneeFromConfig(WfTask task, WfNodeConfig config, WfProcessInstance instance) {
        String assigneeType = config.getAssigneeType();

        if ("INITIATOR".equals(assigneeType)) {
            // 发起人
            task.setAssigneeId(instance.getInitiatorId());
            task.setAssigneeName(instance.getInitiatorName());
        } else if ("ROLE".equals(assigneeType) && StringUtils.hasText(config.getAssigneeIds())) {
            // 角色：根据角色key查找用户
            resolveRoleAssignee(task, config.getAssigneeIds().trim());
        } else if (StringUtils.hasText(config.getAssigneeIds())) {
            // 指定用户：支持用户ID或用户名
            resolveUserAssignee(task, config.getAssigneeIds(), config.getAssigneeNames());
        }
    }

    private void setAssigneeFromNode(WfTask task, GraphNode node, WfProcessInstance instance) {
        String assigneeType = node.getAssigneeType();

        if ("INITIATOR".equals(assigneeType)) {
            task.setAssigneeId(instance.getInitiatorId());
            task.setAssigneeName(instance.getInitiatorName());
        } else if ("ROLE".equals(assigneeType) && StringUtils.hasText(node.getAssigneeIds())) {
            resolveRoleAssignee(task, node.getAssigneeIds().trim());
        } else if (StringUtils.hasText(node.getAssigneeIds())) {
            // 指定用户：支持用户ID或用户名
            resolveUserAssignee(task, node.getAssigneeIds(), node.getAssigneeNames());
        }
    }

    /**
     * 解析指定用户并分配给任务（支持用户ID或用户名）
     */
    private void resolveUserAssignee(WfTask task, String rawIds, String rawNames) {
        String[] ids = rawIds.split(",");
        String[] names = rawNames != null ? rawNames.split(",") : new String[0];
        String idOrName = ids[0].trim();
        try {
            task.setAssigneeId(Long.parseLong(idOrName));
            task.setAssigneeName(names.length > 0 ? names[0].trim() : "");
        } catch (NumberFormatException e) {
            // 非数字，尝试按用户名查找
            SysUser user = sysUserMapper.selectUserByUsername(idOrName);
            if (user != null) {
                task.setAssigneeId(user.getId());
                task.setAssigneeName(user.getRealname() != null ? user.getRealname() : user.getUsername());
            } else {
                log.warn("无效的审批人，未找到用户: {}", idOrName);
            }
        }
    }

    /**
     * 根据角色key解析第一个匹配用户并分配给任务
     */
    private void resolveRoleAssignee(WfTask task, String roleKey) {
        SysRole role = sysRoleMapper.selectRoleByKey(roleKey);
        if (role == null) {
            log.warn("未找到角色: {}", roleKey);
            return;
        }
        List<SysUser> users = sysUserMapper.selectUsersByRoleId(role.getId());
        if (users != null && !users.isEmpty()) {
            SysUser firstUser = users.get(0);
            task.setAssigneeId(firstUser.getId());
            task.setAssigneeName(firstUser.getRealname() != null ? firstUser.getRealname() : firstUser.getUsername());
            log.info("角色[{}]解析到审批人: {} ({})", roleKey, firstUser.getRealname(), firstUser.getId());
        } else {
            log.warn("角色[{}]下没有用户", roleKey);
        }
    }
}
