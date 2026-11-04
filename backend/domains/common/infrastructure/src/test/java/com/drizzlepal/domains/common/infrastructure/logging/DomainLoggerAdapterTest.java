package com.drizzlepal.domains.common.infrastructure.logging;

import java.util.Map;

import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.mockito.Mockito;

import com.drizzlepal.commons.logging.LogUtils;
import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.common.infrastructure.config.DomainLoggerAdapter;

/**
 * {@link DomainLoggerAdapter} 单测：验证 8 个端口方法均正确委托到 {@link LogUtils} 对应方法。
 */
class DomainLoggerAdapterTest {

    private final DomainLoggerAdapter adapter = new DomainLoggerAdapter();

    @Test
    void delegatesOperationMethods() {
        TestIo.input("method", "operation(String)");

        Throwable throwable = new IllegalStateException("boom");
        try (MockedStatic<LogUtils> logUtils = Mockito.mockStatic(LogUtils.class)) {
            adapter.trace(100L, "op-%s", Map.of("key", "value"));
            logUtils.verify(() -> LogUtils.trace(100L, c -> {}));

            adapter.error(throwable, "op-th-%s", 2);
            logUtils.verify(() -> LogUtils.error(throwable, "op-th-%s", 2));
        }

        TestIo.output("delegated", "operation verified");
    }

    @Test
    void delegatesAuditAndPlainMethods() {
        TestIo.input("method", "audit/debug/info/warn");

        try (MockedStatic<LogUtils> logUtils = Mockito.mockStatic(LogUtils.class)) {
            adapter.audit("audit-%s", 3);
            logUtils.verify(() -> LogUtils.audit("audit-%s", 3));

            adapter.debug("debug-%s", 4);
            logUtils.verify(() -> LogUtils.debug("debug-%s", 4));

            adapter.info("info-%s", 5);
            logUtils.verify(() -> LogUtils.info("info-%s", 5));

            adapter.warn("warn-%s", 6);
            logUtils.verify(() -> LogUtils.warn("warn-%s", 6));
        }

        TestIo.output("delegated", "audit/debug/info/warn verified");
    }

    @Test
    void delegatesErrorMethods() {
        TestIo.input("method", "error(String)/error(Throwable,String)");

        Throwable throwable = new IllegalStateException("boom");
        try (MockedStatic<LogUtils> logUtils = Mockito.mockStatic(LogUtils.class)) {
            adapter.error("error-%s", 7);
            logUtils.verify(() -> LogUtils.error("error-%s", 7));

            adapter.error(throwable, "error-th-%s", 8);
            logUtils.verify(() -> LogUtils.error(throwable, "error-th-%s", 8));
        }

        TestIo.output("delegated", "error methods verified");
    }

}
