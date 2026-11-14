package com.drizzlepal.domains.resume.infrastructure.persistence.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.resume.domain.model.aggregate.KnowledgeEntryDomainAggregate;
import com.drizzlepal.domains.resume.domain.model.aggregate.ProjectExperienceDomainAggregate;
import com.drizzlepal.domains.resume.domain.model.aggregate.ResumeDomainAggregate;
import com.drizzlepal.domains.resume.domain.model.aggregate.ResumeTemplateDomainAggregate;
import com.drizzlepal.domains.resume.domain.model.aggregate.SkillDomainAggregate;
import com.drizzlepal.domains.resume.domain.model.enums.ResumeStatusDomainEnum;
import com.drizzlepal.domains.resume.domain.model.valueobject.KnowledgeEntryIdDomainValueObj;
import com.drizzlepal.domains.resume.domain.model.valueobject.ProjectExperienceIdDomainValueObj;
import com.drizzlepal.domains.resume.domain.model.valueobject.ResumeIdDomainValueObj;
import com.drizzlepal.domains.resume.domain.model.valueobject.ResumeTemplateIdDomainValueObj;
import com.drizzlepal.domains.resume.domain.model.valueobject.SkillIdDomainValueObj;
import com.drizzlepal.domains.resume.domain.repository.KnowledgeEntryRepositoryDomainRepository;
import com.drizzlepal.domains.resume.domain.repository.ProjectExperienceRepositoryDomainRepository;
import com.drizzlepal.domains.resume.domain.repository.ResumeRepositoryDomainRepository;
import com.drizzlepal.domains.resume.domain.repository.ResumeTemplateRepositoryDomainRepository;
import com.drizzlepal.domains.resume.domain.repository.SkillRepositoryDomainRepository;
import com.drizzlepal.domains.resume.infrastructure.AbstractIntegrationTest;

