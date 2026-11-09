package com.drizzlepal.domains.content.application.dto;

import com.drizzlepal.domains.common.application.dto.ApplicationDto;

/** 内容摘要结果（供跨域装配，不含正文与附件）。 */
public class ContentBriefAppDto implements ApplicationDto {

    /** 内容ID。 */
    private final String id;
    /** 标题。 */
    private final String title;
    /** 内容类型。 */
    private final String type;
    /** 内容状态。 */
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
    public ContentBriefAppDto(String id, String title, String type, String status) {
        this.id = id;
        this.title = title;
        this.type = type;
        this.status = status;
    }

    /** 获取内容ID。 */
    public String getId() {
        return id;
    }

    /** 获取标题。 */
    public String getTitle() {
        return title;
    }

    /** 获取内容类型。 */
    public String getType() {
        return type;
    }

    /** 获取内容状态。 */
    public String getStatus() {
        return status;
    }

}
