package com.drizzlepal.domains.tool.infrastructure.port;

import com.drizzlepal.domains.common.infrastructure.port.InfrastructurePort;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Component;

import com.drizzlepal.domains.tool.application.port.ToolExecutionAppPort;
import com.drizzlepal.domains.tool.application.port.ToolExecutorAppPort;
import com.drizzlepal.domains.tool.domain.exception.ToolCodeNotFoundExceptionDomainException;

/** 工具执行端口实现：按稳定编码路由到具体执行器。 */
@Component
public class ToolExecutionInfraPort implements ToolExecutionAppPort, InfrastructurePort {

    /** 按工具编码索引的执行器映射。 */
    private final Map<String, ToolExecutorAppPort> executors = new HashMap<>();

    /**
     * 构造工具执行端口实现，收集全部执行器并按编码索引。
     *
     * @param executorList
     *        全部工具执行器
     */
    public ToolExecutionInfraPort(List<ToolExecutorAppPort> executorList) {
        for (ToolExecutorAppPort executor : executorList) {
            executors.put(executor.code(), executor);
        }
    }

    @Override
    public Map<String, Object> execute(String code, Map<String, Object> params) {
        ToolExecutorAppPort executor = executors.get(code);
        if (executor == null) {
            throw new ToolCodeNotFoundExceptionDomainException(code);
        }
        return executor.execute(params == null ? Map.of() : params);
    }

}
