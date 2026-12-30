package com.drizzlepal.domains.canvas.domain.exception;

import com.drizzlepal.domains.common.domain.exception.DomainException;

/** 画布资产不存在异常。 */
public class CanvasAssetNotFoundExceptionDomainException extends DomainException {

    /**
     * 构造画布资产不存在异常。
     *
     * @param assetId 资产 ID
     */
    public CanvasAssetNotFoundExceptionDomainException(String assetId) {
        super("画布资产不存在: " + assetId);
    }

}
