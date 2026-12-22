package com.drizzlepal.domains.content.application.dto;

import java.util.List;

import com.drizzlepal.domains.common.application.dto.ApplicationDto;
import com.drizzlepal.domains.content.domain.model.enums.ContentTypeDomainEnum;
import com.drizzlepal.domains.content.domain.model.enums.VisibilityDomainEnum;

public class CreateContentAppDto implements ApplicationDto {

    /** 内容类型。 */
    private final ContentTypeDomainEnum type;

    /** 标题。 */
    private final String title;

    /** 摘要。 */
    private final String summary;

    /** 正文格式。 */
    private final String bodyFormat;

    /** 正文。 */
    private final String body;

    /** 可见性。 */
    private final VisibilityDomainEnum visibility;

    /** 封面对象键。 */
    private final String coverObjectKey;

    /** 标签ID列表。 */
    private final List<String> tagIds;

    /** 创建幂等键（可空）：同一属主下相同键重复提交时返回已创建内容。 */
    private final String idempotencyKey;

    /**
     * 构造创建内容命令。
     *
     * @param type
     *        内容类型
     * @param title
     *        标题
     * @param summary
     *        摘要
     * @param bodyFormat
     *        正文格式
     * @param body
     *        正文
     * @param visibility
     *        可见性
     * @param coverObjectKey
     *        封面对象键
     * @param tagIds
     *        标签ID列表
     */
    public CreateContentAppDto(ContentTypeDomainEnum type, String title, String summary, String bodyFormat, String body,
            VisibilityDomainEnum visibility, String coverObjectKey, List<String> tagIds) {
        this(type, title, summary, bodyFormat, body, visibility, coverObjectKey, tagIds, null);
    }

    /**
     * 构造带幂等键的创建内容命令。
     *
     * @param type
     *        内容类型
     * @param title
     *        标题
     * @param summary
     *        摘要
     * @param bodyFormat
     *        正文格式
     * @param body
     *        正文
     * @param visibility
     *        可见性
     * @param coverObjectKey
     *        封面对象键
     * @param tagIds
     *        标签ID列表
     * @param idempotencyKey
     *        创建幂等键（可为空）
     */
    public CreateContentAppDto(ContentTypeDomainEnum type, String title, String summary, String bodyFormat, String body,
            VisibilityDomainEnum visibility, String coverObjectKey, List<String> tagIds, String idempotencyKey) {
        this.type = type;
        this.title = title;
        this.summary = summary;
        this.bodyFormat = bodyFormat;
        this.body = body;
        this.visibility = visibility;
        this.coverObjectKey = coverObjectKey;
        this.tagIds = tagIds;
        this.idempotencyKey = idempotencyKey;
    }

    /** 获取内容类型。 */
    public ContentTypeDomainEnum getType() {
        return type;
    }

    /** 获取标题。 */
    public String getTitle() {
        return title;
    }

    /** 获取摘要。 */
    public String getSummary() {
        return summary;
    }

    /** 获取正文格式。 */
    public String getBodyFormat() {
        return bodyFormat;
    }

    /** 获取正文。 */
    public String getBody() {
        return body;
    }

    /** 获取可见性。 */
    public VisibilityDomainEnum getVisibility() {
        return visibility;
    }

    /** 获取封面对象键。 */
    public String getCoverObjectKey() {
        return coverObjectKey;
    }

    /** 获取标签ID列表。 */
    public List<String> getTagIds() {
        return tagIds;
    }

    /** 获取创建幂等键。 */
    public String getIdempotencyKey() {
        return idempotencyKey;
    }

}
