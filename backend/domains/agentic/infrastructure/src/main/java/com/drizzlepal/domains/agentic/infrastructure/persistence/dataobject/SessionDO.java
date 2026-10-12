package com.drizzlepal.domains.agentic.infrastructure.persistence.dataobject;

import com.drizzlepal.domains.common.infrastructure.persistence.dataobject.BaseAuditDO;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

/** 会话持久化对象。 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("agentic_sessions")
public class SessionDO extends BaseAuditDO {

    private String title;
    private String providerId;
    private String model;
    private String userId;
    private String status;
    private Integer messageCount;
}