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
public  class ProviderInfraDataObj extends BaseAuditDO implements InfrastructureDataObject {


    private String name;

    private String baseUrl;

    private String apiKeyEncrypted;

    private String defaultModel;

    private Boolean enabled;
}