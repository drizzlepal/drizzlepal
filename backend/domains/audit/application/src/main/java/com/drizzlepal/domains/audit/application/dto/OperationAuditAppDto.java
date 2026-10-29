package com.drizzlepal.domains.audit.application.dto;

import java.time.LocalDateTime;
import com.drizzlepal.domains.common.application.dto.ApplicationDto;

/**
 * 操作审计事件应用入参：由操作审计切面/兜底拦截器构造，主键缺省时入队阶段补生成。
 */
public record OperationAuditAppDto(String id, String traceId, LocalDateTime occurredAt, String userId, String username,
        String module, String action, String method, String path, String targetType, String targetId,
        String paramsDigest, String result, String errorCode, String clientIp, String userAgent, String deviceId,
        int costMs)  implements ApplicationDto {}
