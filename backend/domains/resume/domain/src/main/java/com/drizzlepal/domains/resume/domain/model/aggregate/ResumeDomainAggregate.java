package com.drizzlepal.domains.resume.domain.model.aggregate;

import java.util.List;
import java.util.Objects;

import com.drizzlepal.domains.common.domain.model.aggregate.AbstractAuditableAggregate;
import com.drizzlepal.domains.resume.domain.model.enums.ResumeStatusDomainEnum;
import com.drizzlepal.domains.resume.domain.exception.ResumeNotBelongToUserExceptionDomainException;
import com.drizzlepal.domains.resume.domain.model.valueobject.ResumeAttachmentDomainValueObj;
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
     * 附件列表
     */
    private List<ResumeAttachmentDomainValueObj> attachments;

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
        this.attachments = List.of();
    }

    /** 获取简历标识。 */
    public ResumeIdDomainValueObj getId() {
        return id;
    }

    /** 获取归属用户标识。 */
    public String getOwnerId() {
        return ownerId;
    }

    /** 获取简历名称。 */
    public String getName() {
        return name;
    }

    /** 设置简历名称。 */
    public void setName(String name) {
        this.name = requireText(name, "简历名称不能为空");
    }

    /** 获取目标岗位。 */
    public String getTargetPosition() {
        return targetPosition;
    }

    /** 设置目标岗位。 */
    public void setTargetPosition(String targetPosition) {
        this.targetPosition = targetPosition;
    }

    /** 获取简历状态。 */
    public ResumeStatusDomainEnum getStatus() {
        return status;
    }

    /** 设置简历状态。 */
    public void setStatus(ResumeStatusDomainEnum status) {
        this.status = status == null ? ResumeStatusDomainEnum.DRAFT : status;
    }

    /** 获取模板标识。 */
    public String getTemplateId() {
        return templateId;
    }

    /** 设置模板标识。 */
    public void setTemplateId(String templateId) {
        this.templateId = templateId;
    }

    /** 获取个人档案 JSON 字符串。 */
    public String getProfileJson() {
        return profileJson;
    }

    /** 设置个人档案 JSON 字符串。 */
    public void setProfileJson(String profileJson) {
        this.profileJson = profileJson;
    }

    /** 获取技能标识列表。 */
    public List<String> getSkillIds() {
        return skillIds;
    }

    /** 设置技能标识列表。 */
    public void setSkillIds(List<String> skillIds) {
        this.skillIds = normalizeIds(skillIds);
    }

    /** 获取项目经历标识列表。 */
    public List<String> getProjectIds() {
        return projectIds;
    }

    /** 设置项目经历标识列表。 */
    public void setProjectIds(List<String> projectIds) {
        this.projectIds = normalizeIds(projectIds);
    }

    /** 获取附件列表。 */
    public List<ResumeAttachmentDomainValueObj> getAttachments() {
        return attachments;
    }

    /** 设置附件列表。 */
    public void setAttachments(List<ResumeAttachmentDomainValueObj> attachments) {
        this.attachments = attachments == null ? List.of() : attachments;
    }

    /** 添加附件。 */
    public void addAttachment(ResumeAttachmentDomainValueObj attachment) {
        if (attachment == null) {
            return;
        }
        if (this.attachments == null) {
            this.attachments = new java.util.ArrayList<>();
        }
        this.attachments.add(attachment);
    }

    /** 移除附件。 */
    public void removeAttachment(String attachmentId) {
        if (this.attachments != null) {
            this.attachments.removeIf(a -> a.getId().equals(attachmentId));
        }
    }

    /**
     * 更新简历基本信息（不含状态，状态需通过专门方法变更）。
     *
     * @param name
     *        简历名称
     * @param targetPosition
     *        目标岗位
     * @param templateId
     *        模板标识
     * @param profileJson
     *        个人档案 JSON
     */
    public void updateInfo(String name, String targetPosition, String templateId, String profileJson) {
        this.name = requireText(name, "简历名称不能为空");
        this.targetPosition = targetPosition;
        this.templateId = templateId;
        this.profileJson = profileJson;
    }

    /**
     * 发布简历：仅 DRAFT 状态可发布，发布后进入 COMPLETED。
     */
    public void publish() {
        if (this.status != ResumeStatusDomainEnum.DRAFT) {
            throw new IllegalStateException("只有草稿状态的简历才能发布");
        }
        this.status = ResumeStatusDomainEnum.COMPLETED;
    }

    /**
     * 撤回简历：仅 COMPLETED 状态可撤回，撤回后进入 DRAFT。
     */
    public void withdraw() {
        if (this.status != ResumeStatusDomainEnum.COMPLETED) {
            return;
        }
        this.status = ResumeStatusDomainEnum.DRAFT;
    }

    /**
     * 替换技能标识列表（归一化后设置）。
     *
     * @param skillIds
     *        新技能 ID 列表
     */
    public void replaceSkills(List<String> skillIds) {
        this.skillIds = normalizeIds(skillIds);
    }

    /**
     * 替换项目经历标识列表（归一化后设置）。
     *
     * @param projectIds
     *        新项目 ID 列表
     */
    public void replaceProjects(List<String> projectIds) {
        this.projectIds = normalizeIds(projectIds);
    }

    /**
     * 断言简历属于指定用户。
     *
     * @param ownerId
     *        用户 ID
     * @throws ResumeNotBelongToUserExceptionDomainException
     *         不属于该用户时抛出
     */
    public void assertOwnedBy(String ownerId) {
        if (!this.ownerId.equals(ownerId)) {
            throw new ResumeNotBelongToUserExceptionDomainException(this.id.getValue());
        }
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
