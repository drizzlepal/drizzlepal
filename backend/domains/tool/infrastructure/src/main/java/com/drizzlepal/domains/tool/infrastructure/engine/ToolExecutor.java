package com.drizzlepal.domains.tool.infrastructure.engine;

import java.util.Map;

/** 工具执行器：实现某一稳定编码的实际计算。 */
public interface ToolExecutor {

    /**
     * 该执行器负责的工具编码。
     *
     * @return 工具编码
     */
    String code();

    /**
     * 执行计算。
     *
     * @param params
     *        输入参数
     * @return 输出结果
     */
    Map<String, Object> execute(Map<String, Object> params);

}
