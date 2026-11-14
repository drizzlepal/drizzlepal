package com.drizzlepal.domains.resume.infrastructure.assembler;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;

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
import com.drizzlepal.domains.resume.infrastructure.persistence.dataobject.KnowledgeEntryInfraDataObj;
import com.drizzlepal.domains.resume.infrastructure.persistence.dataobject.ProjectExperienceInfraDataObj;
import com.drizzlepal.domains.resume.infrastructure.persistence.dataobject.ResumeInfraDataObj;
import com.drizzlepal.domains.resume.infrastructure.persistence.dataobject.ResumeTemplateInfraDataObj;
import com.drizzlepal.domains.resume.infrastructure.persistence.dataobject.SkillInfraDataObj;

/** 简历基础设施装配器单测：数据对象与领域对象互转，含空对象与空状态分支。 */
class ResumeInfrastructureAssemblerTest {

    @Test
    void resumeAssembler_toDomain_nullDataObject_shouldReturnNull() {
        ResumeInfraAssembler assembler = new ResumeInfraAssembler();

        TestIo.input("dataObject", null);
        ResumeDomainAggregate result = assembler.toDomain(null);
        TestIo.output("result", result);

        org.junit.jupiter.api.Assertions.assertNull(result);
    }

    @Test
    void resumeAssembler_toDomain_dataObject_shouldMapAllFields() {
        ResumeInfraAssembler assembler = new ResumeInfraAssembler();
        ResumeInfraDataObj dataObject = new ResumeInfraDataObj();
        dataObject.setId("resume-1");
        dataObject.setOwnerId("user-1");
        dataObject.setName("后端简历");
        dataObject.setTargetPosition("Java 工程师");
        dataObject.setStatus("DRAFT");
        dataObject.setTemplateId("tpl-1");
        dataObject.setProfileJson("{\"summary\":\"hi\"}");
        dataObject.setDeleted(false);
        dataObject.setDeletedBy(null);
        dataObject.setDeletedAt(null);
        dataObject.setCreatedAt(LocalDateTime.of(2026, 1, 1, 10, 0));
        dataObject.setUpdatedAt(LocalDateTime.of(2026, 1, 2, 10, 0));
        dataObject.setCreatedBy("operator-1");
        dataObject.setUpdatedBy("operator-1");

        TestIo.input("dataObject", dataObject);
        ResumeDomainAggregate result = assembler.toDomain(dataObject);
        TestIo.output("result", result);

        assertResumeAggregate(result, "resume-1", "user-1", "后端简历", "Java 工程师", ResumeStatusDomainEnum.DRAFT,
                "tpl-1", "{\"summary\":\"hi\"}", List.of(), List.of(), false, "operator-1", "operator-1");
    }

    @Test
    void resumeAssembler_toDomain_withSkillAndProjectIds_shouldMapAllFields() {
        ResumeInfraAssembler assembler = new ResumeInfraAssembler();
        ResumeInfraDataObj dataObject = new ResumeInfraDataObj();
        dataObject.setId("resume-1");
        dataObject.setOwnerId("user-1");
        dataObject.setName("后端简历");
        dataObject.setTargetPosition("Java 工程师");
        dataObject.setStatus("COMPLETED");
        dataObject.setTemplateId("tpl-1");
        dataObject.setProfileJson("{}");
        dataObject.setDeleted(true);
        dataObject.setDeletedBy("operator-1");
        dataObject.setDeletedAt(LocalDateTime.of(2026, 1, 3, 10, 0));
        dataObject.setCreatedAt(LocalDateTime.of(2026, 1, 1, 10, 0));
        dataObject.setUpdatedAt(LocalDateTime.of(2026, 1, 2, 10, 0));
        dataObject.setCreatedBy("operator-1");
        dataObject.setUpdatedBy("operator-1");

        TestIo.input("dataObject", dataObject);
        TestIo.input("skillIds", List.of("skill-1"));
        TestIo.input("projectIds", List.of("project-1"));
        ResumeDomainAggregate result = assembler.toDomain(dataObject, List.of("skill-1"), List.of("project-1"));
        TestIo.output("result", result);

        assertResumeAggregate(result, "resume-1", "user-1", "后端简历", "Java 工程师", ResumeStatusDomainEnum.COMPLETED,
                "tpl-1", "{}", List.of("skill-1"), List.of("project-1"), true, "operator-1", "operator-1");
    }

