package com.drizzlepal.domains.audit.domain.model.valueobject;

import com.drizzlepal.domains.common.domain.model.valueobject.DomainValueObject;

import java.time.LocalDateTime;

/**
 * 操作审计记录：一次管理端写操作（或显式 {@code @AuditLog} 方法调用）的事件快照。
 *
 * <p>
 * 不可变事件，只追加不修改；失败事件缺失 error_code 表示被拒绝时的原始异常类型未知。
 * </p>
 */
public record OperationAuditRecordDomainValueObj(String id, String traceId, LocalDateTime occurredAt, String userId, String username,
        String module, String action, String method, String path, String targetType, String targetId,
        String paramsDigest, String result, String errorCode, String clientIp, String userAgent, String deviceId,
        int costMs) implements DomainValueObject {
}
