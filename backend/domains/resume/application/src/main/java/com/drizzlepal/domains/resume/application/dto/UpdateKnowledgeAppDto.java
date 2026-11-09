package com.drizzlepal.domains.resume.application.dto;

import java.util.List;

import com.drizzlepal.domains.common.application.dto.ApplicationDto;

/** 更新知识条目命令。 */
public class UpdateKnowledgeAppDto implements ApplicationDto {

    /** 知识条目 ID。 */
    private final String id;

    /** 标题。 */
    private final String title;

    /** 摘要。 */
    private final String summary;

    /** 正文。 */
    private final String body;

    /** 正文格式。 */
    private final String bodyFormat;

    /** 关联技能标识列表。 */
    private final List<String> skillIds;

    /**
     * 构造更新知识条目命令。
     *
     * @param id
     *        知识条目 ID
     * @param title
     *        标题
     * @param summary
     *        摘要
     * @param body
     *        正文
     * @param bodyFormat
     *        正文格式
     * @param skillIds
     *        关联技能标识列表
     */
    public UpdateKnowledgeAppDto(String id, String title, String summary, String body, String bodyFormat,
            List<String> skillIds) {
        this.id = id;
        this.title = title;
        this.summary = summary;
        this.body = body;
        this.bodyFormat = bodyFormat;
        this.skillIds = skillIds;
    }

    /** 获取知识条目 ID。 */
    public String getId() {
        return id;
    }

    /** 获取标题。 */
    public String getTitle() {
        return title;
    }

    /** 获取摘要。 */
    public String getSummary() {
        return summary;
    }

    /** 获取正文。 */
    public String getBody() {
        return body;
    }

    /** 获取正文格式。 */
    public String getBodyFormat() {
        return bodyFormat;
    }

    /** 获取关联技能标识列表。 */
    public List<String> getSkillIds() {
        return skillIds;
    }

}