    @Test
    void resumeAssembler_toStatus_nullStatus_shouldReturnNull() {
        ResumeInfraAssembler assembler = new ResumeInfraAssembler();

        TestIo.input("status", null);
        ResumeStatusDomainEnum result = toStatus(assembler, null);
        TestIo.output("result", result);

        org.junit.jupiter.api.Assertions.assertNull(result);
    }

    @Test
    void resumeAssembler_toStatus_blankStatus_shouldReturnNull() {
        ResumeInfraAssembler assembler = new ResumeInfraAssembler();

        TestIo.input("status", "   ");
        ResumeStatusDomainEnum result = toStatus(assembler, "   ");
        TestIo.output("result", result);

        org.junit.jupiter.api.Assertions.assertNull(result);
    }

    @Test
    void resumeAssembler_toStatus_validStatus_shouldReturnEnum() {
        ResumeInfraAssembler assembler = new ResumeInfraAssembler();

        TestIo.input("status", "DRAFT");
        ResumeStatusDomainEnum result = toStatus(assembler, "DRAFT");
        TestIo.output("result", result);

        org.junit.jupiter.api.Assertions.assertEquals(ResumeStatusDomainEnum.DRAFT, result);
    }

    @Test
    void resumeAssembler_toDataObject_resume_shouldMapAllFields() {
        ResumeInfraAssembler assembler = new ResumeInfraAssembler();
        ResumeDomainAggregate resume = new ResumeDomainAggregate(new ResumeIdDomainValueObj("resume-1"), "user-1",
                "后端简历", "Java 工程师", ResumeStatusDomainEnum.DRAFT, "tpl-1", "{}", List.of(), List.of());

        TestIo.input("resume", resume);
        ResumeInfraDataObj result = assembler.toDataObject(resume);
        TestIo.output("result", result);

        org.junit.jupiter.api.Assertions.assertEquals("resume-1", result.getId());
        org.junit.jupiter.api.Assertions.assertEquals("user-1", result.getOwnerId());
        org.junit.jupiter.api.Assertions.assertEquals("后端简历", result.getName());
        org.junit.jupiter.api.Assertions.assertEquals("Java 工程师", result.getTargetPosition());
        org.junit.jupiter.api.Assertions.assertEquals("DRAFT", result.getStatus());
        org.junit.jupiter.api.Assertions.assertEquals("tpl-1", result.getTemplateId());
        org.junit.jupiter.api.Assertions.assertEquals("{}", result.getProfileJson());
    }

    @Test
    void skillAssembler_toDomain_nullDataObject_shouldReturnNull() {
        SkillInfraAssembler assembler = new SkillInfraAssembler();

        TestIo.input("dataObject", null);
        SkillDomainAggregate result = assembler.toDomain(null);
        TestIo.output("result", result);

        org.junit.jupiter.api.Assertions.assertNull(result);
    }

    @Test
    void skillAssembler_toDomain_dataObject_shouldMapAllFields() {
        SkillInfraAssembler assembler = new SkillInfraAssembler();
        SkillInfraDataObj dataObject = new SkillInfraDataObj();
        dataObject.setId("skill-1");
        dataObject.setOwnerId("user-1");
        dataObject.setName("Java");
        dataObject.setCategory("后端");
        dataObject.setProficiency(4);
        dataObject.setYears(3);
        dataObject.setDescription("多年经验");
        dataObject.setDeleted(false);
        dataObject.setDeletedBy(null);
        dataObject.setDeletedAt(null);
        dataObject.setCreatedAt(LocalDateTime.of(2026, 1, 1, 10, 0));
        dataObject.setUpdatedAt(LocalDateTime.of(2026, 1, 2, 10, 0));
        dataObject.setCreatedBy("operator-1");
        dataObject.setUpdatedBy("operator-1");

        TestIo.input("dataObject", dataObject);
        SkillDomainAggregate result = assembler.toDomain(dataObject);
        TestIo.output("result", result);

        assertSkillAggregate(result, "skill-1", "user-1", "Java", "后端", 4, 3, "多年经验", List.of(), false,
                "operator-1", "operator-1");
    }

