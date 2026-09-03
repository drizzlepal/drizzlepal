package com.drizzlepal.domains.content.application.result;

import com.drizzlepal.domains.common.application.result.AbstractApplicationResult;

/** 内容全文检索高亮结果。 */
public class ContentHighlightResult extends AbstractApplicationResult {

    private final String title;

    private final String summary;

    private final String body;

    private final String attachmentText;

    public ContentHighlightResult(String title, String summary, String body, String attachmentText) {
        this.title = title;
        this.summary = summary;
        this.body = body;
        this.attachmentText = attachmentText;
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

    public String getAttachmentText() {
        return attachmentText;
    }

}
