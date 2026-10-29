package com.drizzlepal.domains.agentic.infrastructure.controller.request;

/** 发送消息请求。 */
public class SendMessageRequest {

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