/** 简历基础设施仓储集成测试（Testcontainers + PostgreSQL）：技能、知识、项目、模板仓储全 CRUD 与关联表读写。 */
class ResumeInfrastructureRepositoryIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private SkillRepositoryDomainRepository skillRepository;

    @Autowired
    private KnowledgeEntryRepositoryDomainRepository knowledgeEntryRepository;

    @Autowired
    private ProjectExperienceRepositoryDomainRepository projectExperienceRepository;

    @Autowired
    private ResumeTemplateRepositoryDomainRepository resumeTemplateRepository;

    @Autowired
    private ResumeRepositoryDomainRepository resumeRepository;

    @Test
    void skill_saveAndFindById_shouldRoundTripWithKnowledgeRelations() {
        SkillDomainAggregate saved = skillRepository.save(new SkillDomainAggregate(
                new SkillIdDomainValueObj("skill-1"), "user-1", "Java", "后端", 4, 3, "多年经验", List.of()));

        skillRepository.replaceKnowledge("skill-1", List.of("kn-1", "kn-2"));

        Optional<SkillDomainAggregate> found = skillRepository.findById(new SkillIdDomainValueObj("skill-1"));

        TestIo.input("skillId", "skill-1");
        TestIo.output("found", found.isPresent());
        assertTrue(found.isPresent());
        assertEquals("Java", found.get().getName());
        assertEquals("后端", found.get().getCategory());
        assertEquals(4, found.get().getProficiency());
        assertEquals(3, found.get().getYears());
        assertEquals(List.of("kn-1", "kn-2"), found.get().getKnowledgeIds());
        assertEquals("operator-1", saved.getCreatedBy());
        assertEquals("operator-1", saved.getUpdatedBy());
    }

    @Test
    void skill_findByOwner_shouldFilterByKeywordAndCategory() {
        skillRepository.save(new SkillDomainAggregate(new SkillIdDomainValueObj("skill-1"), "user-1", "Java",
                "后端", 4, 3, "多年经验", List.of()));
        skillRepository.save(new SkillDomainAggregate(new SkillIdDomainValueObj("skill-2"), "user-1", "Spring",
                "后端", 5, 5, "资深", List.of()));
        skillRepository.save(new SkillDomainAggregate(new SkillIdDomainValueObj("skill-3"), "user-2", "Java",
                "后端", 4, 3, "多年经验", List.of()));

        var byKeyword = skillRepository.findByOwner("user-1", "Java", null);
        var byCategory = skillRepository.findByOwner("user-1", null, "后端");
        var byOtherOwner = skillRepository.findByOwner("user-2", "Java", null);

        TestIo.input("keyword", "Java");
        TestIo.output("keywordTotal", byKeyword.size());
        TestIo.output("categoryTotal", byCategory.size());
        assertEquals(1, byKeyword.size());
        assertEquals("skill-1", byKeyword.get(0).getId().getValue());
        assertEquals(2, byCategory.size());
        assertEquals(1, byOtherOwner.size());
        assertEquals("skill-3", byOtherOwner.get(0).getId().getValue());
    }

    @Test
    void skill_deleteById_shouldSoftDeleteAndCleanRelations() {
        skillRepository.save(new SkillDomainAggregate(new SkillIdDomainValueObj("skill-delete"), "user-1",
                "待删技能", "后端", 3, 2, "描述", List.of()));
        skillRepository.replaceKnowledge("skill-delete", List.of("kn-1"));

        skillRepository.deleteById(new SkillIdDomainValueObj("skill-delete"));

        Optional<SkillDomainAggregate> found = skillRepository.findById(new SkillIdDomainValueObj("skill-delete"));
        TestIo.input("skillId", "skill-delete");
        TestIo.output("deleted", found.isPresent());
        assertFalse(found.isPresent());
    }

    @Test
    void skill_knowledgeIdsBySkillIds_shouldIndexBySkill() {
        skillRepository.save(new SkillDomainAggregate(new SkillIdDomainValueObj("skill-1"), "user-1", "Java",
                "后端", 4, 3, "多年经验", List.of()));
        skillRepository.save(new SkillDomainAggregate(new SkillIdDomainValueObj("skill-2"), "user-1", "Spring",
                "后端", 5, 5, "资深", List.of()));
        skillRepository.replaceKnowledge("skill-1", List.of("kn-1", "kn-2"));
        skillRepository.replaceKnowledge("skill-2", List.of("kn-3"));

        var index = skillRepository.knowledgeIdsBySkillIds(List.of("skill-1", "skill-2"));

        TestIo.input("skillIds", List.of("skill-1", "skill-2"));
        TestIo.output("index", index);
        assertEquals(List.of("kn-1", "kn-2"), index.get("skill-1"));
        assertEquals(List.of("kn-3"), index.get("skill-2"));
    }

    @Test
    void skill_emptyIdsByIds_shouldReturnEmptyMap() {
        var index = skillRepository.knowledgeIdsBySkillIds(List.of());

        TestIo.input("skillIds", List.of());
        TestIo.output("index", index);
        assertTrue(index.isEmpty());
    }

    @Test
    void knowledge_saveAndFindById_shouldRoundTripWithSkillRelations() {
        KnowledgeEntryDomainAggregate saved = knowledgeEntryRepository.save(new KnowledgeEntryDomainAggregate(
                new KnowledgeEntryIdDomainValueObj("kn-1"), "user-1", "Spring 事务", "事务摘要", "事务正文", "markdown",
                List.of()));

        knowledgeEntryRepository.replaceKnowledgeSkills("kn-1", List.of("skill-1"));

        Optional<KnowledgeEntryDomainAggregate> found = knowledgeEntryRepository
                .findById(new KnowledgeEntryIdDomainValueObj("kn-1"));

        TestIo.input("knowledgeId", "kn-1");
        TestIo.output("found", found.isPresent());
        assertTrue(found.isPresent());
        assertEquals("Spring 事务", found.get().getTitle());
        assertEquals("事务正文", found.get().getBody());
        assertEquals("markdown", found.get().getBodyFormat());
        assertEquals(List.of("skill-1"), found.get().getSkillIds());
        assertEquals("operator-1", saved.getCreatedBy());
    }

    @Test
    void knowledge_findByOwner_shouldFilterByKeywordAndSkillId() {
        knowledgeEntryRepository.save(new KnowledgeEntryDomainAggregate(new KnowledgeEntryIdDomainValueObj("kn-1"),
                "user-1", "Spring 事务", "摘要", "正文", "markdown", List.of("skill-1")));
        knowledgeEntryRepository.save(new KnowledgeEntryDomainAggregate(new KnowledgeEntryIdDomainValueObj("kn-2"),
                "user-1", "Java 基础", "摘要", "正文", "plaintext", List.of()));
        knowledgeEntryRepository.save(new KnowledgeEntryDomainAggregate(new KnowledgeEntryIdDomainValueObj("kn-3"),
                "user-2", "Spring 事务", "摘要", "正文", "markdown", List.of("skill-1")));

        var byKeyword = knowledgeEntryRepository.findByOwner("user-1", "Spring 事务", null);
        var bySkillId = knowledgeEntryRepository.findByOwner("user-1", null, "skill-1");
        var byOtherOwner = knowledgeEntryRepository.findByOwner("user-2", "Spring 事务", null);

        TestIo.input("keyword", "Spring 事务");
        TestIo.output("keywordTotal", byKeyword.size());
        TestIo.output("skillIdTotal", bySkillId.size());
        assertTrue(byKeyword.stream().anyMatch(r -> "kn-1".equals(r.getId().getValue())));
        assertTrue(bySkillId.stream().anyMatch(r -> "kn-1".equals(r.getId().getValue())));
        assertEquals(1, byOtherOwner.size());
    }

    @Test
    void knowledge_deleteById_shouldSoftDeleteAndCleanRelations() {
        knowledgeEntryRepository.save(new KnowledgeEntryDomainAggregate(new KnowledgeEntryIdDomainValueObj("kn-delete"),
                "user-1", "待删知识", "摘要", "正文", "markdown", List.of()));
        knowledgeEntryRepository.replaceKnowledgeSkills("kn-delete", List.of("skill-1"));

        knowledgeEntryRepository.deleteById(new KnowledgeEntryIdDomainValueObj("kn-delete"));

        Optional<KnowledgeEntryDomainAggregate> found = knowledgeEntryRepository
                .findById(new KnowledgeEntryIdDomainValueObj("kn-delete"));
        TestIo.input("knowledgeId", "kn-delete");
        TestIo.output("deleted", found.isPresent());
        assertFalse(found.isPresent());
    }

    @Test
    void knowledge_skillIdsByKnowledgeIds_shouldIndexByKnowledge() {
        knowledgeEntryRepository.save(new KnowledgeEntryDomainAggregate(new KnowledgeEntryIdDomainValueObj("kn-1"),
                "user-1", "知识1", "摘要", "正文", "markdown", List.of()));
        knowledgeEntryRepository.save(new KnowledgeEntryDomainAggregate(new KnowledgeEntryIdDomainValueObj("kn-2"),
                "user-1", "知识2", "摘要", "正文", "plaintext", List.of()));
        knowledgeEntryRepository.replaceKnowledgeSkills("kn-1", List.of("skill-1", "skill-2"));
        knowledgeEntryRepository.replaceKnowledgeSkills("kn-2", List.of("skill-3"));

        var index = knowledgeEntryRepository.skillIdsByKnowledgeIds(List.of("kn-1", "kn-2"));

        TestIo.input("knowledgeIds", List.of("kn-1", "kn-2"));
        TestIo.output("index", index);
        assertEquals(List.of("skill-1", "skill-2"), index.get("kn-1"));
        assertEquals(List.of("skill-3"), index.get("kn-2"));
    }

    @Test
    void knowledge_emptyIdsByIds_shouldReturnEmptyMap() {
        var index = knowledgeEntryRepository.skillIdsByKnowledgeIds(List.of());

        TestIo.input("knowledgeIds", List.of());
        TestIo.output("index", index);
        assertTrue(index.isEmpty());
    }

    @Test
    void project_saveAndFindById_shouldRoundTrip() {
        ProjectExperienceDomainAggregate saved = projectExperienceRepository.save(new ProjectExperienceDomainAggregate(
                new ProjectExperienceIdDomainValueObj("project-1"), "user-1", "交易中台", "某公司", "后端",
                "2023-01", "2024-06", "Spring", "性能提升30%", "核心重构"));

        Optional<ProjectExperienceDomainAggregate> found = projectExperienceRepository
                .findById(new ProjectExperienceIdDomainValueObj("project-1"));

        TestIo.input("projectId", "project-1");
        TestIo.output("found", found.isPresent());
        assertTrue(found.isPresent());
        assertEquals("交易中台", found.get().getName());
        assertEquals("某公司", found.get().getOrganization());
        assertEquals("后端", found.get().getRole());
        assertEquals("2023-01", found.get().getStartDate());
        assertEquals("2024-06", found.get().getEndDate());
        assertEquals("Spring", found.get().getTechStack());
        assertEquals("性能提升30%", found.get().getHighlights());
        assertEquals("核心重构", found.get().getDescription());
        assertEquals("operator-1", saved.getCreatedBy());
    }

    @Test
    void project_findByOwner_shouldReturnOwnedProjects() {
        projectExperienceRepository.save(new ProjectExperienceDomainAggregate(new ProjectExperienceIdDomainValueObj(
                "project-1"), "user-1", "交易中台", "某公司", "后端", "2023-01", "2024-06", "Spring", "性能提升30%",
                "核心重构"));
        projectExperienceRepository.save(new ProjectExperienceDomainAggregate(new ProjectExperienceIdDomainValueObj(
                "project-2"), "user-2", "支付系统", "某公司", "前端", "2022-01", "2023-06", "Vue", "性能提升20%", "重构"));

        var byOwner = projectExperienceRepository.findByOwner("user-1");
        var byOtherOwner = projectExperienceRepository.findByOwner("user-2");

        TestIo.input("ownerId", "user-1");
        TestIo.output("total", byOwner.size());
        assertEquals(1, byOwner.size());
        assertEquals("project-1", byOwner.get(0).getId().getValue());
        assertEquals(1, byOtherOwner.size());
        assertEquals("project-2", byOtherOwner.get(0).getId().getValue());
    }

    @Test
    void project_findByIds_shouldReturnList() {
        projectExperienceRepository.save(new ProjectExperienceDomainAggregate(new ProjectExperienceIdDomainValueObj(
                "project-1"), "user-1", "交易中台", "某公司", "后端", "2023-01", "2024-06", "Spring", "性能提升30%",
                "核心重构"));
        projectExperienceRepository.save(new ProjectExperienceDomainAggregate(new ProjectExperienceIdDomainValueObj(
                "project-2"), "user-1", "支付系统", "某公司", "前端", "2022-01", "2023-06", "Vue", "性能提升20%", "重构"));

        var list = projectExperienceRepository.findByIds(
                List.of(new ProjectExperienceIdDomainValueObj("project-1"),
                        new ProjectExperienceIdDomainValueObj("project-2")));

        TestIo.input("ids", List.of("project-1", "project-2"));
        TestIo.output("total", list.size());
        assertEquals(2, list.size());
    }

    @Test
    void project_emptyIds_shouldReturnEmptyList() {
        var list = projectExperienceRepository.findByIds(List.of());

        TestIo.input("ids", List.of());
        TestIo.output("total", list.size());
        assertTrue(list.isEmpty());
    }

    @Test
    void project_deleteById_shouldSoftDelete() {
        projectExperienceRepository.save(new ProjectExperienceDomainAggregate(new ProjectExperienceIdDomainValueObj(
                "project-delete"), "user-1", "待删项目", "某公司", "后端", "2023-01", "2024-06", "Spring", "性能提升30%",
                "核心重构"));

        projectExperienceRepository.deleteById(new ProjectExperienceIdDomainValueObj("project-delete"));

        Optional<ProjectExperienceDomainAggregate> found = projectExperienceRepository
                .findById(new ProjectExperienceIdDomainValueObj("project-delete"));
        TestIo.input("projectId", "project-delete");
        TestIo.output("deleted", found.isPresent());
        assertFalse(found.isPresent());
    }

    @Test
    void template_saveAndFindById_shouldRoundTrip() {
        ResumeTemplateDomainAggregate saved = resumeTemplateRepository.save(new ResumeTemplateDomainAggregate(
                new ResumeTemplateIdDomainValueObj("tpl-1"), "user-1", "我的模板", "自定义描述", "{\"columns\":2}", false));

        Optional<ResumeTemplateDomainAggregate> found = resumeTemplateRepository
                .findById(new ResumeTemplateIdDomainValueObj("tpl-1"));

        TestIo.input("templateId", "tpl-1");
        TestIo.output("found", found.isPresent());
        assertTrue(found.isPresent());
        assertEquals("我的模板", found.get().getName());
        assertEquals("自定义描述", found.get().getDescription());
        assertEquals("{\"columns\":2}", found.get().getLayoutJson());
        assertFalse(found.get().isBuiltin());
        assertEquals("operator-1", saved.getCreatedBy());
    }

    @Test
    void template_findAll_shouldReturnBuiltinAndOwned() {
        // Seed data already provides 3 builtin templates (owner_id null)
        var all = resumeTemplateRepository.findAll("user-1");
        var builtinOnly = resumeTemplateRepository.findAll(null);

        TestIo.input("ownerId", "user-1");
        TestIo.output("allCount", all.size());
        TestIo.output("builtinCount", builtinOnly.size());
        assertTrue(all.size() >= 3);
        assertTrue(all.stream().allMatch(t -> t.isBuiltin() || "user-1".equals(t.getOwnerId())));
        assertTrue(builtinOnly.stream().allMatch(ResumeTemplateDomainAggregate::isBuiltin));
        assertTrue(builtinOnly.size() >= 3);
    }

    @Test
    void template_deleteById_shouldSoftDelete() {
        ResumeTemplateDomainAggregate custom = resumeTemplateRepository.save(new ResumeTemplateDomainAggregate(
                new ResumeTemplateIdDomainValueObj("tpl-custom"), "user-1", "自定义模板", "自定义描述", "{\"columns\":2}",
                false));

        resumeTemplateRepository.deleteById(new ResumeTemplateIdDomainValueObj("tpl-custom"));

        Optional<ResumeTemplateDomainAggregate> found = resumeTemplateRepository
                .findById(new ResumeTemplateIdDomainValueObj("tpl-custom"));
        TestIo.input("templateId", "tpl-custom");
        TestIo.output("deleted", found.isPresent());
        assertFalse(found.isPresent());
    }

    @Test
    void resume_findPage_shouldFilterAndPaginate() {
        resumeRepository.save(resume("resume-page-1", "user-1", "Alpha 简历", ResumeStatusDomainEnum.DRAFT));
        resumeRepository.save(resume("resume-page-2", "user-1", "Beta 简历", ResumeStatusDomainEnum.COMPLETED));
        resumeRepository.save(resume("resume-page-3", "user-2", "Alpha 简历", ResumeStatusDomainEnum.DRAFT));

        var byKeyword = resumeRepository.findPage("user-1", "Alpha", null, 1, 10);
        var byStatus = resumeRepository.findPage("user-1", null, "COMPLETED", 1, 10);

        TestIo.input("keyword", "Alpha");
        TestIo.output("keywordTotal", byKeyword.getTotal());
        TestIo.output("completedTotal", byStatus.getTotal());
        assertEquals(1L, byKeyword.getTotal());
        assertEquals("resume-page-1", byKeyword.getRecords().get(0).getId().getValue());
        assertEquals(1L, byStatus.getTotal());
        assertEquals("resume-page-2", byStatus.getRecords().get(0).getId().getValue());
    }

    @Test
    void resume_replaceSkillsAndProjects_shouldRebuildRelations() {
        resumeRepository.save(resume("resume-rel", "user-1", "关联简历", ResumeStatusDomainEnum.DRAFT));
        resumeRepository.replaceSkills("resume-rel", List.of("skill-1", "skill-2"));
        resumeRepository.replaceProjects("resume-rel", List.of("project-2"));

        resumeRepository.replaceSkills("resume-rel", List.of("skill-3"));

        TestIo.input("resumeId", "resume-rel");
        TestIo.output("skillIds", resumeRepository.skillIdsByResumeIds(List.of("resume-rel")));
        assertEquals(List.of("skill-3"), resumeRepository.resumeSkillIds("resume-rel"));
        assertEquals(List.of("project-2"), resumeRepository.resumeProjectIds("resume-rel"));
        assertEquals(List.of("skill-3"),
                resumeRepository.skillIdsByResumeIds(List.of("resume-rel")).get("resume-rel"));
        assertEquals(List.of("project-2"),
                resumeRepository.projectIdsByResumeIds(List.of("resume-rel")).get("resume-rel"));
    }

    @Test
    void resume_emptyIdsByIds_shouldReturnEmptyMap() {
        var skillIndex = resumeRepository.skillIdsByResumeIds(List.of());
        var projectIndex = resumeRepository.projectIdsByResumeIds(List.of());

        TestIo.input("resumeIds", List.of());
        TestIo.output("skillIndex", skillIndex);
        TestIo.output("projectIndex", projectIndex);
        assertTrue(skillIndex.isEmpty());
        assertTrue(projectIndex.isEmpty());
    }

    @Test
    void resume_deleteRelationsByResumeId_shouldClearRelations() {
        resumeRepository.save(resume("resume-del-rel", "user-1", "待删关联", ResumeStatusDomainEnum.DRAFT));
        resumeRepository.replaceSkills("resume-del-rel", List.of("skill-1"));
        resumeRepository.replaceProjects("resume-del-rel", List.of("project-1"));

        resumeRepository.deleteRelationsByResumeId("resume-del-rel");

        TestIo.input("resumeId", "resume-del-rel");
        TestIo.output("skillIds", resumeRepository.resumeSkillIds("resume-del-rel"));
        TestIo.output("projectIds", resumeRepository.resumeProjectIds("resume-del-rel"));
        assertTrue(resumeRepository.resumeSkillIds("resume-del-rel").isEmpty());
        assertTrue(resumeRepository.resumeProjectIds("resume-del-rel").isEmpty());
    }

    // ---------- 辅助 ----------

    private ResumeDomainAggregate resume(String id, String ownerId, String name, ResumeStatusDomainEnum status) {
        return new ResumeDomainAggregate(new ResumeIdDomainValueObj(id), ownerId, name, "Java 工程师", status, null,
                "{\"summary\":\"简介\"}", List.of(), List.of());
    }

    private static void assertTrue(boolean condition) {
        org.junit.jupiter.api.Assertions.assertTrue(condition);
    }

    private static void assertFalse(boolean condition) {
        org.junit.jupiter.api.Assertions.assertFalse(condition);
    }

    private static void assertEquals(Object expected, Object actual) {
        org.junit.jupiter.api.Assertions.assertEquals(expected, actual);
    }
}