    @Test
    void skillAssembler_toDomain_withKnowledgeIds_shouldMapAllFields() {
        SkillInfraAssembler assembler = new SkillInfraAssembler();
        SkillInfraDataObj dataObject = new SkillInfraDataObj();
        dataObject.setId("skill-1");
        dataObject.setOwnerId("user-1");
        dataObject.setName("Java");
        dataObject.setCategory("后端");
        dataObject.setProficiency(5);
        dataObject.setYears(5);
        dataObject.setDescription("资深");
        dataObject.setDeleted(true);
        dataObject.setDeletedBy("operator-1");
        dataObject.setDeletedAt(LocalDateTime.of(2026, 1, 3, 10, 0));
        dataObject.setCreatedAt(LocalDateTime.of(2026, 1, 1, 10, 0));
        dataObject.setUpdatedAt(LocalDateTime.of(2026, 1, 2, 10, 0));
        dataObject.setCreatedBy("operator-1");
        dataObject.setUpdatedBy("operator-1");

        TestIo.input("dataObject", dataObject);
        TestIo.input("knowledgeIds", List.of("kn-1"));
        SkillDomainAggregate result = assembler.toDomain(dataObject, List.of("kn-1"));
        TestIo.output("result", result);

        assertSkillAggregate(result, "skill-1", "user-1", "Java", "后端", 5, 5, "资深", List.of("kn-1"), true,
                "operator-1", "operator-1");
    }

    @Test
    void skillAssembler_toDataObject_skill_shouldMapAllFields() {
        SkillInfraAssembler assembler = new SkillInfraAssembler();
        SkillDomainAggregate skill = new SkillDomainAggregate(new SkillIdDomainValueObj("skill-1"), "user-1", "Java",
                "后端", 4, 3, "多年经验", List.of());

        TestIo.input("skill", skill);
        SkillInfraDataObj result = assembler.toDataObject(skill);
        TestIo.output("result", result);

        org.junit.jupiter.api.Assertions.assertEquals("skill-1", result.getId());
        org.junit.jupiter.api.Assertions.assertEquals("user-1", result.getOwnerId());
        org.junit.jupiter.api.Assertions.assertEquals("Java", result.getName());
        org.junit.jupiter.api.Assertions.assertEquals("后端", result.getCategory());
        org.junit.jupiter.api.Assertions.assertEquals(Integer.valueOf(4), result.getProficiency());
        org.junit.jupiter.api.Assertions.assertEquals(Integer.valueOf(3), result.getYears());
        org.junit.jupiter.api.Assertions.assertEquals("多年经验", result.getDescription());
    }

    @Test
    void templateAssembler_toDomain_nullDataObject_shouldReturnNull() {
        ResumeTemplateInfraAssembler assembler = new ResumeTemplateInfraAssembler();

        TestIo.input("dataObject", null);
        ResumeTemplateDomainAggregate result = assembler.toDomain(null);
        TestIo.output("result", result);

        org.junit.jupiter.api.Assertions.assertNull(result);
    }

    @Test
    void templateAssembler_toDomain_dataObject_shouldMapAllFields() {
        ResumeTemplateInfraAssembler assembler = new ResumeTemplateInfraAssembler();
        ResumeTemplateInfraDataObj dataObject = new ResumeTemplateInfraDataObj();
        dataObject.setId("tpl-1");
        dataObject.setOwnerId("user-1");
        dataObject.setName("经典简历");
        dataObject.setDescription("内置模板");
        dataObject.setLayoutJson("{\"columns\":1}");
        dataObject.setBuiltin(true);
        dataObject.setDeleted(false);
        dataObject.setDeletedBy(null);
        dataObject.setDeletedAt(null);
        dataObject.setCreatedAt(LocalDateTime.of(2026, 1, 1, 10, 0));
        dataObject.setUpdatedAt(LocalDateTime.of(2026, 1, 2, 10, 0));
        dataObject.setCreatedBy("operator-1");
        dataObject.setUpdatedBy("operator-1");

        TestIo.input("dataObject", dataObject);
        ResumeTemplateDomainAggregate result = assembler.toDomain(dataObject);
        TestIo.output("result", result);

        assertTemplateAggregate(result, "tpl-1", "user-1", "经典简历", "内置模板", "{\"columns\":1}", true, false,
                "operator-1", "operator-1");
    }

