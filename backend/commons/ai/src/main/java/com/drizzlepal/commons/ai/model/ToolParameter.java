package com.drizzlepal.commons.ai.model;

import java.util.Map;

/**
 * 工具参数定义（JSON Schema 格式）。
 */
public class ToolParameter {

    /** 参数类型（string / number / integer / boolean / array / object） */
    private String type;

    /** 参数描述 */
    private String description;

    /** 枚举值（可选） */
    private Object[] enumValues;

    /** 子属性（type=object 时） */
    private Map<String, ToolParameter> properties;

    /** 必填参数列表（type=object 时） */
    private String[] required;

    /** 数组元素类型（type=array 时） */
    private ToolParameter items;

    public ToolParameter() {}

    /**
     * 创建简单类型参数。
     *
     * @param type
     *        参数类型
     * @param description
     *        参数描述
     */
    public ToolParameter(String type, String description) {
        this.type = type;
        this.description = description;
    }

    /**
     * 创建 object 类型参数。
     *
     * @param description
     *        参数描述
     * @param properties
     *        子属性
     * @param required
     *        必填字段
     */
    public static ToolParameter object(String description, Map<String, ToolParameter> properties, String[] required) {
        ToolParameter param = new ToolParameter("object", description);
        param.setProperties(properties);
        param.setRequired(required);
        return param;
    }

    /**
     * 创建 array 类型参数。
     *
     * @param description
     *        参数描述
     * @param items
     *        元素类型
     */
    public static ToolParameter array(String description, ToolParameter items) {
        ToolParameter param = new ToolParameter("array", description);
        param.setItems(items);
        return param;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public Object[] getEnumValues() {
        return enumValues;
    }

    public void setEnumValues(Object[] enumValues) {
        this.enumValues = enumValues;
    }

    public Map<String, ToolParameter> getProperties() {
        return properties;
    }

    public void setProperties(Map<String, ToolParameter> properties) {
        this.properties = properties;
    }

    public String[] getRequired() {
        return required;
    }

    public void setRequired(String[] required) {
        this.required = required;
    }

    public ToolParameter getItems() {
        return items;
    }

    public void setItems(ToolParameter items) {
        this.items = items;
    }
}
