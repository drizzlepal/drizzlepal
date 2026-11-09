package com.drizzlepal.domains.content.domain.model.valueobject;

import com.drizzlepal.domains.common.domain.model.valueobject.AbstractDomainValueObject;

/** 内容全文检索高亮片段。 */
public final class ContentSearchHighlightDomainValueObj extends AbstractDomainValueObject {

    /**
     * 标题高亮
     */
    private final String title;

    /**
     * 摘要高亮
     */
    private final String summary;

    /**
     * 正文高亮
     */
    private final String body;

    /**
     * 附件文本高亮
     */
    private final String attachmentText;

    /**
     * 构造检索高亮片段。
     *
     * @param title
     *        标题高亮
     * @param summary
     *        摘要高亮
     * @param body
     *        正文高亮
     * @param attachmentText
     *        附件文本高亮
     */
    public ContentSearchHighlightDomainValueObj(String title, String summary, String body, String attachmentText) {
        this.title = title;
        this.summary = summary;
        this.body = body;
        this.attachmentText = attachmentText;
    }

    /** 获取标题高亮。 */
    public String getTitle() {
        return title;
    }

    /** 获取摘要高亮。 */
    public String getSummary() {
        return summary;
    }

    /** 获取正文高亮。 */
    public String getBody() {
        return body;
    }

    /** 获取附件文本高亮。 */
    public String getAttachmentText() {
        return attachmentText;
    }

}