    @Test
    void templateAssembler_toDataObject_template_shouldMapAllFields() {
        ResumeTemplateInfraAssembler assembler = new ResumeTemplateInfraAssembler();
        ResumeTemplateDomainAggregate template = new ResumeTemplateDomainAggregate(
                new ResumeTemplateIdDomainValueObj("tpl-1"), "user-1", "经典简历", "内置模板", "{\"columns\":1}", true);

        TestIo.input("template", template);
        ResumeTemplateInfraDataObj result = assembler.toDataObject(template);
        TestIo.output("result", result);

        org.junit.jupiter.api.Assertions.assertEquals("tpl-1", result.getId());
        org.junit.jupiter.api.Assertions.assertEquals("user-1", result.getOwnerId());
        org.junit.jupiter.api.Assertions.assertEquals("经典简历", result.getName());
        org.junit.jupiter.api.Assertions.assertEquals("内置模板", result.getDescription());
        org.junit.jupiter.api.Assertions.assertEquals("{\"columns\":1}", result.getLayoutJson());
        org.junit.jupiter.api.Assertions.assertEquals(Boolean.TRUE, result.getBuiltin());
    }

    @Test
    void knowledgeAssembler_toDomain_nullDataObject_shouldReturnNull() {
        KnowledgeEntryInfraAssembler assembler = new KnowledgeEntryInfraAssembler();

        TestIo.input("dataObject", null);
        KnowledgeEntryDomainAggregate result = assembler.toDomain(null);
        TestIo.output("result", result);

        org.junit.jupiter.api.Assertions.assertNull(result);
    }

    @Test
    void knowledgeAssembler_toDomain_dataObject_shouldMapAllFields() {
        KnowledgeEntryInfraAssembler assembler = new KnowledgeEntryInfraAssembler();
        KnowledgeEntryInfraDataObj dataObject = new KnowledgeEntryInfraDataObj();
        dataObject.setId("kn-1");
        dataObject.setOwnerId("user-1");
        dataObject.setTitle("Spring 事务");
        dataObject.setSummary("事务摘要");
        dataObject.setBody("事务正文");
        dataObject.setBodyFormat("markdown");
        dataObject.setDeleted(false);
        dataObject.setDeletedBy(null);
        dataObject.setDeletedAt(null);
        dataObject.setCreatedAt(LocalDateTime.of(2026, 1, 1, 10, 0));
        dataObject.setUpdatedAt(LocalDateTime.of(2026, 1, 2, 10, 0));
        dataObject.setCreatedBy("operator-1");
        dataObject.setUpdatedBy("operator-1");

        TestIo.input("dataObject", dataObject);
        KnowledgeEntryDomainAggregate result = assembler.toDomain(dataObject);
        TestIo.output("result", result);

        assertKnowledgeAggregate(result, "kn-1", "user-1", "Spring 事务", "事务摘要", "事务正文", "markdown", List.of(), false,
                "operator-1", "operator-1");
    }

    @Test
    void knowledgeAssembler_toDomain_withSkillIds_shouldMapAllFields() {
        KnowledgeEntryInfraAssembler assembler = new KnowledgeEntryInfraAssembler();
        KnowledgeEntryInfraDataObj dataObject = new KnowledgeEntryInfraDataObj();
        dataObject.setId("kn-1");
        dataObject.setOwnerId("user-1");
        dataObject.setTitle("Spring 事务");
        dataObject.setSummary("事务摘要");
        dataObject.setBody("事务正文");
        dataObject.setBodyFormat("markdown");
        dataObject.setDeleted(true);
        dataObject.setDeletedBy("operator-1");
        dataObject.setDeletedAt(LocalDateTime.of(2026, 1, 3, 10, 0));
        dataObject.setCreatedAt(LocalDateTime.of(2026, 1, 1, 10, 0));
        dataObject.setUpdatedAt(LocalDateTime.of(2026, 1, 2, 10, 0));
        dataObject.setCreatedBy("operator-1");
        dataObject.setUpdatedBy("operator-1");

        TestIo.input("dataObject", dataObject);
        TestIo.input("skillIds", List.of("skill-1"));
        KnowledgeEntryDomainAggregate result = assembler.toDomain(dataObject, List.of("skill-1"));
        TestIo.output("result", result);

        assertKnowledgeAggregate(result, "kn-1", "user-1", "Spring 事务", "事务摘要", "事务正文", "markdown", List.of("skill-1"),
                true, "operator-1", "operator-1");
    }

