package com.drizzlepal.commons.test;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 测试输入输出记录器。
 *
 * <p>
 * 在测试方法内调用 {@link #input(String, Object)} / {@link #output(String, Object)}
 * 记录用例的输入与结果， 由 {@link TestIoExtension} 在每个用例执行结束后统一落盘到 test-io.json，供报告渲染器展示。
 * </p>
 */
public final class TestIo {

    /** 测试输入记录（key -> 输入值字符串）。 */
    private static final ThreadLocal<Map<String, String>> INPUTS = new ThreadLocal<>();

    /** 测试输出记录（key -> 输出值字符串）。 */
    private static final ThreadLocal<Map<String, String>> OUTPUTS = new ThreadLocal<>();

    private TestIo() {}

    /** 记录一条测试输入（在测试方法内调用）。 */
    public static void input(String key, Object value) {
        map(INPUTS).put(key, stringify(value));
    }

    /** 记录一条测试输出/结果（在测试方法内调用）。 */
    public static void output(String key, Object value) {
        map(OUTPUTS).put(key, stringify(value));
    }

    /**
     * 捕获当前线程的全部测试输入记录。
     *
     * @return 输入键值映射的快照
     */
    static Map<String, String> captureInputs() {
        return snapshot(INPUTS);
    }

    /**
     * 捕获当前线程的全部测试输出记录。
     *
     * @return 输出键值映射的快照
     */
    static Map<String, String> captureOutputs() {
        return snapshot(OUTPUTS);
    }

    /**
     * 清除当前线程的全部测试上下文记录。
     */
    static void clear() {
        INPUTS.remove();
        OUTPUTS.remove();
    }

    private static Map<String, String> map(ThreadLocal<Map<String, String>> holder) {
        Map<String, String> map = holder.get();
        if (map == null) {
            map = new LinkedHashMap<>();
            holder.set(map);
        }
        return map;
    }

    private static Map<String, String> snapshot(ThreadLocal<Map<String, String>> holder) {
        Map<String, String> map = holder.get();
        return map == null ? new LinkedHashMap<>() : new LinkedHashMap<>(map);
    }

    private static String stringify(Object value) {
        return value == null ? "null" : String.valueOf(value);
    }
}
