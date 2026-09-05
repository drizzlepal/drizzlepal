package com.drizzlepal.domains.taskcenter.application.port;

import java.util.Set;

/** 任务处理器注册表。 */
public interface TaskHandlerRegistry {

    TaskHandler getRequired(String name);

    Set<String> names();

}