    @Test
    void knowledgeAssembler_toDataObject_entry_shouldMapAllFields() {
        KnowledgeEntryInfraAssembler assembler = new KnowledgeEntryInfraAssembler();
        KnowledgeEntryDomainAggregate entry = new KnowledgeEntryDomainAggregate(
                new KnowledgeEntryIdDomainValueObj("kn-1"), "user-1", "Spring 事务", "事务摘要", "事务正文", "markdown",
                List.of());

        TestIo.input("entry", entry);
        KnowledgeEntryInfraDataObj result = assembler.toDataObject(entry);
        TestIo.output("result", result);

        org.junit.jupiter.api.Assertions.assertEquals("kn-1", result.getId());
        org.junit.jupiter.api.Assertions.assertEquals("user-1", result.getOwnerId());
        org.junit.jupiter.api.Assertions.assertEquals("Spring 事务", result.getTitle());
        org.junit.jupiter.api.Assertions.assertEquals("事务摘要", result.getSummary());
        org.junit.jupiter.api.Assertions.assertEquals("事务正文", result.getBody());
        org.junit.jupiter.api.Assertions.assertEquals("markdown", result.getBodyFormat());
    }

    @Test
    void projectAssembler_toDomain_nullDataObject_shouldReturnNull() {
        ProjectExperienceInfraAssembler assembler = new ProjectExperienceInfraAssembler();

        TestIo.input("dataObject", null);
        ProjectExperienceDomainAggregate result = assembler.toDomain(null);
        TestIo.output("result", result);

        org.junit.jupiter.api.Assertions.assertNull(result);
    }

    @Test
    void projectAssembler_toDomain_dataObject_shouldMapAllFields() {
        ProjectExperienceInfraAssembler assembler = new ProjectExperienceInfraAssembler();
        ProjectExperienceInfraDataObj dataObject = new ProjectExperienceInfraDataObj();
        dataObject.setId("project-1");
        dataObject.setOwnerId("user-1");
        dataObject.setName("交易中台");
        dataObject.setOrganization("某公司");
        dataObject.setRole("后端");
        dataObject.setStartDate("2023-01");
        dataObject.setEndDate("2024-06");
        dataObject.setTechStack("Spring");
        dataObject.setHighlights("性能提升30%");
        dataObject.setDescription("核心重构");
        dataObject.setDeleted(false);
        dataObject.setDeletedBy(null);
        dataObject.setDeletedAt(null);
        dataObject.setCreatedAt(LocalDateTime.of(2026, 1, 1, 10, 0));
        dataObject.setUpdatedAt(LocalDateTime.of(2026, 1, 2, 10, 0));
        dataObject.setCreatedBy("operator-1");
        dataObject.setUpdatedBy("operator-1");

        TestIo.input("dataObject", dataObject);
        ProjectExperienceDomainAggregate result = assembler.toDomain(dataObject);
        TestIo.output("result", result);

        assertProjectAggregate(result, "project-1", "user-1", "交易中台", "某公司", "后端", "2023-01", "2024-06", "Spring",
                "性能提升30%", "核心重构", false, "operator-1", "operator-1");
    }

