package com.drizzlepal.domains.canvas.domain.exception;

import com.drizzlepal.domains.common.domain.exception.DomainException;

/** 画布不存在异常。 */
public class CanvasNotFoundExceptionDomainException extends DomainException {

    /**
     * 构造画布不存在异常。
     *
     * @param canvasId 画布 ID
     */
    public CanvasNotFoundExceptionDomainException(String canvasId) {
        super("画布不存在: " + canvasId);
    }

}
