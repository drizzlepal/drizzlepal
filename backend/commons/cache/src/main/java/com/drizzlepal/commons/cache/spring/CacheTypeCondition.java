package com.drizzlepal.commons.cache.spring;

import java.util.List;

import org.springframework.context.annotation.Condition;
import org.springframework.context.annotation.ConditionContext;
import org.springframework.core.type.AnnotatedTypeMetadata;

/**
 * 缓存策略类型条件：按 {@code drizzlepal.cache.type} 显式配置优先， 未配置时按启动形态自动决定——microservice
 * profile 为 TWO_LEVEL，单体为 LOCAL。
 */
public abstract class CacheTypeCondition implements Condition {

    /**
     * 期望匹配的缓存策略类型（LOCAL/REDIS/TWO_LEVEL）。
     */
    private final String expectedType;

    /** 构造策略条件。 */
    protected CacheTypeCondition(String expectedType) {
        this.expectedType = expectedType;
    }

    @Override
    public boolean matches(ConditionContext context, AnnotatedTypeMetadata metadata) {
        String configured = context.getEnvironment().getProperty("drizzlepal.cache.type");
        boolean microservice = List.of(context.getEnvironment().getActiveProfiles()).contains("microservice");
        String resolved = configured != null && !configured.isBlank()
                ? configured
                : (microservice ? CacheProperties.CacheType.TWO_LEVEL.name() : CacheProperties.CacheType.LOCAL.name());
        return resolved.equalsIgnoreCase(expectedType);
    }

    /** 本地缓存条件。 */
    public static class Local extends CacheTypeCondition {

        /** 构造本地缓存条件。 */
        public Local() {
            super("LOCAL");
        }

    }

    /** 纯 Redis 缓存条件。 */
    public static class Redis extends CacheTypeCondition {

        /** 构造纯 Redis 缓存条件。 */
        public Redis() {
            super("REDIS");
        }

    }

    /** 二级缓存条件。 */
    public static class TwoLevel extends CacheTypeCondition {

        /** 构造二级缓存条件。 */
        public TwoLevel() {
            super("TWO_LEVEL");
        }

    }

}
