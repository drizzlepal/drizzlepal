package com.drizzlepal.commons.gateway.reactive;

import java.util.HashMap;
import java.util.Map;

import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.util.context.Context;
import reactor.util.context.ContextView;

public class MdcContextUtils {

    /** 合并/覆盖字段，返回新的 Context */
    public static Context merge(ContextView ctx, Map<String, String> extra) {
        Map<String, String> old = ctx.getOrDefault(MdcMapAccessor.KEY, Map.of());
        Map<String, String> merged = new HashMap<>(old);
        extra.forEach((k, v) -> {
            if (v != null && !v.isBlank()) {
                merged.put(k, v);
            }
        });
        return Context.of(ctx).put(MdcMapAccessor.KEY, Map.copyOf(merged));
    }

    /** 删除字段 */
    public static Context remove(ContextView ctx, String... keys) {
        Map<String, String> merged = new HashMap<>(ctx.getOrDefault(MdcMapAccessor.KEY, Map.of()));
        for (String k : keys) {
            merged.remove(k);
        }
        return Context.of(ctx).put(MdcMapAccessor.KEY, Map.copyOf(merged));
    }

    /** 将额外 MDC 字段写入 Mono 上下文。 */
    public static <T> Mono<T> with(Mono<T> mono, Map<String, String> extra) {
        return mono.contextWrite(ctx -> merge(ctx, extra));
    }

    /** 将额外 MDC 字段写入 Flux 上下文。 */
    public static <T> Flux<T> with(Flux<T> flux, Map<String, String> extra) {
        return flux.contextWrite(ctx -> merge(ctx, extra));
    }
}
