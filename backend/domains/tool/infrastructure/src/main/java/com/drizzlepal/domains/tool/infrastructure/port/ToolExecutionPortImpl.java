package com.drizzlepal.domains.tool.infrastructure.port;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Component;

import com.drizzlepal.domains.tool.application.port.ToolExecutionPort;
import com.drizzlepal.domains.tool.application.port.ToolExecutor;
import com.drizzlepal.domains.tool.domain.exception.ToolCodeNotFoundException;

/** 工具执行端口实现：按稳定编码路由到具体执行器。 */
@Component
public class ToolExecutionPortImpl implements ToolExecutionPort {

    private final Map<String, ToolExecutor> executors = new HashMap<>();

    /**
     * 构造工具执行端口实现，收集全部执行器并按编码索引。
     *
     * @param executorList 全部工具执行器
     */
    public ToolExecutionPortImpl(List<ToolExecutor> executorList) {
        for (ToolExecutor executor : executorList) {
            executors.put(executor.code(), executor);
        }
    }

    @Override
    public Map<String, Object> execute(String code, Map<String, Object> params) {
        ToolExecutor executor = executors.get(code);
        if (executor == null) {
            throw new ToolCodeNotFoundException(code);
        }
        return executor.execute(params == null ? Map.of() : params);
    }

}
