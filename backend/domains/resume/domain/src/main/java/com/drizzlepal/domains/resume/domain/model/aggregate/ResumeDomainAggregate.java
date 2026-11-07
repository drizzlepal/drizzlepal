package com.drizzlepal.domains.resume.domain.model.aggregate;

import java.util.List;
import java.util.Objects;

import com.drizzlepal.domains.common.domain.model.aggregate.AbstractAuditableAggregate;
import com.drizzlepal.domains.resume.domain.model.enums.ResumeStatusDomainEnum;
import com.drizzlepal.domains.resume.domain.model.valueobject.ResumeIdDomainValueObj;

/** 简历聚合：个人简历主档，引用技能与项目经历并携带模板标识与档案 JSON。 */
public class ResumeDomainAggregate extends AbstractAuditableAggregate {

    /**
     * 简历标识
     */
    private final ResumeIdDomainValueObj id;

    /**
     * 归属用户标识
     */
    private final String ownerId;

    /**
     * 简历名称
     */
    private String name;

    /**
     * 目标岗位
     */
    private String targetPosition;

    /**
     * 简历状态
     */
    private ResumeStatusDomainEnum status;

    /**
     * 模板标识
     */
    private String templateId;

    /**
     * 个人档案 JSON 字符串
     */
    private String profileJson;

    /**
     * 技能标识列表
     */
    private List<String> skillIds;

    /**
     * 项目经历标识列表
     */
    private List<String> projectIds;

    /**
     * 构造简历聚合。
     *
     * @param id
     *        简历标识
     * @param ownerId
     *        归属用户标识
     * @param name
     *        简历名称
     * @param targetPosition
     *        目标岗位
     * @param status
     *        简历状态，为空时取 DRAFT
     * @param templateId
     *        模板标识
     * @param profileJson
     *        个人档案 JSON 字符串
     * @param skillIds
     *        技能标识列表
     * @param projectIds
     *        项目经历标识列表
     */
    public ResumeDomainAggregate(ResumeIdDomainValueObj id, String ownerId, String name, String targetPosition,
            ResumeStatusDomainEnum status, String templateId, String profileJson, List<String> skillIds,
            List<String> projectIds) {
        this.id = requireNotNull(id, "简历标识不能为空");
        this.ownerId = requireText(ownerId, "简历归属用户不能为空");
        this.name = requireText(name, "简历名称不能为空");
        this.targetPosition = targetPosition;
        this.status = status == null ? ResumeStatusDomainEnum.DRAFT : status;
        this.templateId = templateId;
        this.profileJson = profileJson;
        this.skillIds = normalizeIds(skillIds);
        this.projectIds = normalizeIds(projectIds);
    }

    public ResumeIdDomainValueObj getId() {
        return id;
    }

    public String getOwnerId() {
        return ownerId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = requireText(name, "简历名称不能为空");
    }

    public String getTargetPosition() {
        return targetPosition;
    }

    public void setTargetPosition(String targetPosition) {
        this.targetPosition = targetPosition;
    }

    public ResumeStatusDomainEnum getStatus() {
        return status;
    }

    public void setStatus(ResumeStatusDomainEnum status) {
        this.status = status == null ? ResumeStatusDomainEnum.DRAFT : status;
    }

    public String getTemplateId() {
        return templateId;
    }

    public void setTemplateId(String templateId) {
        this.templateId = templateId;
    }

    public String getProfileJson() {
        return profileJson;
    }

    public void setProfileJson(String profileJson) {
        this.profileJson = profileJson;
    }

    public List<String> getSkillIds() {
        return skillIds;
    }

    public void setSkillIds(List<String> skillIds) {
        this.skillIds = normalizeIds(skillIds);
    }

    public List<String> getProjectIds() {
        return projectIds;
    }

    public void setProjectIds(List<String> projectIds) {
        this.projectIds = normalizeIds(projectIds);
    }

    /**
     * 归一化标识列表：空列表置空、剔除空白项并去重，保持给定顺序。
     *
     * @param ids
     *        原始标识列表
     * @return 归一化后的标识列表
     */
    private static List<String> normalizeIds(List<String> ids) {
        if (ids == null) {
            return List.of();
        }
        return ids.stream().filter(Objects::nonNull).filter(value -> !value.isBlank()).distinct().toList();
    }

    private static String requireText(String value, String message) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(message);
        }
        return value;
    }

    private static <T> T requireNotNull(T value, String message) {
        if (value == null) {
            throw new IllegalArgumentException(message);
        }
        return value;
    }

}
