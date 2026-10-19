package com.drizzlepal.domains.workflow.infrastructure.run;

import java.util.concurrent.atomic.AtomicInteger;

import com.drizzlepal.domains.workflow.domain.model.WorkflowEdgeSpec;

/**
 * 回边运行时状态。
 */
class BackEdge {

    /** 回边对应的图边定义。 */
    final WorkflowEdgeSpec edge;
    /** 回边的循环控制配置（次数/时长上限）。 */
    final WorkflowEdgeSpec.LoopControl loopControl;
    /** 已迭代次数计数器。 */
    final AtomicInteger iterationCount = new AtomicInteger(0);
    /** 回边首次进入时间（毫秒），用于墙钟超时判断。 */
    final long startTimeMs = System.currentTimeMillis();

    /**
     * 包装一条回边并初始化运行时计数状态。
     *
     * @param edge 回边
     */
    BackEdge(WorkflowEdgeSpec edge) {
        this.edge = edge;
        this.loopControl = edge.getLoopControl();
    }

    /**
     * 判断循环是否已耗尽（超过最大迭代次数或最大运行时长）。
     *
     * @return 已耗尽返回 true
     */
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

    /**
     * 尝试迭代一次：未耗尽则计数加一。
     *
     * @return 可继续迭代返回 true，已耗尽返回 false
     */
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
