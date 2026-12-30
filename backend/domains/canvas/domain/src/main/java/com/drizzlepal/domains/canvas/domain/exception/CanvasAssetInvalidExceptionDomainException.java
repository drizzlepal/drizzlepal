package com.drizzlepal.domains.canvas.domain.exception;

import com.drizzlepal.domains.common.domain.exception.DomainException;

/** 画布资产非法异常。 */
public class CanvasAssetInvalidExceptionDomainException extends DomainException {

    /**
     * 构造画布资产非法异常。
     *
     * @param message 错误消息
     */
    public CanvasAssetInvalidExceptionDomainException(String message) {
        super(message);
    }

}
