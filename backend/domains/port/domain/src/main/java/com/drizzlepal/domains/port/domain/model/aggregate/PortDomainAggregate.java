package com.drizzlepal.domains.port.domain.model.aggregate;

import com.drizzlepal.domains.common.domain.model.aggregate.AbstractAuditableAggregate;
import com.drizzlepal.domains.port.domain.model.enums.PortCategoryDomainEnum;
import com.drizzlepal.domains.port.domain.model.enums.PortTypeDomainEnum;
import com.drizzlepal.domains.port.domain.model.valueobject.PortIdDomainValueObj;

import java.util.Map;

/** 端口聚合。 */
public class PortDomainAggregate extends AbstractAuditableAggregate {

    /**
     * 端口标识
     */
    private final PortIdDomainValueObj id;

    /**
     * 端口名称
     */
    private String name;

    /**
     * 端口代码
     */
    private String code;

    /**
     * 端口类型
     */
    private PortTypeDomainEnum type;

    /**
     * 端口分类
     */
    private PortCategoryDomainEnum category;

    /**
     * 配置 JSON
     */
    private String configJson;

    /**
     * 是否启用
     */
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
    public PortDomainAggregate(PortIdDomainValueObj id, String name, String code, PortTypeDomainEnum type,
            PortCategoryDomainEnum category, String configJson, Boolean enabled) {
        this.id = id;
        this.name = requireText(name, "端口名称不能为空");
        this.code = requireText(code, "端口代码不能为空");
        this.type = type == null ? PortTypeDomainEnum.INTERNAL : type;
        this.category = category == null ? PortCategoryDomainEnum.CRYPTO : category;
        this.configJson = configJson == null ? "{}" : configJson;
        this.enabled = enabled == null ? true : enabled;
    }

    /** 获取端口 ID。 */
    public PortIdDomainValueObj getId() {
        return id;
    }

    /**
     * 设置 ID（仅供基础设施层使用，不建议业务调用）。
     */
    public void setId(PortIdDomainValueObj id) {
        if (id != null) {
            try {
                java.lang.reflect.Field field = PortDomainAggregate.class.getDeclaredField("id");
                field.setAccessible(true);
                field.set(this, id);
            } catch (Exception ignored) {
            }
        }
    }

    /** 获取端口名称。 */
    public String getName() {
        return name;
    }

    /**
     * 设置端口名称。
     *
     * @param name 端口名称，不能为空
     */
    public void setName(String name) {
        this.name = requireText(name, "端口名称不能为空");
    }

    /** 获取端口代码。 */
    public String getCode() {
        return code;
    }

    /**
     * 设置端口代码。
     *
     * @param code 端口代码，不能为空
     */
    public void setCode(String code) {
        this.code = requireText(code, "端口代码不能为空");
    }

    /** 获取端口类型。 */
    public PortTypeDomainEnum getType() {
        return type;
    }

    /** 设置端口类型。 */
    public void setType(PortTypeDomainEnum type) {
        this.type = type;
    }

    /** 获取端口类别。 */
    public PortCategoryDomainEnum getCategory() {
        return category;
    }

    /** 设置端口类别。 */
    public void setCategory(PortCategoryDomainEnum category) {
        this.category = category;
    }

    /** 获取配置 JSON。 */
    public String getConfigJson() {
        return configJson;
    }

    /** 设置配置 JSON。 */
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

    /** 是否启用。 */
    public Boolean getEnabled() {
        return enabled;
    }

    /** 设置是否启用。 */
    public void setEnabled(Boolean enabled) {
        this.enabled = enabled;
    }

    /** 启用端口。 */
    public void enable() {
        this.enabled = true;
    }

    /** 禁用端口。 */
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