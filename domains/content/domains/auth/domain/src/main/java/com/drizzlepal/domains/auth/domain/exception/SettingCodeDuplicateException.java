package com.drizzlepal.domains.auth.domain.exception;

import com.drizzlepal.domains.common.domain.exception.DomainException;

/** 设置项编码重复异常。 */
public class SettingCodeDuplicateException extends DomainException {

    public SettingCodeDuplicateException(String code) {
        super("设置项编码已存在: " + code);
    }

}
