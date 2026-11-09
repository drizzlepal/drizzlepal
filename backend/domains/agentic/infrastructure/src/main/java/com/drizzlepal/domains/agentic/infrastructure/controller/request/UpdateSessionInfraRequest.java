package com.drizzlepal.domains.agentic.infrastructure.controller.request;

import com.drizzlepal.domains.common.infrastructure.controller.request.InfrastructureRequest;

/** 更新会话请求。 */
public class UpdateSessionInfraRequest implements InfrastructureRequest {

    /** 会话标题。 */
    private String title;

    /** 模型名称。 */
    private String model;

    /** 获取会话标题。 */
    public String getTitle() {
        return title;
    }

    /** 设置会话标题。 */
    public void setTitle(String title) {
        this.title = title;
    }

    /** 获取模型名称。 */
    public String getModel() {
        return model;
    }

    /** 设置模型名称。 */
    public void setModel(String model) {
        this.model = model;
    }
}
