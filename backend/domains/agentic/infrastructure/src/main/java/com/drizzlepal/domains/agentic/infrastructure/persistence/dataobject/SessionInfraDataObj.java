package com.drizzlepal.domains.agentic.infrastructure.persistence.dataobject;

import com.drizzlepal.domains.common.infrastructure.persistence.dataobject.InfrastructureDataObject;

import com.drizzlepal.domains.common.infrastructure.persistence.dataobject.BaseAuditDO;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

/** 会话持久化对象。 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("agentic_sessions")
public class SessionInfraDataObj extends BaseAuditDO implements InfrastructureDataObject {

    /** 会话标题。 */
    private String title;

    /** 关联的提供商 ID。 */
    private String providerId;

    /** 会话使用的模型名称。 */
    private String model;

    /** 会话所属用户 ID。 */
    private String userId;

    /** 会话状态。 */
    private String status;

    /** 消息总数。 */
    private Integer messageCount;
}