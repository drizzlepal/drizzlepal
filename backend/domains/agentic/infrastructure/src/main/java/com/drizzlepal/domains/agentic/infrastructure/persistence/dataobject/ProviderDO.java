package com.drizzlepal.domains.agentic.infrastructure.persistence.dataobject;

import com.drizzlepal.domains.common.infrastructure.persistence.dataobject.BaseAuditDO;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

/** 提供商持久化对象。 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("agentic_providers")
public class ProviderDO extends BaseAuditDO {

    @TableId(type = com.baomidou.mybatisplus.annotation.IdType.INPUT)
    private java.util.UUID id;

    private String name;

    private String baseUrl;

    private String apiKeyEncrypted;

    private String defaultModel;

    private Boolean enabled;
}