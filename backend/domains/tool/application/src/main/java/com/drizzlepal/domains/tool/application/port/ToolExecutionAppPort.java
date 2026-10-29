package com.drizzlepal.domains.tool.application.port;

import java.util.Map;

import com.drizzlepal.domains.common.application.port.ApplicationPort;

/** 工具执行端口：按稳定编码路由到具体计算实现（由基础设施层适配实现）。 */
public interface ToolExecutionAppPort extends ApplicationPort {

    /**
     * 执行指定编码的工具计算。
     *
     * @param code
     *        工具编码
     * @param params
     *        输入参数（各工具自定义）
     * @return 输出结果（各工具自定义）
     */
    Map<String, Object> execute(String code, Map<String, Object> params);

}
