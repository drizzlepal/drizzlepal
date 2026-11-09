package com.drizzlepal.domains.agentic.infrastructure.controller.request;

import com.drizzlepal.domains.common.infrastructure.controller.request.InfrastructureRequest;

/** 创建会话请求。 */
public class CreateSessionInfraRequest implements InfrastructureRequest {

    /** 会话标题。 */
    private String title;

    /** 关联的提供商 ID。 */
    private String providerId;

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

    /** 获取关联的提供商 ID。 */
    public String getProviderId() {
        return providerId;
    }

    /** 设置关联的提供商 ID。 */
    public void setProviderId(String providerId) {
        this.providerId = providerId;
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
