package com.drizzlepal.commons.test;

import java.io.IOException;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.api.extension.InvocationInterceptor;
import org.junit.jupiter.api.extension.ReflectiveInvocationContext;

import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * JUnit 扩展：为每个测试用例记录类名、方法名、参数、输入输出、耗时与结果，按 JSON Lines 追加写入
 * target/test-io/test-io.json。
 *
 * <p>
 * 通过 {@code META-INF/services/org.junit.jupiter.api.extension.Extension}
 * 自动注册（需在 junit-platform.properties 开启
 * {@code junit.jupiter.extensions.autodetection.enabled=true}）， 对所有测试类生效，无需逐个
 * {@code @ExtendWith}。
 * </p>
 */
public class TestIoExtension implements InvocationInterceptor {

    /** Jackson 对象映射器，用于测试输入输出序列化。 */
    private static final ObjectMapper MAPPER = new ObjectMapper();

    /** 并发控制锁。 */
    private final Object lock = new Object();

    /** 测试输入输出落盘文件路径。 */
    private final Path outputFile = Paths.get(System.getProperty("test.io.dir", "target/test-io"), "test-io.json");

    @Override
    public void interceptTestMethod(Invocation<Void> invocation, ReflectiveInvocationContext<Method> invocationContext,
            ExtensionContext extensionContext) throws Throwable {
        intercept(invocation, invocationContext, extensionContext);
    }

    @Override
    public void interceptTestTemplateMethod(Invocation<Void> invocation,
            ReflectiveInvocationContext<Method> invocationContext, ExtensionContext extensionContext) throws Throwable {
        intercept(invocation, invocationContext, extensionContext);
    }

    private void intercept(Invocation<Void> invocation, ReflectiveInvocationContext<Method> invocationContext,
            ExtensionContext extensionContext) throws Throwable {
        long startNanos = System.nanoTime();
        String status = "PASSED";
        String error = null;
        try {
            invocation.proceed();
        } catch (Throwable t) {
            status = "FAILED";
            error = t.getMessage() == null ? t.getClass().getSimpleName() : t.getMessage();
            throw t;
        } finally {
            Map<String, Object> record = new LinkedHashMap<>();
            record.put("class", invocationContext.getTargetClass().getName());
            record.put("method", invocationContext.getExecutable().getName());
            record.put("displayName", extensionContext.getDisplayName());
            record.put("parameters", stringifyList(invocationContext.getArguments()));
            record.put("inputs", TestIo.captureInputs());
            record.put("outputs", TestIo.captureOutputs());
            record.put("durationMs", Math.round((System.nanoTime() - startNanos) / 100_000.0) / 10.0);
            record.put("status", status);
            record.put("error", error);
            TestIo.clear();
            write(record);
        }
    }

    private List<String> stringifyList(List<?> values) {
        List<String> list = new ArrayList<>();
        for (Object value : values) {
            list.add(value == null ? "null" : String.valueOf(value));
        }
        return list;
    }

    private void write(Map<String, Object> record) {
        try {
            String line = MAPPER.writeValueAsString(record) + System.lineSeparator();
            synchronized (lock) {
                if (outputFile.getParent() != null) {
                    Files.createDirectories(outputFile.getParent());
                }
                Files.write(outputFile, line.getBytes(StandardCharsets.UTF_8), StandardOpenOption.CREATE,
                        StandardOpenOption.APPEND);
            }
        } catch (IOException e) {
            System.err.println("[TestIoExtension] 写入输入输出记录失败: " + e.getMessage());
        }
    }
}
