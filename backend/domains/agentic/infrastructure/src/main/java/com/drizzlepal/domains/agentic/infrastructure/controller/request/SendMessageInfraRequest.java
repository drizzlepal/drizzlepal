package com.drizzlepal.domains.agentic.infrastructure.controller.request;
import com.drizzlepal.domains.common.infrastructure.controller.request.InfrastructureRequest;

/** 发送消息请求。 */
public  class SendMessageInfraRequest implements InfrastructureRequest {

    private String providerId;
    private String model;
    private String content;

    public String getProviderId() {
        return providerId;
    }

    public void setProviderId(String providerId) {
        this.providerId = providerId;
    }

    public String getModel() {
        return model;
    }

    public void setModel(String model) {
        this.model = model;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }
}
