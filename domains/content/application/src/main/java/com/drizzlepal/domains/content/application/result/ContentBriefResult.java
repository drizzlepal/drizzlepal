package com.drizzlepal.domains.content.application.result;

import com.drizzlepal.domains.common.application.result.AbstractApplicationResult;

/** 内容摘要结果（供跨域装配，不含正文与附件）。 */
public class ContentBriefResult extends AbstractApplicationResult {

    private final String id;
    private final String title;
    private final String type;
    private final String status;

    /**
     * 构造内容摘要结果。
     *
     * @param id
     *        内容ID
     * @param title
     *        标题
     * @param type
     *        内容类型
     * @param status
     *        内容状态
     */
    public ContentBriefResult(String id, String title, String type, String status) {
        this.id = id;
        this.title = title;
        this.type = type;
        this.status = status;
    }

    public String getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getType() {
        return type;
    }

    public String getStatus() {
        return status;
    }

}
