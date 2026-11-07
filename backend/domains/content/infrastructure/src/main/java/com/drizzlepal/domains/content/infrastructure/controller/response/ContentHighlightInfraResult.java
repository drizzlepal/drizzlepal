package com.drizzlepal.domains.content.infrastructure.controller.response;

import com.drizzlepal.domains.common.infrastructure.controller.response.InfrastructureResponse;

/** 内容搜索高亮响应。 */
public class ContentHighlightInfraResult implements InfrastructureResponse {

    /** 标题高亮片段。 */
    private final String title;

    /** 摘要高亮片段。 */
    private final String summary;

    /** 正文高亮片段。 */
    private final String body;

    /** 附件文本高亮片段。 */
    private final String attachmentText;

    /**
     * 构造 ContentHighlightInfraResult。
     *
     * @param title
     *        标题高亮片段
     * @param summary
     *        摘要高亮片段
     * @param body
     *        正文高亮片段
     * @param attachmentText
     *        附件文本高亮片段
     */
    public ContentHighlightInfraResult(String title, String summary, String body, String attachmentText) {
        this.title = title;
        this.summary = summary;
        this.body = body;
        this.attachmentText = attachmentText;
    }

    /**
     * 获取标题高亮片段。
     *
     * @return 标题高亮片段
     */
    public String getTitle() {
        return title;
    }

    /**
     * 获取摘要高亮片段。
     *
     * @return 摘要高亮片段
     */
    public String getSummary() {
        return summary;
    }

    /**
     * 获取正文高亮片段。
     *
     * @return 正文高亮片段
     */
    public String getBody() {
        return body;
    }

    /**
     * 获取附件文本高亮片段。
     *
     * @return 附件文本高亮片段
     */
    public String getAttachmentText() {
        return attachmentText;
    }

}
