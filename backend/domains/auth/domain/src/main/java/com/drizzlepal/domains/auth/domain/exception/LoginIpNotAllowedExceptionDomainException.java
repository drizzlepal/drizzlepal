package com.drizzlepal.domains.auth.domain.exception;

import com.drizzlepal.domains.common.domain.exception.DomainException;

/**
 * 登录 IP 不在白名单内异常。
 */
public class LoginIpNotAllowedExceptionDomainException extends DomainException {

    /**
     * 构造登录 IP 被拒绝异常。
     *
     * @param message 异常消息（包含被拒绝的客户端 IP）
     */
    public LoginIpNotAllowedExceptionDomainException(String message) {
        super(message);
    }

}
