package com.drizzlepal.domains.tool.infrastructure.controller.response;

import com.drizzlepal.domains.common.infrastructure.controller.response.InfrastructureResponse;

import java.util.Map;

public class ToolExecuteInfraResult implements InfrastructureResponse {

    /** 工具编码。 */
    private String code;

    /** 执行结果映射。 */
    private Map<String, Object> result;

    public ToolExecuteInfraResult() {}

    public ToolExecuteInfraResult(String code, Map<String, Object> result) {
        this.code = code;
        this.result = result;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public Map<String, Object> getResult() {
        return result;
    }

    public void setResult(Map<String, Object> result) {
        this.result = result;
    }

}
