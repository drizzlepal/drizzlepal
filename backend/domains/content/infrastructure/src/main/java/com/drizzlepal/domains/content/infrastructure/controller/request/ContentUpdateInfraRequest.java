package com.drizzlepal.domains.content.infrastructure.controller.request;

import java.util.List;

import com.drizzlepal.domains.common.infrastructure.controller.request.InfrastructureRequest;
import com.drizzlepal.domains.content.domain.model.enums.ContentTypeDomainEnum;
import com.drizzlepal.domains.content.domain.model.enums.VisibilityDomainEnum;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public class ContentUpdateInfraRequest implements InfrastructureRequest {

    /** 内容类型。 */
    @NotNull
    private ContentTypeDomainEnum type;

    /** 标题。 */
    @NotBlank
    private String title;

    /** 摘要。 */
    private String summary;

    /** 正文格式。 */
    private String bodyFormat;

    /** 正文。 */
    private String body;

    /** 可见性。 */
    private VisibilityDomainEnum visibility;

    /** 封面对象键。 */
    private String coverObjectKey;

    /** 标签 ID 列表。 */
    private List<String> tagIds;

    /** 变更说明。 */
    private String changeNote;

    /** 获取内容类型。 */
    public ContentTypeDomainEnum getType() {
        return type;
    }

    /** 设置内容类型。 */
    public void setType(ContentTypeDomainEnum type) {
        this.type = type;
    }

    /** 获取标题。 */
    public String getTitle() {
        return title;
    }

    /** 设置标题。 */
    public void setTitle(String title) {
        this.title = title;
    }

    /** 获取摘要。 */
    public String getSummary() {
        return summary;
    }

    /** 设置摘要。 */
    public void setSummary(String summary) {
        this.summary = summary;
    }

    /** 获取正文格式。 */
    public String getBodyFormat() {
        return bodyFormat;
    }

    /** 设置正文格式。 */
    public void setBodyFormat(String bodyFormat) {
        this.bodyFormat = bodyFormat;
    }

    /** 获取正文。 */
    public String getBody() {
        return body;
    }

    /** 设置正文。 */
    public void setBody(String body) {
        this.body = body;
    }

    /** 获取可见性。 */
    public VisibilityDomainEnum getVisibility() {
        return visibility;
    }

    /** 设置可见性。 */
    public void setVisibility(VisibilityDomainEnum visibility) {
        this.visibility = visibility;
    }

    /** 获取封面对象键。 */
    public String getCoverObjectKey() {
        return coverObjectKey;
    }

    /** 设置封面对象键。 */
    public void setCoverObjectKey(String coverObjectKey) {
        this.coverObjectKey = coverObjectKey;
    }

    /** 获取标签 ID 列表。 */
    public List<String> getTagIds() {
        return tagIds;
    }

    /** 设置标签 ID 列表。 */
    public void setTagIds(List<String> tagIds) {
        this.tagIds = tagIds;
    }

    /** 获取变更说明。 */
    public String getChangeNote() {
        return changeNote;
    }

    /** 设置变更说明。 */
    public void setChangeNote(String changeNote) {
        this.changeNote = changeNote;
    }

}
