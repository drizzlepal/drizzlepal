package com.drizzlepal.domains.common.domain.exception;

/**
 * 非法状态迁移异常。
 *
 * <p>
 * 领域聚合根的状态机行为方法在检测到不允许的状态转移时抛出，例如已归档的内容不能再次发布、
 * 启用状态的角色不能再次启用等。{@link #getErrorCode()} 派生为 {@code IllegalStateTransition}。
 * </p>
 */
public class IllegalStateTransitionException extends DomainException {

    private static final long serialVersionUID = 1L;

    /**
     * 构造非法状态迁移异常。
     *
     * @param message 异常消息
     */
    public IllegalStateTransitionException(String message) {
        super(message);
    }

    /**
     * 构造非法状态迁移异常。
     *
     * @param message 异常消息
     * @param cause   根因异常
     */
    public IllegalStateTransitionException(String message, Throwable cause) {
        super(message, cause);
    }

}