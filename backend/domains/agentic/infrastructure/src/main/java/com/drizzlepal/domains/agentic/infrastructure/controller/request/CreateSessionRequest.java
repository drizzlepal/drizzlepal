package com.drizzlepal.domains.agentic.infrastructure.controller.request;

/** 创建会话请求。 */
public class CreateSessionRequest {

    private String title;
    private String providerId;
    private String model;

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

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
}
