package com.drizzlepal.domains.content.infrastructure.port;

import java.util.function.Supplier;

import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;

import com.drizzlepal.domains.common.application.port.TransactionPort;

@Component
public class SpringTransactionPort implements TransactionPort {

    private final TransactionTemplate readWrite;
    private final TransactionTemplate readOnly;
    private final TransactionTemplate requiresNew;

    public SpringTransactionPort(PlatformTransactionManager tm) {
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
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    action.run();
                }
            });
        } else {
            action.run(); // 没有事务时直接执行
        }
    }
}