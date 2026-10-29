package com.drizzlepal.domains.audit.application.dto;

import java.time.LocalDateTime;
import com.drizzlepal.domains.common.application.dto.ApplicationDto;

/**
 * 运行日志事件应用入参：由运行日志采集 Appender 构造，主键由数据库生成。
 */
public record RuntimeLogAppDto(LocalDateTime occurredAt, String level, String traceId, String service, String logger,
        String thread, String message, String exception, String deviceId)  implements ApplicationDto {}
