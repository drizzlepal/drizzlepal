package com.drizzlepal.domains.resume.application.command;

import java.util.List;

import com.drizzlepal.domains.common.application.command.AbstractApplicationCommand;

/** 创建知识条目命令。 */
public class CreateKnowledgeCommand extends AbstractApplicationCommand {

    private final String title;

    private final String summary;

    private final String body;

    private final String bodyFormat;

    private final List<String> skillIds;

    /**
     * 构造创建知识条目命令。
     *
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
    public CreateKnowledgeCommand(String title, String summary, String body, String bodyFormat, List<String> skillIds) {
        this.title = title;
        this.summary = summary;
        this.body = body;
        this.bodyFormat = bodyFormat;
        this.skillIds = skillIds;
    }

    public String getTitle() {
        return title;
    }

    public String getSummary() {
        return summary;
    }

    public String getBody() {
        return body;
    }

    public String getBodyFormat() {
        return bodyFormat;
    }

    public List<String> getSkillIds() {
        return skillIds;
    }

}
