package com.drizzlepal.domains.taskcenter.application.support;

import java.util.Map;
import java.util.Set;

import com.drizzlepal.domains.taskcenter.application.port.TaskHandler;
import com.drizzlepal.domains.taskcenter.application.port.TaskHandlerRegistry;

/** 默认任务处理器注册表。 */
public class DefaultTaskHandlerRegistry implements TaskHandlerRegistry {

    private final Map<String, TaskHandler> taskHandlerMap;

    public DefaultTaskHandlerRegistry(Map<String, TaskHandler> taskHandlerMap) {
        this.taskHandlerMap = taskHandlerMap;
    }

    @Override
    public TaskHandler getRequired(String name) {
        TaskHandler taskHandler = taskHandlerMap.get(name);
        if (taskHandler == null) {
            throw new IllegalArgumentException("任务处理器不存在: " + name);
        }
        return taskHandler;
    }

    @Override
    public Set<String> names() {
        return taskHandlerMap.keySet();
    }

}
