package com.drizzlepal.domains.resume.application.dto;

import com.drizzlepal.domains.common.application.dto.ApplicationDto;

/** 创建简历命令。 */
public class CreateResumeAppDto implements ApplicationDto {

    /** 简历名称。 */
    private final String name;

    /** 目标岗位。 */
    private final String targetPosition;

    /** 模板标识。 */
    private final String templateId;

    /** 个人档案 JSON 字符串。 */
    private final String profile;

    /**
     * 构造创建简历命令。
     *
     * @param name
     *        简历名称
     * @param targetPosition
     *        目标岗位
     * @param templateId
     *        模板标识
     * @param profile
     *        个人档案 JSON 字符串
     */
    public CreateResumeAppDto(String name, String targetPosition, String templateId, String profile) {
        this.name = name;
        this.targetPosition = targetPosition;
        this.templateId = templateId;
        this.profile = profile;
    }

    /** 获取简历名称。 */
    public String getName() {
        return name;
    }

    /** 获取目标岗位。 */
    public String getTargetPosition() {
        return targetPosition;
    }

    /** 获取模板标识。 */
    public String getTemplateId() {
        return templateId;
    }

    /** 获取个人档案 JSON 字符串。 */
    public String getProfile() {
        return profile;
    }

}
