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

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public String getConfigJson() {
        return configJson;
    }

    public void setConfigJson(String configJson) {
        this.configJson = configJson;
    }

    public Boolean getEnabled() {
        return enabled;
    }

    public void setEnabled(Boolean enabled) {
        this.enabled = enabled;
    }

}