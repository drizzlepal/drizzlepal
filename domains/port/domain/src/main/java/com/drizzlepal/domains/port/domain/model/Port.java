package com.drizzlepal.domains.port.domain.model;

import com.drizzlepal.domains.common.domain.model.aggregate.AbstractAuditableAggregate;
import com.drizzlepal.domains.port.domain.model.enums.PortCategory;
import com.drizzlepal.domains.port.domain.model.enums.PortType;
import com.drizzlepal.domains.port.domain.model.valueobject.PortId;

import java.util.Map;

/** 端口聚合。 */
public class Port extends AbstractAuditableAggregate {

    private final PortId id;

    private String name;

    private String code;

    private PortType type;

    private PortCategory category;

    private String configJson;

    private Boolean enabled;

    /**
     * 构造端口聚合。
     *
     * @param id
     *        端口标识
     * @param name
     *        端口名称
     * @param code
     *        端口代码
     * @param type
     *        端口类型
     * @param category
     *        端口分类
     * @param configJson
     *        配置 JSON
     * @param enabled
     *        是否启用
     */
    public Port(PortId id, String name, String code, PortType type, PortCategory category, String configJson,
            Boolean enabled) {
        this.id = id;
        this.name = requireText(name, "端口名称不能为空");
        this.code = requireText(code, "端口代码不能为空");
        this.type = type == null ? PortType.INTERNAL : type;
        this.category = category == null ? PortCategory.CRYPTO : category;
        this.configJson = configJson == null ? "{}" : configJson;
        this.enabled = enabled == null ? true : enabled;
    }

    public PortId getId() {
        return id;
    }

    /**
     * 设置 ID（仅供基础设施层使用，不建议业务调用）。
     */
    public void setId(PortId id) {
        if (id != null) {
            try {
                java.lang.reflect.Field field = Port.class.getDeclaredField("id");
                field.setAccessible(true);
                field.set(this, id);
            } catch (Exception ignored) {
            }
        }
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = requireText(name, "端口名称不能为空");
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = requireText(code, "端口代码不能为空");
    }

    public PortType getType() {
        return type;
    }

    public void setType(PortType type) {
        this.type = type;
    }

    public PortCategory getCategory() {
        return category;
    }

    public void setCategory(PortCategory category) {
        this.category = category;
    }

    public String getConfigJson() {
        return configJson;
    }

    public void setConfigJson(String configJson) {
        this.configJson = configJson == null ? "{}" : configJson;
    }

    /**
     * 获取配置（解析 JSON）。
     */
    public Map<String, Object> getConfig() {
        if (configJson == null || configJson.isBlank()) {
            return new java.util.HashMap<>();
        }
        try {
            return new com.fasterxml.jackson.databind.ObjectMapper().readValue(configJson, Map.class);
        } catch (Exception e) {
            return new java.util.HashMap<>();
        }
    }

    /**
     * 设置配置（序列化为 JSON）。
     */
    public void setConfig(Map<String, Object> config) {
        if (config == null) {
            this.configJson = "{}";
            return;
        }
        try {
            this.configJson = new com.fasterxml.jackson.databind.ObjectMapper().writeValueAsString(config);
        } catch (Exception e) {
            this.configJson = "{}";
        }
    }

    public Boolean getEnabled() {
        return enabled;
    }

    public void setEnabled(Boolean enabled) {
        this.enabled = enabled;
    }

    public void enable() {
        this.enabled = true;
    }

    public void disable() {
        this.enabled = false;
    }

    private String requireText(String value, String message) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(message);
        }
        return value;
    }
}