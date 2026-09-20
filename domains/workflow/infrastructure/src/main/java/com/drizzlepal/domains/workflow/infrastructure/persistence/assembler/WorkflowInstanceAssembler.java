package com.drizzlepal.domains.workflow.infrastructure.persistence.assembler;

import com.drizzlepal.domains.workflow.domain.model.aggregate.WorkflowInstance;
import com.drizzlepal.domains.workflow.domain.model.enums.WorkflowInstanceStatus;
import com.drizzlepal.domains.workflow.domain.model.enums.WorkflowTriggerSource;
import com.drizzlepal.domains.workflow.domain.model.valueobject.WorkflowNodeExecution;
import com.drizzlepal.domains.workflow.domain.model.valueobject.WorkflowEvent;
import com.drizzlepal.domains.workflow.domain.model.WorkflowGraph;
import com.drizzlepal.domains.workflow.domain.model.WorkflowNodeSpec;
import com.drizzlepal.domains.workflow.domain.model.WorkflowEdgeSpec;
import com.drizzlepal.domains.workflow.infrastructure.persistence.dataobject.WorkflowInstanceDO;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 工作流实例组装器（DO <-> 领域模型转换）。 新模型：无 LOOP 容器节点，环通过边的 loopControl 表达。
 */
public class WorkflowInstanceAssembler {

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    /**
     * DO -> 领域聚合
     */
    public static WorkflowInstance toDomain(WorkflowInstanceDO doObj) {
        if (doObj == null) {
            return null;
        }

        // 反序列化图
        WorkflowGraph graph = parseGraph(doObj.getGraphJson());

        // 反序列化节点执行
        Map<String, WorkflowNodeExecution> nodeExecutions = parseNodes(doObj.getNodesJson());

        // 构建实例（使用反射或包私有构造器）
        WorkflowInstance instance = new WorkflowInstance();
        instance.setId(doObj.getId());
        instance.setWorkflowDefinitionId(doObj.getWorkflowDefinitionId());
        instance.setCode(doObj.getCode());
        instance.setName(doObj.getName());
        instance.setTriggerSource(
                doObj.getTriggerSource() == null ? null : WorkflowTriggerSource.valueOf(doObj.getTriggerSource()));
        instance.setOperatorId(doObj.getOperatorId());
        instance.setStatus(WorkflowInstanceStatus.valueOf(doObj.getStatus()));
        instance.setVersion(doObj.getVersion() == null ? 0 : doObj.getVersion());
        instance.setStartedAt(doObj.getStartedAt());
        instance.setFinishedAt(doObj.getFinishedAt());

        // 反序列化入参/变量/事件
        instance.setInput(parseMapJson(doObj.getInputJson()));
        instance.setVariables(parseMapJson(doObj.getVariablesJson()));
        instance.setEvents(parseEventsJson(doObj.getEventsJson()));

        // 通过反射设置私有字段
        setField(instance, "graph", graph);
        setField(instance, "nodeExecutions", new LinkedHashMap<>(nodeExecutions));

        return instance;
    }

    /**
     * 领域聚合 -> DO
     */
    public static WorkflowInstanceDO toDO(WorkflowInstance instance) {
        WorkflowInstanceDO doObj = new WorkflowInstanceDO();
        doObj.setId(instance.getId());
        doObj.setWorkflowDefinitionId(instance.getWorkflowDefinitionId());
        doObj.setCode(instance.getCode());
        doObj.setName(instance.getName());
        doObj.setTriggerSource(instance.getTriggerSource() == null ? null : instance.getTriggerSource().name());
        doObj.setOperatorId(instance.getOperatorId());
        doObj.setStatus(instance.getStatus().name());
        doObj.setGraphJson(toJson(instance.getGraph()));
        doObj.setNodesJson(toJson(instance.getNodeExecutions()));
        doObj.setStartedAt(instance.getStartedAt());
        doObj.setFinishedAt(instance.getFinishedAt());
        doObj.setVersion(instance.getVersion());
        doObj.setInputJson(toJsonMap(instance.getInput()));
        doObj.setVariablesJson(toJsonMap(instance.getVariables()));
        doObj.setEventsJson(toJsonEvents(instance.getEvents()));
        return doObj;
    }

