package com.drizzlepal.domains.auth.domain.exception;

import com.drizzlepal.domains.common.domain.exception.DomainException;

/** 设置项编码重复异常。 */
public class SettingCodeDuplicateExceptionDomainException extends DomainException {

    /**
     * 构造设置项编码重复异常。
     *
     * @param code 设置项编码
     */
    public SettingCodeDuplicateExceptionDomainException(String code) {
        super("设置项编码已存在: " + code);
    }

}
