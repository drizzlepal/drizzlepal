package com.drizzlepal.domains.auth.infrastructure.config;

import com.drizzlepal.domains.common.infrastructure.config.InfrastructureConfig;

/** 令牌存储提供者。 */
public enum ProviderInfraConfig implements InfrastructureConfig {

    /** 数据库存储。 */
    DB,

    /** Redis 存储。 */
    REDIS
}
