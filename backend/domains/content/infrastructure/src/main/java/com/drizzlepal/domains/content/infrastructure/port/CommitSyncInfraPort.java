package com.drizzlepal.domains.content.infrastructure.port;

import com.drizzlepal.domains.common.infrastructure.port.InfrastructurePort;
import org.springframework.transaction.support.TransactionSynchronization;

public class CommitSyncInfraPort implements TransactionSynchronization, InfrastructurePort {

    /** 事务提交后执行的动作。 */
    private final Runnable action;

    CommitSyncInfraPort(Runnable action) {
        this.action = action;
    }

    /** 事务提交后回调。 */
    public void afterCommit() {
        action.run();
    }

    /** 事务完成后回调。 */
    public void afterCompletion(int status) {}

    /** 事务提交前回调。 */
    public void beforeCommit() {}

    /** 事务完成前回调。 */
    public void beforeCompletion() {}
}
