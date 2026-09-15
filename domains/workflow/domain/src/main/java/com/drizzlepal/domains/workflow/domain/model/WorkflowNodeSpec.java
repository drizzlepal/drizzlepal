package com.drizzlepal.domains.workflow.domain.model;

import java.io.Serializable;
import java.util.Map;
import java.util.Objects;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.drizzlepal.domains.workflow.domain.model.enums.WorkflowNodeType;
import com.drizzlepal.domains.workflow.domain.exception.WorkflowGraphException;

/**
 * 流程节点编排信息。
 *
 * <p>
 * {@code key} 为图内唯一标识，{@code config} 按节点类型承载各自的编排参数（如 AGENT 的 prompt、DELAY 的
 * seconds、HTTP 的 url/method）。该对象仅描述节点元数据与实际编排信息， 真正的图执行由 Python 工作流引擎完成。
 * </p>
 */
public class WorkflowNodeSpec implements Serializable {

    private static final long serialVersionUID = 1L;

    private final String key;

    private final String name;

    private final WorkflowNodeType type;

    private final Map<String, Object> config;

    /** Input Mapping：节点入参字段 → 上下文表达式（{@code #{input.userId}}），空表示不透传。 */
    private final Map<String, Object> inputMapping;

    /** Output Mapping：节点输出字段 → 上下文写回路径（{@code variables.orderId}），空表示不写回。 */
    private final Map<String, Object> outputMapping;

    private final int x;

    private final int y;

    /**
     * 构造流程节点编排信息。
     *
     * @param key
     *        节点唯一标识
     * @param name
     *        节点名称
     * @param type
     *        节点类型
     * @param config
     *        节点配置
     * @param inputMapping
     *        Input Mapping，可为 null
     * @param outputMapping
     *        Output Mapping，可为 null
     * @param x
     *        画布横坐标
     * @param y
     *        画布纵坐标
     */
    @JsonCreator
    public WorkflowNodeSpec(@JsonProperty("key") String key, @JsonProperty("name") String name,
            @JsonProperty("type") WorkflowNodeType type, @JsonProperty("config") Map<String, Object> config,
            @JsonProperty("inputMapping") Map<String, Object> inputMapping,
            @JsonProperty("outputMapping") Map<String, Object> outputMapping, @JsonProperty("x") int x,
            @JsonProperty("y") int y) {
        this.key = require(key, "节点标识不能为空");
        this.name = require(name, "节点名称不能为空");
        this.type = type == null ? WorkflowNodeType.AGENT : type;
        this.config = config == null ? Map.of() : Map.copyOf(config);
        this.inputMapping = inputMapping == null ? Map.of() : Map.copyOf(inputMapping);
        this.outputMapping = outputMapping == null ? Map.of() : Map.copyOf(outputMapping);
        this.x = x;
        this.y = y;
    }

    public WorkflowNodeSpec(String key, String name, WorkflowNodeType type, Map<String, Object> config) {
        this(key, name, type, config, null, null, 0, 0);
    }

    public WorkflowNodeSpec(String key, String name, WorkflowNodeType type, Map<String, Object> config, int x, int y) {
        this(key, name, type, config, null, null, x, y);
    }

    public WorkflowNodeSpec(String key, String name, WorkflowNodeType type, Map<String, Object> config,
            Map<String, Object> inputMapping, Map<String, Object> outputMapping) {
        this(key, name, type, config, inputMapping, outputMapping, 0, 0);
    }

    public String getKey() {
        return key;
    }

    public String getName() {
        return name;
    }

    public WorkflowNodeType getType() {
        return type;
    }

    public Map<String, Object> getConfig() {
        return config;
    }

    public Map<String, Object> getInputMapping() {
        return inputMapping;
    }

    public Map<String, Object> getOutputMapping() {
        return outputMapping;
    }

    public int getX() {
        return x;
    }

    public int getY() {
        return y;
    }

    private String require(String value, String message) {
        if (value == null || value.isBlank()) {
            throw new WorkflowGraphException(message);
        }
        return value;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        WorkflowNodeSpec that = (WorkflowNodeSpec) o;
        return Objects.equals(key, that.key);
    }

    @Override
    public int hashCode() {
        return Objects.hash(key);
    }
}
