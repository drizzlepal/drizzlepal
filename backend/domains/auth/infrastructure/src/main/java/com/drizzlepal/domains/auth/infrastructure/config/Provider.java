package com.drizzlepal.domains.auth.infrastructure.config;

/** 令牌存储提供者。 */
public enum Provider {

    /** 数据库存储。 */
    DB,

    /** Redis 存储。 */
    REDIS
}
