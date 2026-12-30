package com.drizzlepal.domains.canvas.domain.model.aggregate;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.canvas.domain.exception.CanvasVersionConflictExceptionDomainException;
import com.drizzlepal.domains.canvas.domain.model.valueobject.CanvasIdDomainValueObj;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** 共享画布聚合单测：默认值、内容写入与乐观锁。 */
class CanvasDomainAggregateTest {

    @Test
    void constructor_shouldApplyDefaults() {
        CanvasDomainAggregate canvas = new CanvasDomainAggregate(new CanvasIdDomainValueObj("shared"), null, 0L);

        TestIo.input("sceneJson", null);
        TestIo.output("sceneJson", canvas.getSceneJson());
        assertEquals("{}", canvas.getSceneJson());
        assertEquals(1L, canvas.getVersion());
        assertEquals("shared", canvas.getId().getValue());
    }

    @Test
    void constructor_nullId_shouldThrow() {
        TestIo.input("id", null);
        NullPointerException ex = assertThrows(NullPointerException.class,
                () -> new CanvasDomainAggregate(null, "{}", 1L));
        TestIo.output("message", ex.getMessage());
        assertEquals("画布标识不能为空", ex.getMessage());
    }

    @Test
    void updateScene_shouldUpdateContentAndIncrementVersion() {
        CanvasDomainAggregate canvas = canvas();

        canvas.updateScene("{\"items\":[1]}", 3L);

        TestIo.input("expectedVersion", 3L);
        TestIo.output("version", canvas.getVersion());
        assertEquals("{\"items\":[1]}", canvas.getSceneJson());
        assertEquals(4L, canvas.getVersion());
        canvas.updateScene(null, 4L);
        assertEquals("{}", canvas.getSceneJson());
        assertEquals(5L, canvas.getVersion());
    }

    @Test
    void updateScene_versionMismatch_shouldThrowConflict() {
        CanvasDomainAggregate canvas = canvas();

        TestIo.input("expectedVersion", 9L);
        CanvasVersionConflictExceptionDomainException ex = assertThrows(
                CanvasVersionConflictExceptionDomainException.class,
                () -> canvas.updateScene("{}", 9L));
        TestIo.output("message", ex.getMessage());
        assertEquals("画布版本冲突: shared，期望版本 9，当前版本 3", ex.getMessage());
    }

    private CanvasDomainAggregate canvas() {
        return new CanvasDomainAggregate(new CanvasIdDomainValueObj("shared"), "{}", 3L);
    }

}
