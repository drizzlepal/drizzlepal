package com.drizzlepal.domains.workflow.infrastructure.persistence.assembler;

import java.util.Map;

import org.springframework.stereotype.Component;

import com.drizzlepal.domains.common.infrastructure.assembler.InfrastructureAssembler;
import com.drizzlepal.domains.workflow.domain.model.WorkflowEdgeSpec;
import com.drizzlepal.domains.workflow.domain.model.WorkflowGraph;
import com.drizzlepal.domains.workflow.domain.model.WorkflowNodeSpec;
import com.drizzlepal.domains.workflow.domain.model.aggregate.WorkflowDefinition;
import com.drizzlepal.domains.workflow.domain.model.enums.WorkflowDefinitionStatus;
import com.drizzlepal.domains.workflow.domain.model.enums.WorkflowNodeType;
import com.drizzlepal.domains.workflow.domain.model.valueobject.WorkflowDefinitionId;
import com.drizzlepal.domains.workflow.infrastructure.exception.WorkflowGraphStoreException;
import com.drizzlepal.domains.workflow.infrastructure.persistence.dataobject.WorkflowDefinitionDO;

/** 工作流装配器：领域对象与数据对象互转，图以 JSON 快照落库。 */
@Component
public class WorkflowAssembler implements InfrastructureAssembler {

    private final com.fasterxml.jackson.databind.ObjectMapper objectMapper;

    /**
     * 构造工作流装配器。
     *
     * @param objectMapper
     *        JSON 序列化器
     */
    public WorkflowAssembler(com.fasterxml.jackson.databind.ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    /**
     * 数据对象转领域聚合。
     *
     * @param dataObject
     *        流程定义数据对象
     * @return 流程定义领域聚合，入参为空时返回 null
     */
    public WorkflowDefinition toDomain(WorkflowDefinitionDO dataObject) {
        if (dataObject == null) {
            return null;
        }
        WorkflowDefinition definition = new WorkflowDefinition(new WorkflowDefinitionId(dataObject.getId()),
                dataObject.getCode(), dataObject.getName(), dataObject.getDescription(),
                dataObject.getStatus() == null
                        ? WorkflowDefinitionStatus.DRAFT
                        : WorkflowDefinitionStatus.valueOf(dataObject.getStatus()),
                parseGraph(dataObject.getGraphJson()));
        definition.setCreatedBy(dataObject.getCreatedBy());
        definition.setUpdatedBy(dataObject.getUpdatedBy());
        definition.setDeleted(Boolean.TRUE.equals(dataObject.getDeleted()));
        definition.setDeletedBy(dataObject.getDeletedBy());
        definition.setCreatedAt(dataObject.getCreatedAt());
        definition.setUpdatedAt(dataObject.getUpdatedAt());
        definition.setDeletedAt(dataObject.getDeletedAt());
        return definition;
    }

    /**
     * 领域聚合转数据对象。
     *
     * @param definition
     *        流程定义领域聚合
     * @return 流程定义数据对象
     */
    public WorkflowDefinitionDO toDataObject(WorkflowDefinition definition) {
        WorkflowDefinitionDO dataObject = new WorkflowDefinitionDO();
        dataObject.setId(definition.getId().getValue());
        dataObject.setCode(definition.getCode());
        dataObject.setName(definition.getName());
        dataObject.setDescription(definition.getDescription());
        dataObject.setStatus(definition.getStatus().name());
        dataObject.setGraphJson(writeGraph(definition.getGraph()));
        return dataObject;
    }

    private WorkflowGraph parseGraph(String json) {
        if (json == null || json.isBlank()) {
            return null;
        }
        try {
            return objectMapper.readValue(json, WorkflowGraph.class);
        } catch (Exception ex) {
            throw new WorkflowGraphStoreException("流程图形编排信息解析失败: " + ex.getMessage());
        }
    }

    private String writeGraph(WorkflowGraph graph) {
        if (graph == null) {
            return null;
        }
        try {
            return objectMapper.writeValueAsString(graph);
        } catch (Exception ex) {
            throw new WorkflowGraphStoreException("流程图形编排信息序列化失败: " + ex.getMessage());
        }
    }

    /** 供测试或外部工具使用的图 JSON 转图对象便捷入口。 */
    public WorkflowGraph fromJson(String json) {
        return parseGraph(json);
    }

    /** 图对象转便捷 JSON 字符串。 */
    public String toJson(WorkflowGraph graph) {
        return writeGraph(graph);
    }

    /** 供其它装配路径复用的节点映射（避免隐式依赖）。 */
    public WorkflowNodeSpec toNodeSpec(String key, String name, WorkflowNodeType type, Map<String, Object> config,
            int x, int y) {
        return new WorkflowNodeSpec(key, name, type, config, x, y);
    }

    /** 供其它装配路径复用的边映射（无条件边）。 */
    public WorkflowEdgeSpec toEdgeSpec(String from, String to) {
        return new WorkflowEdgeSpec(from, to, null);
    }

}