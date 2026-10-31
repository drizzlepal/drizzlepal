package com.drizzlepal.domains.resume.application.dto;

import com.drizzlepal.domains.common.application.dto.ApplicationDto;
import com.drizzlepal.domains.resume.domain.model.enums.ResumeStatusDomainEnum;

/** 更新简历命令。 */
public class UpdateResumeAppDto implements ApplicationDto {

    private final String id;

    private final String name;

    private final String targetPosition;

    private final String templateId;

    private final String profile;

    private final ResumeStatusDomainEnum status;

    /**
     * 构造更新简历命令。
     *
     * @param id
     *        简历 ID
     * @param name
     *        简历名称
     * @param targetPosition
     *        目标岗位
     * @param templateId
     *        模板标识
     * @param profile
     *        个人档案 JSON 字符串
     * @param status
     *        简历状态，可空表示不变更
     */
    public UpdateResumeAppDto(String id, String name, String targetPosition, String templateId, String profile,
            ResumeStatusDomainEnum status) {
        this.id = id;
        this.name = name;
        this.targetPosition = targetPosition;
        this.templateId = templateId;
        this.profile = profile;
        this.status = status;
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getTargetPosition() {
        return targetPosition;
    }

    public String getTemplateId() {
        return templateId;
    }

    public String getProfile() {
        return profile;
    }

    public ResumeStatusDomainEnum getStatus() {
        return status;
    }

}
