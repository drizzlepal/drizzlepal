package com.drizzlepal.commons.logging;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

/**
 * {@link TraceId} 工具类测试：覆盖生成、设置/读取/清理、上下文包装与恢复行为。
 */
class TraceIdTest {

    @AfterEach
    void tearDown() {
        TraceId.clear();
    }

    @Test
    void shouldGenerateCompactUuid() {
        String traceId = TraceId.generate();
        TestIo.input("length", 32);
        TestIo.output("traceId", traceId);
        assertNotNull(traceId, "traceId 不应为空");
        assertEquals(32, traceId.length(), "traceId 应为 32 位无连字符 UUID");
        assertTrue(traceId.matches("[0-9a-f]{32}"), "traceId 应为 32 位十六进制: " + traceId);
    }

    @Test
    void shouldPutGetClearRoundtrip() {
        TraceId.put("abc123");
        TestIo.input("traceId", "abc123");
        TestIo.output("getAfterPut", TraceId.get());
        TestIo.output("getAfterClear", TraceId.get());
        assertEquals("abc123", TraceId.get(), "put 后应能读取到 traceId");
        TraceId.clear();
        assertNull(TraceId.get(), "clear 后应读取不到 traceId");
    }

    @Test
    void shouldIgnoreBlankPut() {
        TraceId.put("  ");
        TestIo.input("traceId", "  ");
        TestIo.output("getAfterBlankPut", TraceId.get());
        assertNull(TraceId.get(), "空白 traceId 不应写入 MDC");
    }

    @Test
    void shouldReuseExistingTraceIdOnGetOrCreate() {
        TraceId.put("existing");
        String created = TraceId.getOrCreate();
        TestIo.input("existing", "existing");
        TestIo.output("getOrCreate", created);
        assertEquals("existing", created, "已存在 traceId 时不应重新生成");
    }

    @Test
    void shouldGenerateWhenAbsentOnGetOrCreate() {
        String created = TraceId.getOrCreate();
        TestIo.input("existing", (Object) null);
        TestIo.output("getOrCreate", created);
        assertNotNull(created, "无 traceId 时应自动生成");
        assertEquals(32, created.length(), "自动生成应为 32 位");
        assertEquals(created, TraceId.get(), "生成的 traceId 应写入 MDC");
    }

    @Test
    void shouldPreferCandidateOnGetOrCreate() {
        String used = TraceId.getOrCreate("incoming-id");
        TestIo.input("candidate", "incoming-id");
        TestIo.output("used", used);
        assertEquals("incoming-id", used, "应优先使用候选 traceId");
    }

    @Test
    void shouldRestorePreviousTraceIdAfterWithTraceId() {
        TraceId.put("before");
        TraceId.withTraceId("inner", () -> {
            TestIo.output("inside", TraceId.get());
            assertEquals("inner", TraceId.get(), "包装执行期间应使用指定 traceId");
        });
        TestIo.output("after", TraceId.get());
        assertEquals("before", TraceId.get(), "执行结束后应恢复原 traceId");
    }

    @Test
    void shouldClearWhenNoPreviousTraceId() {
        TraceId.withTraceId("inner", () -> {
            TestIo.output("inside", TraceId.get());
            assertEquals("inner", TraceId.get(), "包装执行期间应使用指定 traceId");
        });
        TestIo.output("after", TraceId.get());
        assertNull(TraceId.get(), "调用前无 traceId 时，结束后应清空");
    }

}
