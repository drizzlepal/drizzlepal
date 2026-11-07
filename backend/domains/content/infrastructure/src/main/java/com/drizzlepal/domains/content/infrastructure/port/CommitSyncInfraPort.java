package com.drizzlepal.domains.content.infrastructure.port;

import com.drizzlepal.domains.common.infrastructure.port.InfrastructurePort;
import org.springframework.transaction.support.TransactionSynchronization;

public class CommitSyncInfraPort implements TransactionSynchronization, InfrastructurePort {

    /** 事务提交后执行的动作。 */
    private final Runnable action;

    CommitSyncInfraPort(Runnable action) {
        this.action = action;
    }

    public void afterCommit() {
        action.run();
    }

    public void afterCompletion(int status) {}

    public void beforeCommit() {}

    public void beforeCompletion() {}
}
