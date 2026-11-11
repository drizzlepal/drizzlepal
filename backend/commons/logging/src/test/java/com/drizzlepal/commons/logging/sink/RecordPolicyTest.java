package com.drizzlepal.commons.logging.sink;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * {@link RecordPolicy} 枚举单元测试。
 */
class RecordPolicyTest {

    @Test
    void values_shouldContainExpectedPolicies() {
        assertEquals(RecordPolicy.ALWAYS, RecordPolicy.valueOf("ALWAYS"));
        assertEquals(RecordPolicy.NEVER, RecordPolicy.valueOf("NEVER"));
        assertEquals(RecordPolicy.RATE_LIMIT, RecordPolicy.valueOf("RATE_LIMIT"));
    }

    @Test
    void name_shouldMatch() {
        assertEquals("ALWAYS", RecordPolicy.ALWAYS.name());
        assertEquals("NEVER", RecordPolicy.NEVER.name());
        assertEquals("RATE_LIMIT", RecordPolicy.RATE_LIMIT.name());
    }
}
