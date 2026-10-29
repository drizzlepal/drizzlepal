package com.drizzlepal.domains.tool.infrastructure.controller.response;

import java.util.Map;

public class ToolExecuteResponse {

    private String code;

    private Map<String, Object> result;

    public ToolExecuteResponse() {}

    public ToolExecuteResponse(String code, Map<String, Object> result) {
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
