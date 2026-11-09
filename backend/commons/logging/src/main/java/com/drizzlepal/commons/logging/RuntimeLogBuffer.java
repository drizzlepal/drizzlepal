package com.drizzlepal.commons.logging;

public interface RuntimeLogBuffer {

    /**
     * 入队运行日志。
     *
     * @param runtimeLog 运行日志
     */
    void enqueueRuntime(RuntimeLog runtimeLog);

}
