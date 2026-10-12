package com.drizzlepal.domains.workflow.infrastructure.run;

import java.util.concurrent.atomic.AtomicInteger;

import com.drizzlepal.domains.workflow.domain.model.WorkflowEdgeSpec;

/**
 * 回边运行时状态。
 */
class BackEdge {

    final WorkflowEdgeSpec edge;
    final WorkflowEdgeSpec.LoopControl loopControl;
    final AtomicInteger iterationCount = new AtomicInteger(0);
    final long startTimeMs = System.currentTimeMillis();

    BackEdge(WorkflowEdgeSpec edge) {
        this.edge = edge;
        this.loopControl = edge.getLoopControl();
    }

    boolean isExhausted() {
        if (loopControl.maxIterations() != null && iterationCount.get() >= loopControl.maxIterations()) {
            return true;
        }
        if (loopControl.maxWallClockSeconds() != null) {
            long elapsed = (System.currentTimeMillis() - startTimeMs) / 1000;
            if (elapsed >= loopControl.maxWallClockSeconds()) {
                return true;
            }
        }
        return false;
    }

    boolean tryIncrement() {
        if (isExhausted()) {
            return false;
        }
        iterationCount.incrementAndGet();
        return true;
    }

    int getIterationCount() {
        return iterationCount.get();
    }
}
