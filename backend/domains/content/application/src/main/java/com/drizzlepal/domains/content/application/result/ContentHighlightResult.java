package com.drizzlepal.domains.content.application.result;

/** 内容全文检索高亮结果。 */
public class ContentHighlightResult {

    private final String title;

    private final String summary;

    private final String body;

    private final String attachmentText;

    /**
     * 构造内容全文检索高亮结果。
     *
     * @param title          标题高亮
     * @param summary        摘要高亮
     * @param body           正文高亮
     * @param attachmentText 附件文本高亮
     */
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
