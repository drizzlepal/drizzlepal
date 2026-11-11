package com.drizzlepal.commons.logging;

import org.junit.jupiter.api.Test;
import org.slf4j.Marker;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@link LogMarkers} 单元测试：验证日志分类 Marker 常量与判断方法。
 */
class LogMarkersTest {

    @Test
    void traceMarker_shouldHaveName() {
        assertNotNull(LogMarkers.TRACE);
        assertEquals("TRACE", LogMarkers.TRACE_NAME);
    }

    @Test
    void auditMarker_shouldHaveName() {
        assertNotNull(LogMarkers.AUDIT);
        assertEquals("AUDIT", LogMarkers.AUDIT_NAME);
    }

    @Test
    void isKnownCategory_shouldReturnTrueForKnown() {
        assertTrue(LogMarkers.isKnownCategory("TRACE"));
        assertTrue(LogMarkers.isKnownCategory("AUDIT"));
    }

    @Test
    void isKnownCategory_shouldReturnFalseForUnknown() {
        assertFalse(LogMarkers.isKnownCategory("UNKNOWN"));
        assertFalse(LogMarkers.isKnownCategory(""));
    }

    @Test
    void category_shouldCreateMarker() {
        Marker marker = LogMarkers.category("CUSTOM");
        assertNotNull(marker);
        assertEquals("CUSTOM", marker.getName());
    }
}
