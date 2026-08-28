package com.drizzlepal.domains.content.application.command;

import java.util.List;

import com.drizzlepal.domains.content.domain.model.enums.ContentStatus;
import com.drizzlepal.domains.content.domain.model.enums.ContentType;
import com.drizzlepal.domains.content.domain.model.enums.Visibility;
import com.drizzlepal.domains.common.application.command.AbstractApplicationCommand;

public class UpdateContentCommand extends AbstractApplicationCommand {

    private final String id;
    private final ContentType type;
    private final String title;
    private final String summary;
    private final String bodyFormat;
    private final String body;
    private final ContentStatus status;
    private final Visibility visibility;
    private final String coverObjectKey;
    private final List<String> tagIds;
    private final String changeNote;

    public UpdateContentCommand(String id, ContentType type, String title, String summary, String bodyFormat,
            String body, ContentStatus status, Visibility visibility, String coverObjectKey, List<String> tagIds,
            String changeNote) {
        this.id = id;
        this.type = type;
        this.title = title;
        this.summary = summary;
        this.bodyFormat = bodyFormat;
        this.body = body;
        this.status = status;
        this.visibility = visibility;
        this.coverObjectKey = coverObjectKey;
        this.tagIds = tagIds;
        this.changeNote = changeNote;
    }

    public String getId() {
        return id;
    }

    public ContentType getType() {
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

    public ContentStatus getStatus() {
        return status;
    }

    public Visibility getVisibility() {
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
