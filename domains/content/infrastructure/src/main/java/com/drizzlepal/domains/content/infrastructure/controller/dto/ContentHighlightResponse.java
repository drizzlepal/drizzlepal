package com.drizzlepal.domains.content.infrastructure.controller.dto;

import com.drizzlepal.domains.common.infrastructure.controller.dto.InfrastructureResponse;

public class ContentHighlightResponse implements InfrastructureResponse {

    private final String title;

    private final String summary;

    private final String body;

    public ContentHighlightResponse(String title, String summary, String body) {
        this.title = title;
        this.summary = summary;
        this.body = body;
    }

    public String getTitle() {
        return title;
    }

    public String getSummary() {
        return summary;
    }

    public String getBody() {
        return body;
    }

}
