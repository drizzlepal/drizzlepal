package com.drizzlepal.domains.audit.infrastructure.config;

import com.drizzlepal.domains.common.infrastructure.config.InfrastructureConfig;

/**
 * 操作审计黑名单条目：匹配路径、处置模式与限流间隔。
 */
public record AuditBlacklistEntryInfraConfig(boolean prefix,
        AuditBlacklistModeInfraConfig mode, long intervalMs) implements InfrastructureConfig {}
