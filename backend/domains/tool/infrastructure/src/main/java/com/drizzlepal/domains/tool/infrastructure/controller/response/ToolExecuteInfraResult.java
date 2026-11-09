package com.drizzlepal.domains.tool.infrastructure.controller.response;

import com.drizzlepal.domains.common.infrastructure.controller.response.InfrastructureResponse;

import java.util.Map;

public class ToolExecuteInfraResult implements InfrastructureResponse {

    /** 工具编码。 */
    private String code;

    /** 执行结果映射。 */
    private Map<String, Object> result;

    /** 构造ToolExecuteInfraResult。 */
    public ToolExecuteInfraResult() {}

    /** 构造ToolExecuteInfraResult。 */
    public ToolExecuteInfraResult(String code, Map<String, Object> result) {
        this.code = code;
        this.result = result;
    }

    /** 获取工具编码。 */
    public String getCode() {
        return code;
    }

    /** 设置工具编码。 */
    public void setCode(String code) {
        this.code = code;
    }

    /** 获取执行结果映射。 */
    public Map<String, Object> getResult() {
        return result;
    }

    /** 设置执行结果映射。 */
    public void setResult(Map<String, Object> result) {
        this.result = result;
    }

}
