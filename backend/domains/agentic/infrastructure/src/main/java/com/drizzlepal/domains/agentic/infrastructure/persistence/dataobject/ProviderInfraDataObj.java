package com.drizzlepal.domains.agentic.infrastructure.persistence.dataobject;

import com.drizzlepal.domains.common.infrastructure.persistence.dataobject.InfrastructureDataObject;

import com.drizzlepal.domains.common.infrastructure.persistence.dataobject.BaseAuditDO;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

/** 提供商持久化对象。 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("agentic_providers")
public class ProviderInfraDataObj extends BaseAuditDO implements InfrastructureDataObject {

    /** 提供商名称。 */
    private String name;

    /** 提供商基础 API 地址。 */
    private String baseUrl;

    /** 加密后的 API Key。 */
    private String apiKeyEncrypted;

    /** 默认模型名称。 */
    private String defaultModel;

    /** 是否启用。 */
    private Boolean enabled;
}