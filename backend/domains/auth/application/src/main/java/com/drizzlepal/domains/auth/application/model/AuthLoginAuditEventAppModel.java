package com.drizzlepal.domains.auth.application.model;

import com.drizzlepal.domains.common.application.model.ApplicationModel;

import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * 认证审计事件：一次认证事件（登录成功/失败/锁定/登出/登出全部/刷新拒绝）的应用层快照。
 *
 * <p>
 * 发生时间与 traceId 由审计适配器在投递时补充；查询编码语义见
 * {@code com.drizzlepal.domains.audit.domain.model.LoginAuditEventType}（跨域常量口径一致）。
 * </p>
 */
@Data
@AllArgsConstructor
public class AuthLoginAuditEventAppModel implements ApplicationModel {

    /** 认证事件类型。 */
    String eventType;

    /** 事件标识。 */
    String identifier;

    /** 用户 ID。 */
    String userId;

    /** 用户名。 */
    String username;

    /** 会话 ID。 */
    String sessionId;

    /** 终端类型。 */
    String terminal;

    /** 设备 ID。 */
    String deviceId;

    /** 客户端 IP。 */
    String clientIp;

    /** 用户代理字符串。 */
    String userAgent;

    /** 失败原因。 */
    String failReason;

}
