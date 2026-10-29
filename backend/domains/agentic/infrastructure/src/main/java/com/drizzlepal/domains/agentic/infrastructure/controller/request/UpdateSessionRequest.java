package com.drizzlepal.domains.agentic.infrastructure.controller.request;

/** 更新会话请求。 */
public class UpdateSessionRequest {

    private String title;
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
