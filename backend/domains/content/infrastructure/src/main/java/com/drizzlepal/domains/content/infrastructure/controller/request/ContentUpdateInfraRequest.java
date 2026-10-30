package com.drizzlepal.domains.content.infrastructure.controller.request;

import java.util.List;

import com.drizzlepal.domains.common.infrastructure.controller.request.InfrastructureRequest;
import com.drizzlepal.domains.content.domain.model.enums.ContentTypeDomainEnum;
import com.drizzlepal.domains.content.domain.model.enums.VisibilityDomainEnum;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public  class ContentUpdateInfraRequest implements InfrastructureRequest {

    @NotNull
    private ContentTypeDomainEnum type;

    @NotBlank
    private String title;

    private String summary;

    private String bodyFormat;

    private String body;

    private VisibilityDomainEnum visibility;

    private String coverObjectKey;

    private List<String> tagIds;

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
