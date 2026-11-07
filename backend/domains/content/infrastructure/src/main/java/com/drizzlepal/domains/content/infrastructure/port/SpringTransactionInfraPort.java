package com.drizzlepal.domains.content.infrastructure.port;

import com.drizzlepal.domains.common.infrastructure.port.InfrastructurePort;

import java.util.function.Supplier;

import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;

import com.drizzlepal.domains.common.application.port.TransactionPort;

@Component
public class SpringTransactionInfraPort implements TransactionPort, InfrastructurePort {

    /** 读写事务模板。 */
    private final TransactionTemplate readWrite;
    /** 只读事务模板。 */
    private final TransactionTemplate readOnly;
    /** 新事务传播行为模板。 */
    private final TransactionTemplate requiresNew;

    /**
     * 构造 Spring 事务基础设施端口。
     *
     * @param tm 事务管理器
     */
    public SpringTransactionInfraPort(PlatformTransactionManager tm) {
        this.readWrite = new TransactionTemplate(tm);
        this.readOnly = new TransactionTemplate(tm);
        this.readOnly.setReadOnly(true);
        this.requiresNew = new TransactionTemplate(tm);
        this.requiresNew.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }

    @Override
    public <T> T execute(Supplier<T> action) {
        return readWrite.execute(s -> action.get());
    }

    @Override
    public void execute(Runnable action) {
        readWrite.executeWithoutResult(s -> action.run());
    }

    @Override
    public <T> T executeReadOnly(Supplier<T> action) {
        return readOnly.execute(s -> action.get());
    }

    @Override
    public <T> T executeRequiresNew(Supplier<T> action) {
        return requiresNew.execute(s -> action.get());
    }

    @Override
    public void afterCommit(Runnable action) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new CommitSyncInfraPort(action));
        } else {
            action.run(); // 没有事务时直接执行
        }
    }
}
