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

    /** 构造空工具参数定义。 */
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

    /**
     * 获取参数类型。
     *
     * @return 参数类型
     */
    public String getType() {
        return type;
    }

    /**
     * 设置参数类型。
     *
     * @param type 参数类型
     */
    public void setType(String type) {
        this.type = type;
    }

    /**
     * 获取参数描述。
     *
     * @return 参数描述
     */
    public String getDescription() {
        return description;
    }

    /**
     * 设置参数描述。
     *
     * @param description 参数描述
     */
    public void setDescription(String description) {
        this.description = description;
    }

    /**
     * 获取枚举值。
     *
     * @return 枚举值
     */
    public Object[] getEnumValues() {
        return enumValues;
    }

    /**
     * 设置枚举值。
     *
     * @param enumValues 枚举值
     */
    public void setEnumValues(Object[] enumValues) {
        this.enumValues = enumValues;
    }

    /**
     * 获取子属性映射。
     *
     * @return 子属性映射
     */
    public Map<String, ToolParameter> getProperties() {
        return properties;
    }

    /**
     * 设置子属性映射。
     *
     * @param properties 子属性映射
     */
    public void setProperties(Map<String, ToolParameter> properties) {
        this.properties = properties;
    }

    /**
     * 获取必填参数列表。
     *
     * @return 必填参数列表
     */
    public String[] getRequired() {
        return required;
    }

    /**
     * 设置必填参数列表。
     *
     * @param required 必填参数列表
     */
    public void setRequired(String[] required) {
        this.required = required;
    }

    /**
     * 获取数组元素类型。
     *
     * @return 数组元素类型
     */
    public ToolParameter getItems() {
        return items;
    }

    /**
     * 设置数组元素类型。
     *
     * @param items 数组元素类型
     */
    public void setItems(ToolParameter items) {
        this.items = items;
    }
}
