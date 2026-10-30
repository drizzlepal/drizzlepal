package com.drizzlepal.domains.auth.domain.port;

import com.drizzlepal.domains.common.domain.port.DomainPort;

/**
 * 表行流式读取回调：导出时逐行消费，避免整表结果集一次性驻留内存。
 */
@FunctionalInterface
public interface RowConsumerDomainPort extends DomainPort {

    /**
     * 消费一行数据。
     *
     * @param row
     *        一行各列的值，列顺序与表元数据的列顺序一致
     */
    void accept(Object[] row);

}