    /**
     * 序列化图为 JSON（新模型：边包含 loopControl）
     */
    public static String toJson(WorkflowGraph graph) {
        if (graph == null) {
            return "{}";
        }
        try {
            return OBJECT_MAPPER.writeValueAsString(toGraphMap(graph));
        } catch (Exception e) {
            throw new RuntimeException("图序列化失败", e);
        }
    }

    /**
     * 构建图 JSON 结构。
     */
    private static Map<String, Object> toGraphMap(WorkflowGraph graph) {
        var nodesJson = graph.getNodes().stream().map(n -> {
            var nodeMap = new LinkedHashMap<String, Object>();
            nodeMap.put("key", n.getKey());
            nodeMap.put("name", n.getName());
            nodeMap.put("type", n.getType().name());
            nodeMap.put("config", n.getConfig());
            if (!n.getInputMapping().isEmpty()) {
                nodeMap.put("inputMapping", n.getInputMapping());
            }
            if (!n.getOutputMapping().isEmpty()) {
                nodeMap.put("outputMapping", n.getOutputMapping());
            }
            nodeMap.put("x", n.getX());
            nodeMap.put("y", n.getY());
            return nodeMap;
        }).collect(Collectors.toList());
        var edgesJson = graph.getEdges().stream().map(e -> {
            var edge = new LinkedHashMap<String, Object>();
            edge.put("from", e.getFrom());
            edge.put("to", e.getTo());
            edge.put("condition", e.getCondition());
            if (e.getLoopControl() != null) {
                var lc = new LinkedHashMap<String, Object>();
                if (e.getLoopControl().maxIterations() != null) {
                    lc.put("maxIterations", e.getLoopControl().maxIterations());
                }
                if (e.getLoopControl().maxWallClockSeconds() != null) {
                    lc.put("maxWallClockSeconds", e.getLoopControl().maxWallClockSeconds());
                }
                if (e.getLoopControl().pollIntervalSeconds() != null) {
                    lc.put("pollIntervalSeconds", e.getLoopControl().pollIntervalSeconds());
                }
                if (e.getLoopControl().onExhausted() != null) {
                    lc.put("onExhausted", e.getLoopControl().onExhausted());
                }
                edge.put("loopControl", lc);
            }
            return edge;
        }).collect(Collectors.toList());
        var result = new LinkedHashMap<String, Object>();
        result.put("nodes", nodesJson);
        result.put("edges", edgesJson);
        return result;
    }

    /**
     * 序列化节点执行列表为 JSON
     */
    public static String toJson(Map<String, WorkflowNodeExecution> nodes) {
        if (nodes == null || nodes.isEmpty()) {
            return "{}";
        }
        try {
            var map = new LinkedHashMap<String, Object>();
            for (var entry : nodes.entrySet()) {
                var exec = entry.getValue();
                var entryMap = new LinkedHashMap<String, Object>();
                entryMap.put("nodeKey", exec.getNodeKey());
                entryMap.put("nodeName", exec.getNodeName());
                entryMap.put("nodeType", exec.getNodeType());
                entryMap.put("nodeConfig", exec.getNodeConfig());
                entryMap.put("status", exec.getStatus().name());
                entryMap.put("output", exec.getOutput());
                entryMap.put("error", exec.getError());
                entryMap.put("attempts", exec.getAttempts());
                entryMap.put("startedAt", exec.getStartedAt() == null ? null : exec.getStartedAt().toString());
                entryMap.put("finishedAt", exec.getFinishedAt() == null ? null : exec.getFinishedAt().toString());
                map.put(entry.getKey(), entryMap);
            }
            return OBJECT_MAPPER.writeValueAsString(map);
        } catch (Exception e) {
            throw new RuntimeException("节点执行序列化失败", e);
        }
    }

