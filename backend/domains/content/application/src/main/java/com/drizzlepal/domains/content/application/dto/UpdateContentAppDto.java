package com.drizzlepal.domains.content.application.dto;

import java.util.List;

import com.drizzlepal.domains.common.application.dto.ApplicationDto;
import com.drizzlepal.domains.content.domain.model.enums.ContentTypeDomainEnum;
import com.drizzlepal.domains.content.domain.model.enums.VisibilityDomainEnum;

public class UpdateContentAppDto implements ApplicationDto {

    /** 内容ID。 */
    private final String id;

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

    /** 变更说明。 */
    private final String changeNote;

    /**
     * 构造更新内容命令。
     *
     * @param id
     *        内容ID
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
     * @param changeNote
     *        变更说明
     */
    public UpdateContentAppDto(String id, ContentTypeDomainEnum type, String title, String summary, String bodyFormat,
            String body, VisibilityDomainEnum visibility, String coverObjectKey, List<String> tagIds,
            String changeNote) {
        this.id = id;
        this.type = type;
        this.title = title;
        this.summary = summary;
        this.bodyFormat = bodyFormat;
        this.body = body;
        this.visibility = visibility;
        this.coverObjectKey = coverObjectKey;
        this.tagIds = tagIds;
        this.changeNote = changeNote;
    }

    public String getId() {
        return id;
    }

    public ContentTypeDomainEnum getType() {
        return type;
    }

    public String getTitle() {
        return title;
    }

    public String getSummary() {
        return summary;
    }

    public String getBodyFormat() {
        return bodyFormat;
    }

    public String getBody() {
        return body;
    }

    public VisibilityDomainEnum getVisibility() {
        return visibility;
    }

    public String getCoverObjectKey() {
        return coverObjectKey;
    }

    public List<String> getTagIds() {
        return tagIds;
    }

    public String getChangeNote() {
        return changeNote;
    }

}
