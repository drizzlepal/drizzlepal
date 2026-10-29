package com.drizzlepal.domains.common.application.port;

import java.util.function.Supplier;

public interface TransactionPort extends ApplicationPort {

    <T> T execute(Supplier<T> action); // 读写事务，有返回值

    void execute(Runnable action); // 读写事务，无返回值

    <T> T executeReadOnly(Supplier<T> action); // 只读事务

    <T> T executeRequiresNew(Supplier<T> action); // 强制新事务（如审计日志，不随主事务回滚）

    void afterCommit(Runnable action); // 事务提交后再执行（发消息、发事件）
}