    @Test
    void projectAssembler_toDataObject_project_shouldMapAllFields() {
        ProjectExperienceInfraAssembler assembler = new ProjectExperienceInfraAssembler();
        ProjectExperienceDomainAggregate project = new ProjectExperienceDomainAggregate(
                new ProjectExperienceIdDomainValueObj("project-1"), "user-1", "交易中台", "某公司", "后端", "2023-01",
                "2024-06", "Spring", "性能提升30%", "核心重构");

        TestIo.input("project", project);
        ProjectExperienceInfraDataObj result = assembler.toDataObject(project);
        TestIo.output("result", result);

        org.junit.jupiter.api.Assertions.assertEquals("project-1", result.getId());
        org.junit.jupiter.api.Assertions.assertEquals("user-1", result.getOwnerId());
        org.junit.jupiter.api.Assertions.assertEquals("交易中台", result.getName());
        org.junit.jupiter.api.Assertions.assertEquals("某公司", result.getOrganization());
        org.junit.jupiter.api.Assertions.assertEquals("后端", result.getRole());
        org.junit.jupiter.api.Assertions.assertEquals("2023-01", result.getStartDate());
        org.junit.jupiter.api.Assertions.assertEquals("2024-06", result.getEndDate());
        org.junit.jupiter.api.Assertions.assertEquals("Spring", result.getTechStack());
        org.junit.jupiter.api.Assertions.assertEquals("性能提升30%", result.getHighlights());
        org.junit.jupiter.api.Assertions.assertEquals("核心重构", result.getDescription());
    }

    // ---------- 私有 toStatus 反射调用辅助 ----------

