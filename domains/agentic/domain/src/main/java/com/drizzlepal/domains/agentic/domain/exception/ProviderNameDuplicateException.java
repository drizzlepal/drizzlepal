package com.drizzlepal.domains.agentic.domain.exception;

import com.drizzlepal.domains.common.domain.exception.DomainException;

/** 提供商名称重复异常。 */
public class ProviderNameDuplicateException extends DomainException {

    public ProviderNameDuplicateException(String name) {
        super("提供商名称已存在: " + name);
    }
}