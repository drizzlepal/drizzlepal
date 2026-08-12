package com.drizzlepal.domains.content.application.result;

/** 内容全文检索高亮结果。 */
public class ContentHighlightResult {

    private final String title;

    private final String summary;

    private final String body;

    public ContentHighlightResult(String title, String summary, String body) {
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
