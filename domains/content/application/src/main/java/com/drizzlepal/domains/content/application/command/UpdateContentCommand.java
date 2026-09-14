package com.drizzlepal.domains.content.application.command;

import java.util.List;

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

    private final Visibility visibility;

    private final String coverObjectKey;

    private final List<String> tagIds;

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
    public UpdateContentCommand(String id, ContentType type, String title, String summary, String bodyFormat,
            String body, Visibility visibility, String coverObjectKey, List<String> tagIds, String changeNote) {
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