    /**
     * 反序列化图（新模型）
     */
    private static WorkflowGraph parseGraph(String json) {
        if (json == null || json.isBlank()) {
            throw new RuntimeException("实例图数据缺失: graphJson 为空");
        }
        try {
            return parseGraphNode(OBJECT_MAPPER.readTree(json));
        } catch (Exception e) {
            throw new RuntimeException("图反序列化失败", e);
        }
    }

    /**
     * 解析图 JSON 节点。
     */
    private static WorkflowGraph parseGraphNode(com.fasterxml.jackson.databind.JsonNode root) {
        var nodes = root.get("nodes");
        var edges = root.get("edges");

        var nodeSpecs = new java.util.ArrayList<WorkflowNodeSpec>();
        for (var n : nodes) {
            nodeSpecs.add(parseNodeSpec(n));
        }

        var edgeSpecs = new java.util.ArrayList<WorkflowEdgeSpec>();
        for (var m : edges) {
            var condition = m.has("condition") && !m.get("condition").isNull() ? m.get("condition").asText() : null;
            WorkflowEdgeSpec.LoopControl loopControl = null;
            if (m.has("loopControl") && !m.get("loopControl").isNull()) {
                var lcNode = m.get("loopControl");
                Integer maxIter = lcNode.has("maxIterations") && !lcNode.get("maxIterations").isNull()
                        ? lcNode.get("maxIterations").asInt()
                        : null;
                Integer maxWall = lcNode.has("maxWallClockSeconds") && !lcNode.get("maxWallClockSeconds").isNull()
                        ? lcNode.get("maxWallClockSeconds").asInt()
                        : null;
                Integer pollInt = lcNode.has("pollIntervalSeconds") && !lcNode.get("pollIntervalSeconds").isNull()
                        ? lcNode.get("pollIntervalSeconds").asInt()
                        : null;
                String onExh = lcNode.has("onExhausted") && !lcNode.get("onExhausted").isNull()
                        ? lcNode.get("onExhausted").asText()
                        : null;
                loopControl = new WorkflowEdgeSpec.LoopControl(maxIter, maxWall, pollInt, onExh);
            }
            edgeSpecs.add(new WorkflowEdgeSpec(m.path("from").asText(), m.path("to").asText(), condition, loopControl));
        }

        return new WorkflowGraph(nodeSpecs, edgeSpecs);
    }

    /**
     * 解析单个节点编排信息（无 body 字段）。
     */
    private static WorkflowNodeSpec parseNodeSpec(com.fasterxml.jackson.databind.JsonNode n) {
        var type = com.drizzlepal.domains.workflow.domain.model.enums.WorkflowNodeType.valueOf(n.path("type").asText());
        var inputMapping = n.has("inputMapping") && !n.get("inputMapping").isNull()
                ? OBJECT_MAPPER.convertValue(n.get("inputMapping"), new TypeReference<Map<String, Object>>() {
                })
                : null;
        var outputMapping = n.has("outputMapping") && !n.get("outputMapping").isNull()
                ? OBJECT_MAPPER.convertValue(n.get("outputMapping"), new TypeReference<Map<String, Object>>() {
                })
                : null;
        return new WorkflowNodeSpec(n.path("key").asText(), n.path("name").asText(), type,
                OBJECT_MAPPER.convertValue(n.get("config"), new TypeReference<Map<String, Object>>() {
                }), inputMapping, outputMapping, n.path("x").asInt(0), n.path("y").asInt(0));
    }

