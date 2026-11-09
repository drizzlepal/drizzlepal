package com.drizzlepal.domains.agentic.domain.exception;

import com.drizzlepal.domains.common.domain.exception.DomainException;

/** 提供商名称重复异常。 */
public class ProviderNameDuplicateExceptionDomainException extends DomainException {

    /** 构造提供商名称重复异常。 */
    public ProviderNameDuplicateExceptionDomainException(String name) {
        super("提供商名称已存在: " + name);
    }
}