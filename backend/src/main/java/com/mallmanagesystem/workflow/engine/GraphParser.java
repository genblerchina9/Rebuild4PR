package com.mallmanagesystem.workflow.engine;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.*;

/**
 * LogicFlow流程图解析器
 * 解析LogicFlow JSON格式的流程图数据
 *
 * @author system
 * @version 1.0.0
 */
@Slf4j
@Component
public class GraphParser {

    /**
     * 节点类型常量
     */
    public static final String NODE_TYPE_START = "start";
    public static final String NODE_TYPE_END = "end";
    public static final String NODE_TYPE_TASK = "task";
    public static final String NODE_TYPE_APPROVAL = "approval";
    public static final String NODE_TYPE_CONDITION = "condition";
    public static final String NODE_TYPE_GATEWAY = "gateway";

    /**
     * 解析流程图数据
     *
     * @param graphData LogicFlow JSON字符串
     * @return 解析后的流程图对象
     */
    public ProcessGraph parse(String graphData) {
        if (!StringUtils.hasText(graphData)) {
            throw new IllegalArgumentException("流程图数据不能为空");
        }

        try {
            JSONObject json = JSON.parseObject(graphData);
            ProcessGraph graph = new ProcessGraph();

            // 解析节点
            JSONArray nodes = json.getJSONArray("nodes");
            if (nodes != null) {
                for (int i = 0; i < nodes.size(); i++) {
                    JSONObject nodeJson = nodes.getJSONObject(i);
                    GraphNode node = parseNode(nodeJson);
                    graph.addNode(node);
                }
            }

            // 解析边（连线）
            JSONArray edges = json.getJSONArray("edges");
            if (edges != null) {
                for (int i = 0; i < edges.size(); i++) {
                    JSONObject edgeJson = edges.getJSONObject(i);
                    GraphEdge edge = parseEdge(edgeJson);
                    graph.addEdge(edge);
                }
            }

            return graph;
        } catch (Exception e) {
            log.error("解析流程图数据失败", e);
            throw new RuntimeException("解析流程图数据失败: " + e.getMessage());
        }
    }

    private GraphNode parseNode(JSONObject nodeJson) {
        GraphNode node = new GraphNode();
        node.setId(nodeJson.getString("id"));
        node.setType(normalizeNodeType(nodeJson.getString("type")));
        node.setX(nodeJson.getDouble("x"));
        node.setY(nodeJson.getDouble("y"));

        // 解析节点文本
        Object textObj = nodeJson.get("text");
        if (textObj instanceof String) {
            node.setName((String) textObj);
        } else if (textObj instanceof JSONObject) {
            node.setName(((JSONObject) textObj).getString("value"));
        }

        // 解析节点属性
        JSONObject properties = nodeJson.getJSONObject("properties");
        if (properties != null) {
            node.setProperties(properties.getInnerMap());
            // 从properties中获取更详细的名称
            if (properties.containsKey("name")) {
                node.setName(properties.getString("name"));
            }
            // 获取审批人配置
            if (properties.containsKey("assigneeType")) {
                node.setAssigneeType(properties.getString("assigneeType"));
            }
            if (properties.containsKey("assigneeIds")) {
                node.setAssigneeIds(properties.getString("assigneeIds"));
            }
            if (properties.containsKey("assigneeNames")) {
                node.setAssigneeNames(properties.getString("assigneeNames"));
            }
        }

        return node;
    }

    private GraphEdge parseEdge(JSONObject edgeJson) {
        GraphEdge edge = new GraphEdge();
        edge.setId(edgeJson.getString("id"));
        edge.setSourceNodeId(edgeJson.getString("sourceNodeId"));
        edge.setTargetNodeId(edgeJson.getString("targetNodeId"));
        edge.setType(edgeJson.getString("type"));

        // 解析边的文本（条件）
        Object textObj = edgeJson.get("text");
        if (textObj instanceof String) {
            edge.setConditionExpression((String) textObj);
        } else if (textObj instanceof JSONObject) {
            edge.setConditionExpression(((JSONObject) textObj).getString("value"));
        }

        // 解析边的属性
        JSONObject properties = edgeJson.getJSONObject("properties");
        if (properties != null) {
            edge.setProperties(properties.getInnerMap());
            if (properties.containsKey("conditionExpression")) {
                edge.setConditionExpression(properties.getString("conditionExpression"));
            }
        }

        return edge;
    }

