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

    public ContentTypeDomainEnum getType() {
        return type;
    }

    public void setType(ContentTypeDomainEnum type) {
        this.type = type;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getSummary() {
        return summary;
    }

    public void setSummary(String summary) {
        this.summary = summary;
    }

    public String getBodyFormat() {
        return bodyFormat;
    }

    public void setBodyFormat(String bodyFormat) {
        this.bodyFormat = bodyFormat;
    }

    public String getBody() {
        return body;
    }

    public void setBody(String body) {
        this.body = body;
    }

    public VisibilityDomainEnum getVisibility() {
        return visibility;
    }

    public void setVisibility(VisibilityDomainEnum visibility) {
        this.visibility = visibility;
    }

    public String getCoverObjectKey() {
        return coverObjectKey;
    }

    public void setCoverObjectKey(String coverObjectKey) {
        this.coverObjectKey = coverObjectKey;
    }

    public List<String> getTagIds() {
        return tagIds;
    }

    public void setTagIds(List<String> tagIds) {
        this.tagIds = tagIds;
    }

    public String getChangeNote() {
        return changeNote;
    }

    public void setChangeNote(String changeNote) {
        this.changeNote = changeNote;
    }

}
