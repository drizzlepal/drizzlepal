package com.drizzlepal.domains.common.application.port;

import java.util.function.Supplier;

public interface TransactionPort extends ApplicationPort {

    /**
     * 执行读写事务（有返回值）。
     *
     * @param action 事务操作
     * @param <T>    返回类型
     * @return 操作结果
     */
    <T> T execute(Supplier<T> action);

    /**
     * 执行读写事务（无返回值）。
     *
     * @param action 事务操作
     */
    void execute(Runnable action);

    /**
     * 执行只读事务。
     *
     * @param action 事务操作
     * @param <T>    返回类型
     * @return 操作结果
     */
    <T> T executeReadOnly(Supplier<T> action);

    /**
     * 执行强制新事务（如审计日志，不随主事务回滚）。
     *
     * @param action 事务操作
     * @param <T>    返回类型
     * @return 操作结果
     */
    <T> T executeRequiresNew(Supplier<T> action);

    /**
     * 事务提交后再执行（发消息、发事件）。
     *
     * @param action 提交后操作
     */
    void afterCommit(Runnable action);
}