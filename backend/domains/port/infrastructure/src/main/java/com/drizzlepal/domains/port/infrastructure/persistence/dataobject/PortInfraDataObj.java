package com.drizzlepal.domains.port.infrastructure.persistence.dataobject;

import com.drizzlepal.domains.common.infrastructure.persistence.dataobject.InfrastructureDataObject;

import com.baomidou.mybatisplus.annotation.TableName;
import com.drizzlepal.domains.common.infrastructure.persistence.dataobject.BaseAuditDO;

/** 端口数据对象。 */
@TableName("port")
public class PortInfraDataObj extends BaseAuditDO implements InfrastructureDataObject {

    /**
     * 端口名称。
     */
    private String name;

    /**
     * 端口编码（唯一标识）。
     */
    private String code;

    /**
     * 端口类型。
     */
    private String type;

    /**
     * 端口分类。
     */
    private String category;

    /**
     * 端口配置 JSON。
     */
    private String configJson;

    /**
     * 启用状态。
     */
    private Boolean enabled;

    /** 获取端口名称。 */
    public String getName() {
        return name;
    }

    /** 设置端口名称。 */
    public void setName(String name) {
        this.name = name;
    }

    /** 获取端口编码（唯一标识）。 */
    public String getCode() {
        return code;
    }

    /** 设置端口编码（唯一标识）。 */
    public void setCode(String code) {
        this.code = code;
    }

    /** 获取端口类型。 */
    public String getType() {
        return type;
    }

    /** 设置端口类型。 */
    public void setType(String type) {
        this.type = type;
    }

    /** 获取端口分类。 */
    public String getCategory() {
        return category;
    }

    /** 设置端口分类。 */
    public void setCategory(String category) {
        this.category = category;
    }

    /** 获取端口配置 JSON。 */
    public String getConfigJson() {
        return configJson;
    }

    /** 设置端口配置 JSON。 */
    public void setConfigJson(String configJson) {
        this.configJson = configJson;
    }

    /** 获取启用状态。 */
    public Boolean getEnabled() {
        return enabled;
    }

    /** 设置启用状态。 */
    public void setEnabled(Boolean enabled) {
        this.enabled = enabled;
    }

}