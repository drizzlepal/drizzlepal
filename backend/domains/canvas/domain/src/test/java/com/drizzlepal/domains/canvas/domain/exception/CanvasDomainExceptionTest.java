package com.drizzlepal.domains.canvas.domain.exception;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** 画布领域异常单测。 */
class CanvasDomainExceptionTest {

    @Test
    void exceptions_shouldCarryMessages() {
        CanvasNotFoundExceptionDomainException notFound = new CanvasNotFoundExceptionDomainException("shared");
        CanvasAssetNotFoundExceptionDomainException assetNotFound = new CanvasAssetNotFoundExceptionDomainException(
                "asset-1");
        CanvasAssetInvalidExceptionDomainException invalid = new CanvasAssetInvalidExceptionDomainException("非法");
        CanvasVersionConflictExceptionDomainException conflict = new CanvasVersionConflictExceptionDomainException(
                "shared", 1L, 2L);

        TestIo.input("canvasId", "shared");
        TestIo.output("message", notFound.getMessage());
        assertEquals("画布不存在: shared", notFound.getMessage());
        assertEquals("画布资产不存在: asset-1", assetNotFound.getMessage());
        assertEquals("非法", invalid.getMessage());
        assertEquals("画布版本冲突: shared，期望版本 1，当前版本 2", conflict.getMessage());
    }

}
