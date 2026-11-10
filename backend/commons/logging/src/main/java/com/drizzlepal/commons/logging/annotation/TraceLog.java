package com.drizzlepal.commons.logging.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import com.drizzlepal.commons.logging.sink.RecordPolicy;

/**
 * 操作审计注解：标注在管理端写操作方法上，由审计域的 AOP 切面自动采集结构化操作日志。
 *
 * <p>
 * 未标注 {@code TraceLog} 的 {@code /api/admin/**} 写请求由审计域的管理端兜底拦截器记录
 * （仅方法/路径/IP/结果等请求级信息）；标注该注解的方法优先走切面，可额外声明模块/动作与 操作对象，并自动把入参做脱敏摘要入库。
 * </p>
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface TraceLog {

    /**
     * 操作审计记录策略。
     *
     * @return {@link RecordPolicy#ALWAYS} 总是记录；{@link RecordPolicy#NEVER} 从不记录；
     *         {@link RecordPolicy#RATE_LIMIT} 按 {@link #rateLimitIntervalMs()}
     *         限流记录。
     */
    RecordPolicy recordPolicy() default RecordPolicy.ALWAYS;

    /**
     * 限流间隔（毫秒），仅 {@code recordPolicy = RATE_LIMIT} 时生效。在该间隔内对同一请求路径只
     * 记录一次操作审计，默认 60 秒。
     */
    long rateLimitIntervalMs() default 60_000;

    /**
     * 是否记录响应
     */
    boolean recordResult() default false;

}
