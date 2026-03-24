package com.mallmanagesystem.workflow.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.mallmanagesystem.common.BusinessException;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.workflow.dto.NodeConfigDTO;
import com.mallmanagesystem.workflow.dto.ProcessDefinitionDTO;
import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.mallmanagesystem.workflow.engine.GraphParser;
import com.mallmanagesystem.workflow.entity.WfNodeConfig;
import com.mallmanagesystem.workflow.entity.WfProcessDefinition;
import com.mallmanagesystem.workflow.mapper.WfNodeConfigMapper;
import com.mallmanagesystem.workflow.mapper.WfProcessDefinitionMapper;
import com.mallmanagesystem.workflow.service.IWfProcessDefinitionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import javax.annotation.PostConstruct;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 流程定义Service实现类（轻量级引擎）
 *
 * @author system
 * @version 1.0.0
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class WfProcessDefinitionServiceImpl extends ServiceImpl<WfProcessDefinitionMapper, WfProcessDefinition>
        implements IWfProcessDefinitionService {

    private final WfProcessDefinitionMapper processDefinitionMapper;
    private final WfNodeConfigMapper nodeConfigMapper;
    private final GraphParser graphParser;
    private final com.mallmanagesystem.workflow.mapper.WfBusinessProcessMapper businessProcessMapper;
    private final com.mallmanagesystem.workflow.mapper.WfProcessInstanceMapper processInstanceMapper;

    /**
     * 启动时回填节点属性：将 graphData 中的节点 properties 同步到 wf_node_config 表。
     * 解决历史数据中 node_properties 为 NULL 导致通知不发送的问题。
     */
    @PostConstruct
    public void backfillNodePropertiesFromGraphData() {
        try {
            LambdaQueryWrapper<WfProcessDefinition> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(WfProcessDefinition::getDeployed, 1)
                   .isNotNull(WfProcessDefinition::getGraphData)
                   .ne(WfProcessDefinition::getGraphData, "");
            List<WfProcessDefinition> deployedDefs = this.list(wrapper);
            int count = 0;
            for (WfProcessDefinition def : deployedDefs) {
                try {
                    syncNodePropertiesFromGraph(def.getId(), def.getGraphData());
                    count++;
                } catch (Exception e) {
                    log.warn("回填节点属性失败: processDefinitionId={}, error={}", def.getId(), e.getMessage());
                }
            }
            if (count > 0) {
                log.info("启动回填节点属性完成，共处理 {} 个流程定义", count);
            }
        } catch (Exception e) {
            log.warn("启动回填节点属性失败: {}", e.getMessage());
        }
    }

    /**
     * 启动时检查已部署的流程定义是否缺少 wf_business_process 绑定，自动补充；
     * 同时修复已有绑定但缺少 callbackClass 的记录。
     */
    @PostConstruct
    public void repairMissingBusinessProcessBindings() {
        try {
            LambdaQueryWrapper<WfProcessDefinition> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(WfProcessDefinition::getDeployed, 1)
                   .eq(WfProcessDefinition::getStatus, 1)
                   .isNotNull(WfProcessDefinition::getBusinessType)
                   .ne(WfProcessDefinition::getBusinessType, "");
            List<WfProcessDefinition> deployedDefs = this.list(wrapper);
            for (WfProcessDefinition def : deployedDefs) {
                List<com.mallmanagesystem.workflow.entity.WfBusinessProcess> bindings =
                        businessProcessMapper.selectActiveByBusinessType(def.getBusinessType());
                if (bindings == null || bindings.isEmpty()) {
                    syncBusinessProcessBinding(def);
                } else {
                    // 修复已有绑定但缺少 callbackClass 的记录
                    com.mallmanagesystem.workflow.entity.WfBusinessProcess bp = bindings.get(0);
                    if (bp.getCallbackClass() == null && def.getBusinessType().contains("_")) {
                        String parentType = def.getBusinessType().substring(0, def.getBusinessType().lastIndexOf("_"));
                        List<com.mallmanagesystem.workflow.entity.WfBusinessProcess> parentBindings =
                                businessProcessMapper.selectActiveByBusinessType(parentType);
                        if (parentBindings != null && !parentBindings.isEmpty()
                                && parentBindings.get(0).getCallbackClass() != null) {
                            bp.setCallbackClass(parentBindings.get(0).getCallbackClass());
                            businessProcessMapper.updateById(bp);
                            log.info("修复业务流程绑定callbackClass: businessType={}, callbackClass={}",
                                    def.getBusinessType(), bp.getCallbackClass());
                        }
                    }
                }
            }
        } catch (Exception e) {
            log.warn("启动修复业务流程绑定失败: {}", e.getMessage());
        }
    }

    @Override
    public PageResult<WfProcessDefinition> getProcessDefinitionPage(Integer page, Integer size,
                                                                     String keyword, String businessType) {
        try {
            LambdaQueryWrapper<WfProcessDefinition> queryWrapper = new LambdaQueryWrapper<>();
            // 注意: @TableLogic 会自动添加 deleted = 0 条件，无需手动添加

            if (StringUtils.hasText(keyword)) {
                queryWrapper.and(wrapper -> wrapper
                        .like(WfProcessDefinition::getProcessName, keyword)
                        .or()
                        .like(WfProcessDefinition::getProcessKey, keyword)
                );
            }

            if (StringUtils.hasText(businessType)) {
                queryWrapper.eq(WfProcessDefinition::getBusinessType, businessType);
            }

            queryWrapper.orderByAsc(WfProcessDefinition::getSortOrder)
                    .orderByDesc(WfProcessDefinition::getCreateTime);

            IPage<WfProcessDefinition> pageInfo = new Page<>(page, size);
            pageInfo = this.page(pageInfo, queryWrapper);

            return PageResult.of(pageInfo);
        } catch (Exception e) {
            log.error("分页查询流程定义列表失败", e);
            throw BusinessException.systemError("查询流程定义列表失败");
        }
    }

    @Override
    public List<WfProcessDefinition> getAllActiveDefinitions() {
        try {
            LambdaQueryWrapper<WfProcessDefinition> queryWrapper = new LambdaQueryWrapper<>();
            // @TableLogic 会自动添加 deleted = 0 条件
            queryWrapper.eq(WfProcessDefinition::getStatus, 1)
                    .orderByAsc(WfProcessDefinition::getSortOrder)
                    .orderByDesc(WfProcessDefinition::getCreateTime);

            return this.list(queryWrapper);
        } catch (Exception e) {
            log.error("获取所有启用的流程定义列表失败", e);
            throw BusinessException.systemError("获取流程定义列表失败");
        }
    }

    @Override
    public WfProcessDefinition getProcessDefinitionById(Long id) {
        try {
            if (id == null) {
                throw BusinessException.badRequest("流程定义ID不能为空");
            }

            // @TableLogic 会自动过滤已删除的记录
            WfProcessDefinition definition = this.getById(id);
            if (definition == null) {
                throw BusinessException.notFound("流程定义不存在");
            }

            return definition;
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("根据ID获取流程定义详情失败, id: {}", id, e);
            throw BusinessException.systemError("获取流程定义详情失败");
        }
    }

    @Override
    public WfProcessDefinition getLatestByProcessKey(String processKey) {
        try {
            if (!StringUtils.hasText(processKey)) {
                throw BusinessException.badRequest("流程标识不能为空");
            }
            return processDefinitionMapper.selectLatestByProcessKey(processKey);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("根据流程标识获取最新版本的流程定义失败, processKey: {}", processKey, e);
            throw BusinessException.systemError("获取流程定义失败");
        }
    }

    @Override
    public List<WfProcessDefinition> getByBusinessType(String businessType) {
        try {
            return processDefinitionMapper.selectByBusinessType(businessType);
        } catch (Exception e) {
            log.error("根据业务类型获取流程定义列表失败, businessType: {}", businessType, e);
            throw BusinessException.systemError("获取流程定义列表失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createProcessDefinition(ProcessDefinitionDTO dto) {
        try {
            if (dto == null) {
                throw BusinessException.badRequest("流程定义信息不能为空");
            }

            if (!StringUtils.hasText(dto.getProcessKey())) {
                throw BusinessException.badRequest("流程标识不能为空");
            }
            if (!StringUtils.hasText(dto.getProcessName())) {
                throw BusinessException.badRequest("流程名称不能为空");
            }

            // 检查流程标识是否已存在
            if (checkProcessKeyExists(dto.getProcessKey(), null)) {
                throw BusinessException.badRequest("流程标识已存在");
            }

            // 创建流程定义
            WfProcessDefinition definition = new WfProcessDefinition();
            definition.setProcessKey(dto.getProcessKey());
            definition.setProcessName(dto.getProcessName());
            definition.setProcessVersion(1);
            definition.setCategory(dto.getCategory());
            definition.setDescription(dto.getDescription());
            definition.setGraphData(dto.getGraphData());
            definition.setBusinessType(dto.getBusinessType());
            definition.setFormConfig(dto.getFormConfig());
            definition.setStatus(0); // 新建时未启用
            definition.setDeployed(0); // 未发布
            definition.setSortOrder(0);
            definition.setRemark(dto.getRemark());

            this.save(definition);

            // 保存节点配置
            if (dto.getNodeConfigs() != null && !dto.getNodeConfigs().isEmpty()) {
                saveNodeConfigs(definition.getId(), dto.getNodeConfigs());
            }

            return definition.getId();
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("创建流程定义失败", e);
            throw BusinessException.systemError("创建流程定义失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean updateProcessDefinition(ProcessDefinitionDTO dto) {
        try {
            if (dto == null || dto.getId() == null) {
                throw BusinessException.badRequest("流程定义ID不能为空");
            }

            WfProcessDefinition existingDefinition = getProcessDefinitionById(dto.getId());
            if (existingDefinition == null) {
                throw BusinessException.notFound("流程定义不存在");
            }

            // 如果已发布，不允许修改流程图
            if (existingDefinition.getDeployed() == 1) {
                // 只能修改名称、描述等非关键信息
                existingDefinition.setProcessName(dto.getProcessName());
                existingDefinition.setCategory(dto.getCategory());
                existingDefinition.setDescription(dto.getDescription());
                existingDefinition.setFormConfig(dto.getFormConfig());
                existingDefinition.setRemark(dto.getRemark());
            } else {
                existingDefinition.setProcessName(dto.getProcessName());
                existingDefinition.setCategory(dto.getCategory());
                existingDefinition.setDescription(dto.getDescription());
                existingDefinition.setGraphData(dto.getGraphData());
                existingDefinition.setBusinessType(dto.getBusinessType());
                existingDefinition.setFormConfig(dto.getFormConfig());
                existingDefinition.setRemark(dto.getRemark());

                // 更新节点配置
                if (dto.getNodeConfigs() != null) {
                    nodeConfigMapper.deleteByProcessDefinitionId(dto.getId());
                    saveNodeConfigs(dto.getId(), dto.getNodeConfigs());
                }
            }

            return this.updateById(existingDefinition);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("更新流程定义失败", e);
            throw BusinessException.systemError("更新流程定义失败");
        }
    }

    private void saveNodeConfigs(Long processDefinitionId, List<NodeConfigDTO> nodeConfigs) {
        for (NodeConfigDTO nodeConfigDTO : nodeConfigs) {
            WfNodeConfig nodeConfig = new WfNodeConfig();
            nodeConfig.setProcessDefinitionId(processDefinitionId);
            nodeConfig.setNodeId(nodeConfigDTO.getNodeId());
            nodeConfig.setNodeName(nodeConfigDTO.getNodeName());
            nodeConfig.setNodeType(nodeConfigDTO.getNodeType());
            nodeConfig.setAssigneeType(nodeConfigDTO.getAssigneeType());
            nodeConfig.setAssigneeIds(nodeConfigDTO.getAssigneeIds());
            nodeConfig.setAssigneeNames(nodeConfigDTO.getAssigneeNames());
            nodeConfig.setMultiInstanceType(nodeConfigDTO.getMultiInstanceType());
            nodeConfig.setPassRatio(nodeConfigDTO.getPassRatio());
            nodeConfig.setTimeoutHours(nodeConfigDTO.getTimeoutHours());
            nodeConfig.setTimeoutAction(nodeConfigDTO.getTimeoutAction());
            nodeConfig.setNodeProperties(nodeConfigDTO.getNodeProperties());
            nodeConfig.setStatus(1);
            nodeConfigMapper.insert(nodeConfig);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deleteProcessDefinition(Long id) {
        try {
            if (id == null) {
                throw BusinessException.badRequest("流程定义ID不能为空");
            }

            WfProcessDefinition definition = getProcessDefinitionById(id);
            if (definition == null) {
                throw BusinessException.notFound("流程定义不存在");
            }

            // 已发布的流程不允许删除
            if (definition.getDeployed() != null && definition.getDeployed() == 1) {
                throw BusinessException.badRequest("已发布的流程不允许删除，请先停用");
            }

            // 删除关联的节点配置
            nodeConfigMapper.deleteByProcessDefinitionId(id);

            // 使用 MyBatis-Plus 的逻辑删除（@TableLogic 会自动处理）
            return this.removeById(id);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("删除流程定义失败, id: {}", id, e);
            throw BusinessException.systemError("删除流程定义失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deployProcessDefinition(Long id) {
        try {
            if (id == null) {
                throw BusinessException.badRequest("流程定义ID不能为空");
            }

            WfProcessDefinition definition = getProcessDefinitionById(id);
            if (definition == null) {
                throw BusinessException.notFound("流程定义不存在");
            }

            if (!StringUtils.hasText(definition.getGraphData())) {
                throw BusinessException.badRequest("流程图数据不能为空");
            }

            // 验证流程图数据是否有效
            try {
                GraphParser.ProcessGraph graph = graphParser.parse(definition.getGraphData());
                if (graph.getStartNode() == null) {
                    throw BusinessException.badRequest("流程图缺少开始节点");
                }
                if (graph.getEndNodes().isEmpty()) {
                    throw BusinessException.badRequest("流程图缺少结束节点");
                }
            } catch (Exception e) {
                throw BusinessException.badRequest("流程图数据无效: " + e.getMessage());
            }

            // 更新发布状态
            definition.setDeployed(1);
            definition.setDeployTime(LocalDateTime.now());
            definition.setStatus(1); // 发布后自动启用

            boolean updated = this.updateById(definition);

            // 自动同步 wf_business_process 绑定记录
            if (updated && StringUtils.hasText(definition.getBusinessType())) {
                syncBusinessProcessBinding(definition);
            }

            return updated;
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("发布流程定义失败, id: {}", id, e);
            throw BusinessException.systemError("发布流程定义失败: " + e.getMessage());
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean undeployProcessDefinition(Long id) {
        try {
            if (id == null) {
                throw BusinessException.badRequest("流程定义ID不能为空");
            }

            WfProcessDefinition definition = getProcessDefinitionById(id);
            if (definition == null) {
                throw BusinessException.notFound("流程定义不存在");
            }

            if (definition.getDeployed() != 1) {
                throw BusinessException.badRequest("该流程定义未发布，无需取消发布");
            }

            // 检查是否有运行中的实例
            int runningCount = processInstanceMapper.countRunningByProcessDefinitionId(id);
            if (runningCount > 0) {
                throw BusinessException.badRequest("该流程存在 " + runningCount + " 个运行中的实例，无法取消发布，请先结束所有流程实例");
            }

            // 取消发布：deployed=0, status=0
            definition.setDeployed(0);
            definition.setDeployTime(null);
            definition.setStatus(0);

            return this.updateById(definition);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("取消发布流程定义失败, id: {}", id, e);
            throw BusinessException.systemError("取消发布流程定义失败: " + e.getMessage());
        }
    }

    /**
     * 部署时自动同步 wf_business_process 绑定记录：
     * 如果该业务类型已有绑定记录则更新，否则新建。
     */
    private void syncBusinessProcessBinding(WfProcessDefinition definition) {
        try {
            String businessType = definition.getBusinessType();
            List<com.mallmanagesystem.workflow.entity.WfBusinessProcess> existing =
                    businessProcessMapper.selectActiveByBusinessType(businessType);

            if (existing != null && !existing.isEmpty()) {
                // 已有绑定记录，更新第一条的流程定义指向
                com.mallmanagesystem.workflow.entity.WfBusinessProcess bp = existing.get(0);
                bp.setProcessDefinitionId(definition.getId());
                bp.setProcessKey(definition.getProcessKey());
                bp.setProcessName(definition.getProcessName());
                businessProcessMapper.updateById(bp);
                log.info("更新业务流程绑定: businessType={}, processKey={}", businessType, definition.getProcessKey());
            } else {
                // 新建绑定记录，尝试从父级业务类型继承 callbackClass
                String callbackClass = null;
                if (businessType.contains("_")) {
                    String parentType = businessType.substring(0, businessType.lastIndexOf("_"));
                    List<com.mallmanagesystem.workflow.entity.WfBusinessProcess> parentBindings =
                            businessProcessMapper.selectActiveByBusinessType(parentType);
                    if (parentBindings != null && !parentBindings.isEmpty()) {
                        callbackClass = parentBindings.get(0).getCallbackClass();
                    }
                }

                com.mallmanagesystem.workflow.entity.WfBusinessProcess bp =
                        new com.mallmanagesystem.workflow.entity.WfBusinessProcess();
                bp.setBusinessType(businessType);
                bp.setBusinessTypeName(definition.getProcessName());
                bp.setProcessDefinitionId(definition.getId());
                bp.setProcessKey(definition.getProcessKey());
                bp.setProcessName(definition.getProcessName());
                bp.setTriggerEvent("SUBMIT");
                bp.setAutoStart(0);
                bp.setCallbackClass(callbackClass);
                bp.setStatus(1);
                bp.setSortOrder(0);
                businessProcessMapper.insert(bp);
                log.info("新建业务流程绑定: businessType={}, processKey={}, callbackClass={}",
                        businessType, definition.getProcessKey(), callbackClass);
            }
        } catch (Exception e) {
            // 绑定同步失败不影响部署本身
            log.warn("同步业务流程绑定失败, businessType={}, error={}", definition.getBusinessType(), e.getMessage());
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean updateProcessDefinitionStatus(Long id, Integer status) {
        try {
            if (id == null) {
                throw BusinessException.badRequest("流程定义ID不能为空");
            }
            if (status == null || (status != 0 && status != 1)) {
                throw BusinessException.badRequest("状态值无效");
            }

            WfProcessDefinition definition = getProcessDefinitionById(id);
            if (definition == null) {
                throw BusinessException.notFound("流程定义不存在");
            }

            // 如果要启用，必须先发布
            if (status == 1 && definition.getDeployed() != 1) {
                throw BusinessException.badRequest("流程定义未发布，不能启用");
            }

            definition.setStatus(status);
            return this.updateById(definition);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("更新流程定义状态失败, id: {}, status: {}", id, status, e);
            throw BusinessException.systemError("更新流程定义状态失败");
        }
    }

    @Override
    public boolean checkProcessKeyExists(String processKey, Long excludeId) {
        try {
            if (!StringUtils.hasText(processKey)) {
                return false;
            }
            int count = processDefinitionMapper.checkProcessKeyExists(processKey, excludeId);
            return count > 0;
        } catch (Exception e) {
            log.error("检查流程标识是否存在失败, processKey: {}, excludeId: {}", processKey, excludeId, e);
            return false;
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean updateGraphData(Long id, String graphData) {
        try {
            if (id == null) {
                throw BusinessException.badRequest("流程定义ID不能为空");
            }

            WfProcessDefinition definition = getProcessDefinitionById(id);
            if (definition == null) {
                throw BusinessException.notFound("流程定义不存在");
            }

            // 如果已发布，不允许修改流程图
            if (definition.getDeployed() == 1) {
                throw BusinessException.badRequest("流程已发布，不允许修改流程图");
            }

            definition.setGraphData(graphData);
            boolean updated = this.updateById(definition);

            // 同步提取节点属性并更新到 wf_node_config 表
            if (updated && StringUtils.hasText(graphData)) {
                syncNodePropertiesFromGraph(id, graphData);
            }

            return updated;
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("更新流程图数据失败, id: {}", id, e);
            throw BusinessException.systemError("更新流程图数据失败");
        }
    }

    /**
     * 从图JSON中提取节点属性并同步到 wf_node_config 表
     */
    private void syncNodePropertiesFromGraph(Long processDefinitionId, String graphData) {
        try {
            JSONObject json = JSON.parseObject(graphData);
            JSONArray nodes = json.getJSONArray("nodes");
            if (nodes == null || nodes.isEmpty()) {
                return;
            }

            for (int i = 0; i < nodes.size(); i++) {
                JSONObject node = nodes.getJSONObject(i);
                String nodeId = node.getString("id");
                if (nodeId == null || nodeId.isEmpty()) {
                    continue;
                }

                // 获取节点属性
                JSONObject properties = node.getJSONObject("properties");
                if (properties == null || properties.isEmpty()) {
                    continue;
                }

                // 转换为 node_properties JSON 字符串
                // 筛选出节点配置相关的属性
                JSONObject nodeProperties = new JSONObject();
                nodeProperties.put("notificationEnabled", properties.getBoolean("notificationEnabled"));
                nodeProperties.put("notifyAssignee", properties.getBoolean("notifyAssignee"));
                nodeProperties.put("templateKey", properties.getString("notificationTemplateKey"));
                nodeProperties.put("notifyOthers", properties.getJSONArray("notifyOthers"));
                nodeProperties.put("notificationChannels", properties.getJSONArray("notificationChannels"));
                // 也保留其他审批相关属性
                nodeProperties.put("name", properties.getString("name"));
                nodeProperties.put("assigneeType", properties.getString("assigneeType"));
                nodeProperties.put("assigneeIds", properties.getString("assigneeIds"));
                nodeProperties.put("multiInstanceType", properties.getString("multiInstanceType"));
                nodeProperties.put("passRatio", properties.getInteger("passRatio"));
                nodeProperties.put("timeout", properties.getInteger("timeout"));
                nodeProperties.put("rejectStrategy", properties.getString("rejectStrategy"));
                nodeProperties.put("allowTransfer", properties.getBoolean("allowTransfer"));
                nodeProperties.put("allowDelegate", properties.getBoolean("allowDelegate"));
                nodeProperties.put("condition", properties.getString("condition"));
                nodeProperties.put("priority", properties.getInteger("priority"));

                String nodePropertiesJson = nodeProperties.toJSONString();

                // 更新 wf_node_config 表
                WfNodeConfig existingConfig = nodeConfigMapper.selectByDefinitionAndNodeId(processDefinitionId, nodeId);
                if (existingConfig != null) {
                    // 更新现有记录
                    LambdaUpdateWrapper<WfNodeConfig> updateWrapper = new LambdaUpdateWrapper<>();
                    updateWrapper.eq(WfNodeConfig::getId, existingConfig.getId())
                            .set(WfNodeConfig::getNodeProperties, nodePropertiesJson);
                    // 同时更新节点名称（如果有）
                    String nodeName = properties.getString("name");
                    if (StringUtils.hasText(nodeName)) {
                        updateWrapper.set(WfNodeConfig::getNodeName, nodeName);
                    }
                    String assigneeType = properties.getString("assigneeType");
                    if (StringUtils.hasText(assigneeType)) {
                        updateWrapper.set(WfNodeConfig::getAssigneeType, assigneeType);
                    }
                    String assigneeIds = properties.getString("assigneeIds");
                    if (StringUtils.hasText(assigneeIds)) {
                        updateWrapper.set(WfNodeConfig::getAssigneeIds, assigneeIds);
                    }
                    nodeConfigMapper.update(null, updateWrapper);
                    log.debug("同步节点属性: processDefinitionId={}, nodeId={}", processDefinitionId, nodeId);
                } else {
                    // 新建节点配置记录
                    WfNodeConfig newConfig = new WfNodeConfig();
                    newConfig.setProcessDefinitionId(processDefinitionId);
                    newConfig.setNodeId(nodeId);
                    newConfig.setNodeName(properties.getString("name"));
                    newConfig.setNodeType(properties.getString("nodeType"));
                    newConfig.setAssigneeType(properties.getString("assigneeType"));
                    newConfig.setAssigneeIds(properties.getString("assigneeIds"));
                    newConfig.setNodeProperties(nodePropertiesJson);
                    newConfig.setStatus(1);
                    nodeConfigMapper.insert(newConfig);
                    log.debug("新建节点配置: processDefinitionId={}, nodeId={}", processDefinitionId, nodeId);
                }
            }
            log.info("节点属性同步完成: processDefinitionId={}", processDefinitionId);
        } catch (Exception e) {
            log.error("同步节点属性失败: processDefinitionId={}, error={}", processDefinitionId, e.getMessage(), e);
            // 不影响主流程，仅记录日志
        }
    }
}
