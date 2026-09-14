package com.drizzlepal.domains.workflow.domain.model;

import java.io.Serializable;
import java.util.Map;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.drizzlepal.domains.workflow.domain.model.enums.WorkflowNodeType;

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

    /** 画布横坐标（编辑器布局信息，不参与执行语义）。 */
    private final int x;

    /** 画布纵坐标（编辑器布局信息，不参与执行语义）。 */
    private final int y;

    /**
     * 构造流程节点编排信息。
     *
     * @param key
     *        节点唯一标识
     * @param name
     *        节点名称
     * @param type
     *        节点类型，默认 AGENT
     * @param config
     *        节点配置，可为 null
     * @param x
     *        画布横坐标
     * @param y
     *        画布纵坐标
     */
    @JsonCreator
    public WorkflowNodeSpec(@JsonProperty("key") String key, @JsonProperty("name") String name,
            @JsonProperty("type") WorkflowNodeType type, @JsonProperty("config") Map<String, Object> config,
            @JsonProperty("x") int x, @JsonProperty("y") int y) {
        this.key = requireText(key, "节点标识不能为空");
        this.name = requireText(name, "节点名称不能为空");
        this.type = type == null ? WorkflowNodeType.AGENT : type;
        this.config = config == null ? Map.of() : Map.copyOf(config);
        this.x = x;
        this.y = y;
    }

    public WorkflowNodeSpec(String key, String name, WorkflowNodeType type, Map<String, Object> config) {
        this(key, name, type, config, 0, 0);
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

    public int getX() {
        return x;
    }

    public int getY() {
        return y;
    }

    private String requireText(String value, String message) {
        if (value == null || value.isBlank()) {
            throw new com.drizzlepal.domains.workflow.domain.exception.WorkflowGraphException(message);
        }
        return value;
    }
}