package com.drizzlepal.domains.resume.domain.model.aggregate;

import java.util.List;
import java.util.Objects;

import com.drizzlepal.domains.common.domain.model.aggregate.AbstractAuditableAggregate;
import com.drizzlepal.domains.resume.domain.model.valueobject.KnowledgeEntryIdDomainValueObj;

/** 知识条目聚合：个人知识沉淀，可被多个技能引用。 */
public class KnowledgeEntryDomainAggregate extends AbstractAuditableAggregate {

    /**
     * 默认正文格式
     */
    private static final String DEFAULT_BODY_FORMAT = "MARKDOWN";

    /**
     * 知识条目标识
     */
    private final KnowledgeEntryIdDomainValueObj id;

    /**
     * 归属用户标识
     */
    private final String ownerId;

    /**
     * 标题
     */
    private String title;

    /**
     * 摘要
     */
    private String summary;

    /**
     * 正文
     */
    private String body;

    /**
     * 正文格式
     */
    private String bodyFormat;

    /**
     * 关联技能标识列表
     */
    private List<String> skillIds;

    /**
     * 构造知识条目聚合。
     *
     * @param id
     *        知识条目标识
     * @param ownerId
     *        归属用户标识
     * @param title
     *        标题
     * @param summary
     *        摘要
     * @param body
     *        正文
     * @param bodyFormat
     *        正文格式，为空时取 MARKDOWN
     * @param skillIds
     *        关联技能标识列表
     */
    public KnowledgeEntryDomainAggregate(KnowledgeEntryIdDomainValueObj id, String ownerId, String title,
            String summary, String body, String bodyFormat, List<String> skillIds) {
        this.id = requireNotNull(id, "知识条目标识不能为空");
        this.ownerId = requireText(ownerId, "知识条目归属用户不能为空");
        this.title = requireText(title, "知识条目标题不能为空");
        this.summary = summary;
        this.body = body;
        this.bodyFormat = bodyFormat == null || bodyFormat.isBlank() ? DEFAULT_BODY_FORMAT : bodyFormat;
        this.skillIds = normalizeIds(skillIds);
    }

    public KnowledgeEntryIdDomainValueObj getId() {
        return id;
    }

    public String getOwnerId() {
        return ownerId;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = requireText(title, "知识条目标题不能为空");
    }

    public String getSummary() {
        return summary;
    }

    public void setSummary(String summary) {
        this.summary = summary;
    }

    public String getBody() {
        return body;
    }

    public void setBody(String body) {
        this.body = body;
    }

    public String getBodyFormat() {
        return bodyFormat;
    }

    public void setBodyFormat(String bodyFormat) {
        this.bodyFormat = bodyFormat == null || bodyFormat.isBlank() ? DEFAULT_BODY_FORMAT : bodyFormat;
    }

    public List<String> getSkillIds() {
        return skillIds;
    }

    public void setSkillIds(List<String> skillIds) {
        this.skillIds = normalizeIds(skillIds);
    }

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
