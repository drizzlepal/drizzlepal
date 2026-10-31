package com.drizzlepal.domains.resume.application.assembler;

import java.util.List;

import com.drizzlepal.domains.common.application.assembler.ApplicationAssembler;
import com.drizzlepal.domains.resume.application.dto.KnowledgeAppDto;
import com.drizzlepal.domains.resume.application.dto.ProjectAppDto;
import com.drizzlepal.domains.resume.application.dto.SkillAppDto;
import com.drizzlepal.domains.resume.application.dto.TemplateAppDto;
import com.drizzlepal.domains.resume.domain.model.aggregate.KnowledgeEntryDomainAggregate;
import com.drizzlepal.domains.resume.domain.model.aggregate.ProjectExperienceDomainAggregate;
import com.drizzlepal.domains.resume.domain.model.aggregate.ResumeTemplateDomainAggregate;
import com.drizzlepal.domains.resume.domain.model.aggregate.SkillDomainAggregate;

/** 结果装配工具：领域对象到应用结果的静态映射，供各应用服务复用。 */
public final class ResultMapperAppAssembler implements ApplicationAssembler {

    private ResultMapperAppAssembler() {}

    /**
     * 技能领域对象映射为技能结果。
     *
     * @param skill
     *        技能领域对象
     * @param knowledgeIds
     *        关联知识条目标识列表
     * @return 技能结果
     */
    public static SkillAppDto toSkillResult(SkillDomainAggregate skill, List<String> knowledgeIds) {
        return new SkillAppDto(skill.getId().getValue(), skill.getName(), skill.getCategory(), skill.getProficiency(),
                skill.getYears(), skill.getDescription(), knowledgeIds, skill.getCreatedAt());
    }

    /**
     * 知识条目领域对象映射为知识结果。
     *
     * @param entry
     *        知识条目领域对象
     * @param skillIds
     *        关联技能标识列表
     * @return 知识结果
     */
    public static KnowledgeAppDto toKnowledgeResult(KnowledgeEntryDomainAggregate entry, List<String> skillIds) {
        return new KnowledgeAppDto(entry.getId().getValue(), entry.getTitle(), entry.getSummary(), entry.getBody(),
                entry.getBodyFormat(), skillIds, entry.getCreatedAt());
    }

    /**
     * 项目经历领域对象映射为项目结果。
     *
     * @param project
     *        项目经历领域对象
     * @return 项目结果
     */
    public static ProjectAppDto toProjectResult(ProjectExperienceDomainAggregate project) {
        return new ProjectAppDto(project.getId().getValue(), project.getName(), project.getOrganization(),
                project.getRole(), project.getStartDate(), project.getEndDate(), project.getTechStack(),
                project.getHighlights(), project.getDescription(), project.getCreatedAt());
    }

    /**
     * 简历模板领域对象映射为模板结果。
     *
     * @param template
     *        模板领域对象
     * @return 模板结果
     */
    public static TemplateAppDto toTemplateResult(ResumeTemplateDomainAggregate template) {
        return new TemplateAppDto(template.getId().getValue(), template.getName(), template.getDescription(),
                template.getLayoutJson(), template.isBuiltin(), template.getCreatedAt());
    }

}