    /**
     * 反序列化节点执行
     */
    private static Map<String, WorkflowNodeExecution> parseNodes(String json) {
        if (json == null || json.isBlank()) {
            return Collections.emptyMap();
        }
        try {
            var node = OBJECT_MAPPER.readTree(json);
            var map = new LinkedHashMap<String, WorkflowNodeExecution>();
            node.fields().forEachRemaining(entry -> {
                var v = entry.getValue();
                var exec = new WorkflowNodeExecution(v.get("nodeKey").asText(), v.get("nodeName").asText(),
                        v.get("nodeType").asText(), OBJECT_MAPPER.convertValue(v.get("nodeConfig"), Map.class),
                        com.drizzlepal.domains.workflow.domain.model.enums.WorkflowNodeExecutionStatus.valueOf(
                                v.get("status").asText()),
                        OBJECT_MAPPER.convertValue(v.get("output"), Map.class),
                        v.has("error") && !v.get("error").isNull() ? v.get("error").asText() : null,
                        v.has("attempts") && !v.get("attempts").isNull() ? v.get("attempts").asInt() : 0,
                        parseDateTime(v.get("startedAt")), parseDateTime(v.get("finishedAt")));
                map.put(entry.getKey(), exec);
            });
            return map;
        } catch (Exception e) {
            throw new RuntimeException("节点执行反序列化失败", e);
        }
    }

    /**
     * 解析 ISO 时间字符串为 LocalDateTime。
     */
    private static LocalDateTime parseDateTime(com.fasterxml.jackson.databind.JsonNode node) {
        if (node == null || node.isNull() || node.asText().isBlank()) {
            return null;
        }
        return LocalDateTime.parse(node.asText());
    }

    /**
     * 反射设置私有字段
     */
    private static void setField(Object target, String fieldName, Object value) {
        try {
            var field = target.getClass().getDeclaredField(fieldName);
            field.setAccessible(true);
            field.set(target, value);
        } catch (Exception e) {
            throw new RuntimeException("设置字段失败: " + fieldName, e);
        }
    }

    private static Map<String, Object> parseMapJson(String json) {
        if (json == null || json.isBlank()) {
            return new LinkedHashMap<>();
        }
        try {
            return OBJECT_MAPPER.readValue(json, new TypeReference<Map<String, Object>>() {
            });
        } catch (Exception e) {
            return new LinkedHashMap<>();
        }
    }

    private static java.util.List<WorkflowEvent> parseEventsJson(String json) {
        if (json == null || json.isBlank()) {
            return new java.util.ArrayList<>();
        }
        try {
            var array = OBJECT_MAPPER.readTree(json);
            var list = new java.util.ArrayList<WorkflowEvent>();
            for (var node : array) {
                var type = com.drizzlepal.domains.workflow.domain.model.enums.WorkflowEventType
                        .valueOf(node.path("type").asText());
                String nodeKey = node.has("nodeKey") && !node.get("nodeKey").isNull()
                        ? node.get("nodeKey").asText()
                        : null;
                String operatorId = node.has("operatorId") && !node.get("operatorId").isNull()
                        ? node.get("operatorId").asText()
                        : null;
                LocalDateTime occurredAt = parseDateTime(node.get("occurredAt"));
                Map<String, Object> data = node.has("data") && !node.get("data").isNull()
                        ? OBJECT_MAPPER.convertValue(node.get("data"), new TypeReference<Map<String, Object>>() {
                        })
                        : Map.of();
                list.add(new WorkflowEvent(type, nodeKey, operatorId, occurredAt, data));
            }
            return list;
        } catch (Exception e) {
            return new java.util.ArrayList<>();
        }
    }

    private static String toJsonMap(Map<String, Object> map) {
        if (map == null || map.isEmpty()) {
            return "{}";
        }
        try {
            return OBJECT_MAPPER.writeValueAsString(map);
        } catch (Exception e) {
            return "{}";
        }
    }

    private static String toJsonEvents(java.util.List<WorkflowEvent> events) {
        if (events == null || events.isEmpty()) {
            return "[]";
        }
        try {
            var list = new java.util.ArrayList<Map<String, Object>>();
            for (WorkflowEvent event : events) {
                var item = new LinkedHashMap<String, Object>();
                item.put("type", event.getType().name());
                item.put("nodeKey", event.getNodeKey());
                item.put("operatorId", event.getOperatorId());
                item.put("occurredAt", event.getOccurredAt() == null ? null : event.getOccurredAt().toString());
                item.put("data", event.getData());
                list.add(item);
            }
            return OBJECT_MAPPER.writeValueAsString(list);
        } catch (Exception e) {
            return "[]";
        }
    }
}