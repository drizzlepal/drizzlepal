package com.drizzlepal.domains.tool.infrastructure.controller.request;

import java.util.Map;

import jakarta.validation.constraints.NotBlank;

public class ToolExecuteRequest {

    @NotBlank(message = "工具编码不能为空")
    private String code;

    private Map<String, Object> params;

    public ToolExecuteRequest() {}

    public ToolExecuteRequest(String code, Map<String, Object> params) {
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
