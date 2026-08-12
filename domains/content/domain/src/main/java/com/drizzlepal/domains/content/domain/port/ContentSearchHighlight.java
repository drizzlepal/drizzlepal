package com.drizzlepal.domains.content.domain.port;

/** 内容全文检索高亮片段。 */
public final class ContentSearchHighlight {

    private final String title;

    private final String summary;

    private final String body;

    public ContentSearchHighlight(String title, String summary, String body) {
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
