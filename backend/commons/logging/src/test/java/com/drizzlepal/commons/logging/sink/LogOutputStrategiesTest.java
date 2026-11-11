package com.drizzlepal.commons.logging.sink;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@link LogOutputStrategies} 单元测试：验证策略注册表的注册、注销与查找。
 */
class LogOutputStrategiesTest {

    private static class TestStrategy implements LogOutputStrategy {
        private final String name;

        TestStrategy(String name) {
            this.name = name;
        }

        @Override
        public String name() {
            return name;
        }

        @Override
        public void start(ch.qos.logback.core.Context context) {
        }

        @Override
        public void output(ch.qos.logback.classic.spi.ILoggingEvent event) {
        }
    }

    @BeforeEach
    void setUp() {
        // 清理注册表，避免跨测试干扰
        LogOutputStrategies.unregister("test-strategy");
        LogOutputStrategies.unregister("test-strategy-2");
    }

    @AfterEach
    void tearDown() {
        LogOutputStrategies.unregister("test-strategy");
        LogOutputStrategies.unregister("test-strategy-2");
    }

    @Test
    void register_and_find_shouldStoreAndRetrieve() {
        LogOutputStrategies.register(new TestStrategy("test-strategy"));
        Optional<List<LogOutputStrategy>> result = LogOutputStrategies.find("test-strategy");
        assertTrue(result.isPresent());
        assertEquals(1, result.get().size());
        assertEquals("test-strategy", result.get().get(0).name());
    }

    @Test
    void register_sameName_shouldAppend() {
        LogOutputStrategies.register(new TestStrategy("test-strategy"));
        LogOutputStrategies.register(new TestStrategy("test-strategy"));
        Optional<List<LogOutputStrategy>> result = LogOutputStrategies.find("test-strategy");
        assertTrue(result.isPresent());
        assertEquals(2, result.get().size());
    }

    @Test
    void unregister_shouldRemove() {
        LogOutputStrategies.register(new TestStrategy("test-strategy"));
        assertTrue(LogOutputStrategies.unregister("test-strategy"));
        assertFalse(LogOutputStrategies.find("test-strategy").isPresent());
        assertFalse(LogOutputStrategies.unregister("test-strategy"));
    }

    @Test
    void find_nullOrEmpty_shouldReturnEmpty() {
        assertFalse(LogOutputStrategies.find(null).isPresent());
        assertFalse(LogOutputStrategies.find("").isPresent());
        assertFalse(LogOutputStrategies.find("   ").isPresent());
    }

    @Test
    void register_null_shouldNotThrow() {
        LogOutputStrategies.register(null);
        assertFalse(LogOutputStrategies.find("test-strategy").isPresent());
    }
}
