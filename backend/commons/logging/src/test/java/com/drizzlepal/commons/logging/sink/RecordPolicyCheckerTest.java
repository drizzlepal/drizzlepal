package com.drizzlepal.commons.logging.sink;

import org.aspectj.lang.Signature;
import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.logging.annotation.TraceLog;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * {@link RecordPolicyChecker} 单元测试：验证操作审计记录策略检查逻辑。
 */
class RecordPolicyCheckerTest {

    private static Signature mockSignature(String path) {
        Signature signature = mock(Signature.class);
        when(signature.toLongString()).thenReturn(path);
        return signature;
    }

    @Test
    void shouldRecord_annotationNull_shouldReturnTrue() {
        RecordPolicyChecker checker = new RecordPolicyChecker();
        assertTrue(checker.shouldRecord(null, mockSignature("com.test.Service#method")));
    }

    @Test
    void shouldRecord_always_shouldReturnTrue() {
        RecordPolicyChecker checker = new RecordPolicyChecker();
        TraceLog annotation = mock(TraceLog.class);
        when(annotation.recordPolicy()).thenReturn(RecordPolicy.ALWAYS);
        assertTrue(checker.shouldRecord(annotation, mockSignature("com.test.Service#method")));
    }

    @Test
    void shouldRecord_never_shouldReturnFalse() {
        RecordPolicyChecker checker = new RecordPolicyChecker();
        TraceLog annotation = mock(TraceLog.class);
        when(annotation.recordPolicy()).thenReturn(RecordPolicy.NEVER);
        assertFalse(checker.shouldRecord(annotation, mockSignature("com.test.Service#method")));
    }

    @Test
    void shouldRecord_rateLimit_firstCall_shouldReturnTrue() {
        RecordPolicyChecker checker = new RecordPolicyChecker();
        TraceLog annotation = mock(TraceLog.class);
        when(annotation.recordPolicy()).thenReturn(RecordPolicy.RATE_LIMIT);
        when(annotation.rateLimitIntervalMs()).thenReturn(60_000L);
        assertTrue(checker.shouldRecord(annotation, mockSignature("com.test.Service#method")));
    }

    @Test
    void shouldRecord_rateLimit_withinInterval_shouldReturnFalse() {
        RecordPolicyChecker checker = new RecordPolicyChecker();
        TraceLog annotation = mock(TraceLog.class);
        when(annotation.recordPolicy()).thenReturn(RecordPolicy.RATE_LIMIT);
        when(annotation.rateLimitIntervalMs()).thenReturn(60_000L);
        String path = "com.test.Service#method";
        checker.shouldRecord(annotation, mockSignature(path));
        assertFalse(checker.shouldRecord(annotation, mockSignature(path)));
    }

    @Test
    void shouldRecord_rateLimit_afterInterval_shouldReturnTrue() throws InterruptedException {
        RecordPolicyChecker checker = new RecordPolicyChecker();
        TraceLog annotation = mock(TraceLog.class);
        when(annotation.recordPolicy()).thenReturn(RecordPolicy.RATE_LIMIT);
        when(annotation.rateLimitIntervalMs()).thenReturn(50L);
        String path = "com.test.Service#method";
        checker.shouldRecord(annotation, mockSignature(path));
        Thread.sleep(60);
        assertTrue(checker.shouldRecord(annotation, mockSignature(path)));
    }
}
