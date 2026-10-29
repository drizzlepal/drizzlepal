package com.drizzlepal.domains.resume.application.assembler;

import java.util.List;

import com.drizzlepal.domains.resume.application.dto.KnowledgeResult;
import com.drizzlepal.domains.resume.application.dto.ProjectResult;
import com.drizzlepal.domains.resume.application.dto.SkillResult;
import com.drizzlepal.domains.resume.application.dto.TemplateResult;
import com.drizzlepal.domains.resume.domain.model.aggregate.KnowledgeEntry;
import com.drizzlepal.domains.resume.domain.model.aggregate.ProjectExperience;
import com.drizzlepal.domains.resume.domain.model.aggregate.ResumeTemplate;
import com.drizzlepal.domains.resume.domain.model.aggregate.Skill;

/** 结果装配工具：领域对象到应用结果的静态映射，供各应用服务复用。 */
public final class ResultMapper {

    private ResultMapper() {}

    /**
     * 技能领域对象映射为技能结果。
     *
     * @param skill        技能领域对象
     * @param knowledgeIds 关联知识条目标识列表
     * @return 技能结果
     */
    public static SkillResult toSkillResult(Skill skill, List<String> knowledgeIds) {
        return new SkillResult(skill.getId().getValue(), skill.getName(), skill.getCategory(), skill.getProficiency(),
                skill.getYears(), skill.getDescription(), knowledgeIds, skill.getCreatedAt());
    }

    /**
     * 知识条目领域对象映射为知识结果。
     *
     * @param entry    知识条目领域对象
     * @param skillIds 关联技能标识列表
     * @return 知识结果
     */
    public static KnowledgeResult toKnowledgeResult(KnowledgeEntry entry, List<String> skillIds) {
        return new KnowledgeResult(entry.getId().getValue(), entry.getTitle(), entry.getSummary(), entry.getBody(),
                entry.getBodyFormat(), skillIds, entry.getCreatedAt());
    }

    /**
     * 项目经历领域对象映射为项目结果。
     *
     * @param project 项目经历领域对象
     * @return 项目结果
     */
    public static ProjectResult toProjectResult(ProjectExperience project) {
        return new ProjectResult(project.getId().getValue(), project.getName(), project.getOrganization(),
                project.getRole(), project.getStartDate(), project.getEndDate(), project.getTechStack(),
                project.getHighlights(), project.getDescription(), project.getCreatedAt());
    }

    /**
     * 简历模板领域对象映射为模板结果。
     *
     * @param template 模板领域对象
     * @return 模板结果
     */
    public static TemplateResult toTemplateResult(ResumeTemplate template) {
        return new TemplateResult(template.getId().getValue(), template.getName(), template.getDescription(),
                template.getLayoutJson(), template.isBuiltin(), template.getCreatedAt());
    }

}
