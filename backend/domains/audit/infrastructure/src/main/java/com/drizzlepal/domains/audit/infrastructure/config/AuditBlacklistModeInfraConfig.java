package com.drizzlepal.domains.audit.infrastructure.config;

import com.drizzlepal.domains.common.infrastructure.config.InfrastructureConfig;

/**
 * 操作审计黑名单处置模式：{@code DROP} 完全不记录；{@code RATE_LIMIT} 在配置间隔内只记录一次。
 */
public enum AuditBlacklistModeInfraConfig implements InfrastructureConfig { DROP, RATE_LIMIT }