    private ResumeStatusDomainEnum toStatus(ResumeInfraAssembler assembler, String status) {
        try {
            java.lang.reflect.Method m = ResumeInfraAssembler.class.getDeclaredMethod("toStatus", String.class);
            m.setAccessible(true);
            return (ResumeStatusDomainEnum) m.invoke(assembler, status);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    // ---------- 断言辅助 ----------

    private void assertResumeAggregate(ResumeDomainAggregate resume, String id, String ownerId, String name,
            String targetPosition, ResumeStatusDomainEnum status, String templateId, String profileJson,
            List<String> skillIds, List<String> projectIds, Boolean deleted, String createdBy, String updatedBy) {
        org.junit.jupiter.api.Assertions.assertEquals(id, resume.getId().getValue());
        org.junit.jupiter.api.Assertions.assertEquals(ownerId, resume.getOwnerId());
        org.junit.jupiter.api.Assertions.assertEquals(name, resume.getName());
        org.junit.jupiter.api.Assertions.assertEquals(targetPosition, resume.getTargetPosition());
        org.junit.jupiter.api.Assertions.assertEquals(status, resume.getStatus());
        org.junit.jupiter.api.Assertions.assertEquals(templateId, resume.getTemplateId());
        org.junit.jupiter.api.Assertions.assertEquals(profileJson, resume.getProfileJson());
        org.junit.jupiter.api.Assertions.assertEquals(skillIds, resume.getSkillIds());
        org.junit.jupiter.api.Assertions.assertEquals(projectIds, resume.getProjectIds());
        org.junit.jupiter.api.Assertions.assertEquals(deleted, resume.isDeleted());
        org.junit.jupiter.api.Assertions.assertEquals(createdBy, resume.getCreatedBy());
        org.junit.jupiter.api.Assertions.assertEquals(updatedBy, resume.getUpdatedBy());
    }

    private void assertSkillAggregate(SkillDomainAggregate skill, String id, String ownerId, String name,
            String category, int proficiency, Integer years, String description, List<String> knowledgeIds,
            Boolean deleted, String createdBy, String updatedBy) {
        org.junit.jupiter.api.Assertions.assertEquals(id, skill.getId().getValue());
        org.junit.jupiter.api.Assertions.assertEquals(ownerId, skill.getOwnerId());
        org.junit.jupiter.api.Assertions.assertEquals(name, skill.getName());
        org.junit.jupiter.api.Assertions.assertEquals(category, skill.getCategory());
        org.junit.jupiter.api.Assertions.assertEquals(proficiency, skill.getProficiency());
        org.junit.jupiter.api.Assertions.assertEquals(years, skill.getYears());
        org.junit.jupiter.api.Assertions.assertEquals(description, skill.getDescription());
        org.junit.jupiter.api.Assertions.assertEquals(knowledgeIds, skill.getKnowledgeIds());
        org.junit.jupiter.api.Assertions.assertEquals(deleted, skill.isDeleted());
        org.junit.jupiter.api.Assertions.assertEquals(createdBy, skill.getCreatedBy());
        org.junit.jupiter.api.Assertions.assertEquals(updatedBy, skill.getUpdatedBy());
    }

    private void assertTemplateAggregate(ResumeTemplateDomainAggregate template, String id, String ownerId, String name,
            String description, String layoutJson, Boolean builtin, Boolean deleted, String createdBy,
            String updatedBy) {
        org.junit.jupiter.api.Assertions.assertEquals(id, template.getId().getValue());
        org.junit.jupiter.api.Assertions.assertEquals(ownerId, template.getOwnerId());
        org.junit.jupiter.api.Assertions.assertEquals(name, template.getName());
        org.junit.jupiter.api.Assertions.assertEquals(description, template.getDescription());
        org.junit.jupiter.api.Assertions.assertEquals(layoutJson, template.getLayoutJson());
        org.junit.jupiter.api.Assertions.assertEquals(builtin, template.isBuiltin());
        org.junit.jupiter.api.Assertions.assertEquals(deleted, template.isDeleted());
        org.junit.jupiter.api.Assertions.assertEquals(createdBy, template.getCreatedBy());
        org.junit.jupiter.api.Assertions.assertEquals(updatedBy, template.getUpdatedBy());
    }

    private void assertKnowledgeAggregate(KnowledgeEntryDomainAggregate entry, String id, String ownerId, String title,
            String summary, String body, String bodyFormat, List<String> skillIds, Boolean deleted, String createdBy,
            String updatedBy) {
        org.junit.jupiter.api.Assertions.assertEquals(id, entry.getId().getValue());
        org.junit.jupiter.api.Assertions.assertEquals(ownerId, entry.getOwnerId());
        org.junit.jupiter.api.Assertions.assertEquals(title, entry.getTitle());
        org.junit.jupiter.api.Assertions.assertEquals(summary, entry.getSummary());
        org.junit.jupiter.api.Assertions.assertEquals(body, entry.getBody());
        org.junit.jupiter.api.Assertions.assertEquals(bodyFormat, entry.getBodyFormat());
        org.junit.jupiter.api.Assertions.assertEquals(skillIds, entry.getSkillIds());
        org.junit.jupiter.api.Assertions.assertEquals(deleted, entry.isDeleted());
        org.junit.jupiter.api.Assertions.assertEquals(createdBy, entry.getCreatedBy());
        org.junit.jupiter.api.Assertions.assertEquals(updatedBy, entry.getUpdatedBy());
    }

    private void assertProjectAggregate(ProjectExperienceDomainAggregate project, String id, String ownerId,
            String name, String organization, String role, String startDate, String endDate, String techStack,
            String highlights, String description, Boolean deleted, String createdBy, String updatedBy) {
        org.junit.jupiter.api.Assertions.assertEquals(id, project.getId().getValue());
        org.junit.jupiter.api.Assertions.assertEquals(ownerId, project.getOwnerId());
        org.junit.jupiter.api.Assertions.assertEquals(name, project.getName());
        org.junit.jupiter.api.Assertions.assertEquals(organization, project.getOrganization());
        org.junit.jupiter.api.Assertions.assertEquals(role, project.getRole());
        org.junit.jupiter.api.Assertions.assertEquals(startDate, project.getStartDate());
        org.junit.jupiter.api.Assertions.assertEquals(endDate, project.getEndDate());
        org.junit.jupiter.api.Assertions.assertEquals(techStack, project.getTechStack());
        org.junit.jupiter.api.Assertions.assertEquals(highlights, project.getHighlights());
        org.junit.jupiter.api.Assertions.assertEquals(description, project.getDescription());
        org.junit.jupiter.api.Assertions.assertEquals(deleted, project.isDeleted());
        org.junit.jupiter.api.Assertions.assertEquals(createdBy, project.getCreatedBy());
        org.junit.jupiter.api.Assertions.assertEquals(updatedBy, project.getUpdatedBy());
    }
}
