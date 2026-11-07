package com.drizzlepal.domains.agentic.infrastructure.persistence.dataobject;

import com.drizzlepal.domains.common.infrastructure.persistence.dataobject.InfrastructureDataObject;

import com.drizzlepal.domains.common.infrastructure.persistence.dataobject.BaseAuditDO;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

/** 消息持久化对象。 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("agentic_messages")
public class ChatMessageInfraDataObj extends BaseAuditDO implements InfrastructureDataObject {

    /** 会话 ID。 */
    private String sessionId;

    /** 角色（user/assistant/system 等）。 */
    private String role;

    /** 消息内容。 */
    private String content;

    /** 消息使用的 Token 数量。 */
    private Integer tokens;

    /** 额外元数据（JSON 存储）。 */
    private String metadata;
}