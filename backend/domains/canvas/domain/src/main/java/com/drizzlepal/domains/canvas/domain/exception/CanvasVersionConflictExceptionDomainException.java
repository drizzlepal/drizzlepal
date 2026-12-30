package com.drizzlepal.domains.canvas.domain.exception;

import com.drizzlepal.domains.common.domain.exception.DomainException;

/** 画布版本冲突异常。 */
public class CanvasVersionConflictExceptionDomainException extends DomainException {

    /**
     * 构造画布版本冲突异常。
     *
     * @param canvasId        画布 ID
     * @param expectedVersion 期望版本
     * @param currentVersion  当前版本
     */
    public CanvasVersionConflictExceptionDomainException(String canvasId, long expectedVersion,
            long currentVersion) {
        super("画布版本冲突: " + canvasId + "，期望版本 " + expectedVersion + "，当前版本 " + currentVersion);
    }

}