    private String normalizeNodeType(String type) {
        if (type == null) {
            return NODE_TYPE_TASK;
        }
        type = type.toLowerCase();
        // 处理LogicFlow的各种节点类型命名
        if (type.contains("start") || type.equals("circle")) {
            return NODE_TYPE_START;
        }
        if (type.contains("end")) {
            return NODE_TYPE_END;
        }
        if (type.contains("approval") || type.contains("audit") || type.contains("task") || type.equals("rect")) {
            return NODE_TYPE_TASK;
        }
        if (type.contains("condition") || type.contains("gateway") || type.equals("diamond") || type.equals("polygon")) {
            return NODE_TYPE_CONDITION;
        }
        return type;
    }

    /**
     * 流程图数据结构
     */
    @Data
    public static class ProcessGraph {
        private Map<String, GraphNode> nodes = new HashMap<>();
        private List<GraphEdge> edges = new ArrayList<>();
        private Map<String, List<GraphEdge>> outgoingEdges = new HashMap<>();
        private Map<String, List<GraphEdge>> incomingEdges = new HashMap<>();

        public void addNode(GraphNode node) {
            nodes.put(node.getId(), node);
        }

        public void addEdge(GraphEdge edge) {
            edges.add(edge);
            outgoingEdges.computeIfAbsent(edge.getSourceNodeId(), k -> new ArrayList<>()).add(edge);
            incomingEdges.computeIfAbsent(edge.getTargetNodeId(), k -> new ArrayList<>()).add(edge);
        }

        public GraphNode getNode(String id) {
            return nodes.get(id);
        }

        public GraphNode getStartNode() {
            for (GraphNode node : nodes.values()) {
                if (NODE_TYPE_START.equals(node.getType())) {
                    return node;
                }
            }
            return null;
        }

        public List<GraphNode> getEndNodes() {
            List<GraphNode> endNodes = new ArrayList<>();
            for (GraphNode node : nodes.values()) {
                if (NODE_TYPE_END.equals(node.getType())) {
                    endNodes.add(node);
                }
            }
            return endNodes;
        }

        public List<GraphEdge> getOutgoingEdges(String nodeId) {
            return outgoingEdges.getOrDefault(nodeId, Collections.emptyList());
        }

        public List<GraphEdge> getIncomingEdges(String nodeId) {
            return incomingEdges.getOrDefault(nodeId, Collections.emptyList());
        }

        public List<GraphNode> getNextNodes(String nodeId) {
            List<GraphNode> nextNodes = new ArrayList<>();
            List<GraphEdge> outgoing = getOutgoingEdges(nodeId);
            for (GraphEdge edge : outgoing) {
                GraphNode targetNode = nodes.get(edge.getTargetNodeId());
                if (targetNode != null) {
                    nextNodes.add(targetNode);
                }
            }
            return nextNodes;
        }

        public List<GraphNode> getTaskNodes() {
            List<GraphNode> taskNodes = new ArrayList<>();
            for (GraphNode node : nodes.values()) {
                if (NODE_TYPE_TASK.equals(node.getType()) || NODE_TYPE_APPROVAL.equals(node.getType())) {
                    taskNodes.add(node);
                }
            }
            // 按位置排序（从左到右，从上到下）
            taskNodes.sort((a, b) -> {
                if (Math.abs(a.getY() - b.getY()) < 50) {
                    return Double.compare(a.getX(), b.getX());
                }
                return Double.compare(a.getY(), b.getY());
            });
            return taskNodes;
        }
    }

    /**
     * 流程图节点
     */
    @Data
    public static class GraphNode {
        private String id;
        private String type;
        private String name;
        private Double x;
        private Double y;
        private String assigneeType;
        private String assigneeIds;
        private String assigneeNames;
        private Map<String, Object> properties;

        public boolean isStartNode() {
            return NODE_TYPE_START.equals(type);
        }

        public boolean isEndNode() {
            return NODE_TYPE_END.equals(type);
        }

        public boolean isTaskNode() {
            return NODE_TYPE_TASK.equals(type) || NODE_TYPE_APPROVAL.equals(type);
        }

        public boolean isConditionNode() {
            return NODE_TYPE_CONDITION.equals(type) || NODE_TYPE_GATEWAY.equals(type);
        }
    }

    /**
     * 流程图边
     */
    @Data
    public static class GraphEdge {
        private String id;
        private String type;
        private String sourceNodeId;
        private String targetNodeId;
        private String conditionExpression;
        private Map<String, Object> properties;
    }
}
