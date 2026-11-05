package com.drizzlepal.commons.gateway.reactive;

import io.micrometer.context.ThreadLocalAccessor;
import org.slf4j.MDC;

import java.util.Map;

public class MdcMapAccessor implements ThreadLocalAccessor<Map<String, String>> {

    /** Reactor Context 里存放整个 MDC map 的 key */
    public static final String KEY = "mdc";

    @Override
    public Object key() {
        return KEY;
    }

    @Override
    public Map<String, String> getValue() {
        // 捕获时调用，返回当前线程 MDC 的快照（可能为 null）
        return MDC.getCopyOfContextMap();
    }

    @Override
    public void setValue(Map<String, String> value) {
        // 作用域开始：整体替换当前线程的 MDC
        MDC.setContextMap(value);
    }

    @Override
    public void setValue() {
        // 作用域结束，且 Context 里没有该 key：清空
        MDC.clear();
    }

    @Override
    public void restore(Map<String, String> previousValue) {
        // 作用域结束：还原进入前的值
        if (previousValue == null || previousValue.isEmpty()) {
            MDC.clear();
        } else {
            MDC.setContextMap(previousValue);
        }
    }

    @Override
    public void restore() {
        MDC.clear();
    }
}