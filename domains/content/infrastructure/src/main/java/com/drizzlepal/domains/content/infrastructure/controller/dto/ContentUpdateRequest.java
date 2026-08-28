package com.drizzlepal.domains.content.infrastructure.controller.dto;

import com.drizzlepal.domains.common.infrastructure.controller.dto.InfrastructureRequest;

import java.util.List;

import com.drizzlepal.domains.content.domain.model.enums.ContentStatus;
import com.drizzlepal.domains.content.domain.model.enums.ContentType;
import com.drizzlepal.domains.content.domain.model.enums.Visibility;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public class ContentUpdateRequest implements InfrastructureRequest {

    @NotNull
    private ContentType type;

    @NotBlank
    private String title;

    private String summary;

    private String bodyFormat;

    private String body;

    private ContentStatus status;

    private Visibility visibility;

    private String coverObjectKey;

    private List<String> tagIds;

    private String changeNote;

    public ContentType getType() {
        return type;
    }

    public void setType(ContentType type) {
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

    public ContentStatus getStatus() {
        return status;
    }

    public void setStatus(ContentStatus status) {
        this.status = status;
    }

    public Visibility getVisibility() {
        return visibility;
    }

    public void setVisibility(Visibility visibility) {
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
