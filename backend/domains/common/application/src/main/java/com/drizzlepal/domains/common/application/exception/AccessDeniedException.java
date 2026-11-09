package com.drizzlepal.domains.common.application.exception;

/** 访问被拒绝异常。 */
public class AccessDeniedException extends ApplicationException {

    /**
     * 构造访问被拒绝异常。
     *
     * @param message 异常消息
     */
    public AccessDeniedException(String message) {
        super(message);
    }

}
