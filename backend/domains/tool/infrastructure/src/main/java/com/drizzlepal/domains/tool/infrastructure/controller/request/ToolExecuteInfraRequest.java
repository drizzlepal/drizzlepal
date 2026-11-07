package com.drizzlepal.domains.tool.infrastructure.controller.request;

import com.drizzlepal.domains.common.infrastructure.controller.request.InfrastructureRequest;

import java.util.Map;

import jakarta.validation.constraints.NotBlank;

public class ToolExecuteInfraRequest implements InfrastructureRequest {

    /** 工具编码。 */
    @NotBlank(message = "工具编码不能为空")
    private String code;

    /** 执行参数映射。 */
    private Map<String, Object> params;

    public ToolExecuteInfraRequest() {}

    public ToolExecuteInfraRequest(String code, Map<String, Object> params) {
        this.code = code;
        this.params = params;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public Map<String, Object> getParams() {
        return params;
    }

    public void setParams(Map<String, Object> params) {
        this.params = params;
    }

}
