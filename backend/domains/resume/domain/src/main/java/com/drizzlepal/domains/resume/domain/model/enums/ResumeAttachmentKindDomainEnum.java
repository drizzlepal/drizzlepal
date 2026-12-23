package com.drizzlepal.domains.resume.domain.model.enums;

import com.drizzlepal.domains.common.domain.model.enums.DomainEnum;

/** 简历附件类型。 */
public enum ResumeAttachmentKindDomainEnum implements DomainEnum {

    /** 图片 */
    IMAGE("图片"),

    /** 文档 */
    DOCUMENT("文档"),

    /** 视频 */
    VIDEO("视频"),

    /** 音频 */
    AUDIO("音频"),

    /** 其他 */
    OTHER("其他");

    private final String description;

    ResumeAttachmentKindDomainEnum(String description) {
        this.description = description;
    }

    public String getCode() {
        return name();
    }

    public String getDescription() {
        return description;
    }

}