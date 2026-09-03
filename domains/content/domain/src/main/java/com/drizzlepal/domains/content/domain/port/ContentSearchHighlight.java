package com.drizzlepal.domains.content.domain.port;

import com.drizzlepal.domains.common.domain.model.valueobject.AbstractDomainValueObject;

/** 内容全文检索高亮片段。 */
public final class ContentSearchHighlight extends AbstractDomainValueObject {

    private final String title;

    private final String summary;

    private final String body;

    private final String attachmentText;

    public ContentSearchHighlight(String title, String summary, String body, String attachmentText) {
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
