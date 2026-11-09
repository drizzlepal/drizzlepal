package com.drizzlepal.domains.agentic.infrastructure.controller.request;

import com.drizzlepal.domains.common.infrastructure.controller.request.InfrastructureRequest;

/** 发送消息请求。 */
public class SendMessageInfraRequest implements InfrastructureRequest {

    /** 关联的提供商 ID。 */
    private String providerId;

    /** 模型名称。 */
    private String model;

    /** 消息内容。 */
    private String content;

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

    /** 获取消息内容。 */
    public String getContent() {
        return content;
    }

    /** 设置消息内容。 */
    public void setContent(String content) {
        this.content = content;
    }
}
