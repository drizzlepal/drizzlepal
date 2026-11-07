package com.drizzlepal.domains.agentic.infrastructure.controller.request;

import com.drizzlepal.domains.common.infrastructure.controller.request.InfrastructureRequest;

/** 更新会话请求。 */
public class UpdateSessionInfraRequest implements InfrastructureRequest {

    /** 会话标题。 */
    private String title;

    /** 模型名称。 */
    private String model;

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getModel() {
        return model;
    }

    public void setModel(String model) {
        this.model = model;
    }
}
