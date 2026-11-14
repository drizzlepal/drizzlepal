package com.drizzlepal.domains.resume.infrastructure.persistence.dataobject;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

/** 简历基础设施数据对象单测：覆盖各 DataObj 的 getter/setter 与 Boolean/Integer 包装类字段。 */
class ResumeInfrastructureDataObjTest {

    @Test
    void resumeInfraDataObj_gettersAndSetters_shouldRoundTrip() {
        ResumeInfraDataObj obj = new ResumeInfraDataObj();
        obj.setId("resume-1");
        obj.setOwnerId("user-1");
        obj.setName("后端简历");
        obj.setTargetPosition("Java 工程师");
        obj.setStatus("DRAFT");
        obj.setTemplateId("tpl-1");
        obj.setProfileJson("{\"summary\":\"hi\"}");

        TestIo.input("id", obj.getId());
        TestIo.input("ownerId", obj.getOwnerId());
        TestIo.input("name", obj.getName());
        TestIo.input("targetPosition", obj.getTargetPosition());
        TestIo.input("status", obj.getStatus());
        TestIo.input("templateId", obj.getTemplateId());
        TestIo.input("profileJson", obj.getProfileJson());
        TestIo.output("id", obj.getId());
        TestIo.output("ownerId", obj.getOwnerId());
        TestIo.output("name", obj.getName());
        TestIo.output("targetPosition", obj.getTargetPosition());
        TestIo.output("status", obj.getStatus());
        TestIo.output("templateId", obj.getTemplateId());
        TestIo.output("profileJson", obj.getProfileJson());

        assertPojo(obj, "resume-1", "user-1", "后端简历", "Java 工程师", "DRAFT", "tpl-1", "{\"summary\":\"hi\"}");
    }

    @Test
    void skillInfraDataObj_gettersAndSetters_shouldRoundTrip() {
        SkillInfraDataObj obj = new SkillInfraDataObj();
        obj.setId("skill-1");
        obj.setOwnerId("user-1");
        obj.setName("Java");
        obj.setCategory("后端");
        obj.setProficiency(4);
        obj.setYears(3);
        obj.setDescription("多年经验");

        TestIo.input("id", obj.getId());
        TestIo.input("ownerId", obj.getOwnerId());
        TestIo.input("name", obj.getName());
        TestIo.input("category", obj.getCategory());
        TestIo.input("proficiency", obj.getProficiency());
        TestIo.input("years", obj.getYears());
        TestIo.input("description", obj.getDescription());
        TestIo.output("id", obj.getId());
        TestIo.output("ownerId", obj.getOwnerId());
        TestIo.output("name", obj.getName());
        TestIo.output("category", obj.getCategory());
        TestIo.output("proficiency", obj.getProficiency());
        TestIo.output("years", obj.getYears());
        TestIo.output("description", obj.getDescription());

        assertPojo(obj, "skill-1", "user-1", "Java", "后端", 4, 3, "多年经验");
    }

    @Test
    void projectExperienceInfraDataObj_gettersAndSetters_shouldRoundTrip() {
        ProjectExperienceInfraDataObj obj = new ProjectExperienceInfraDataObj();
        obj.setId("project-1");
        obj.setOwnerId("user-1");
        obj.setName("交易中台");
        obj.setOrganization("某公司");
        obj.setRole("后端");
        obj.setStartDate("2023-01");
        obj.setEndDate("2024-06");
        obj.setTechStack("Spring");
        obj.setHighlights("性能提升30%");
        obj.setDescription("核心重构");

        TestIo.input("id", obj.getId());
        TestIo.input("ownerId", obj.getOwnerId());
        TestIo.input("name", obj.getName());
        TestIo.input("organization", obj.getOrganization());
        TestIo.input("role", obj.getRole());
        TestIo.input("startDate", obj.getStartDate());
        TestIo.input("endDate", obj.getEndDate());
        TestIo.input("techStack", obj.getTechStack());
        TestIo.input("highlights", obj.getHighlights());
        TestIo.input("description", obj.getDescription());
        TestIo.output("id", obj.getId());
        TestIo.output("ownerId", obj.getOwnerId());
        TestIo.output("name", obj.getName());
        TestIo.output("organization", obj.getOrganization());
        TestIo.output("role", obj.getRole());
        TestIo.output("startDate", obj.getStartDate());
        TestIo.output("endDate", obj.getEndDate());
        TestIo.output("techStack", obj.getTechStack());
        TestIo.output("highlights", obj.getHighlights());
        TestIo.output("description", obj.getDescription());

        assertPojo(obj, "project-1", "user-1", "交易中台", "某公司", "后端", "2023-01", "2024-06",
                "Spring", "性能提升30%", "核心重构");
    }

    @Test
    void resumeTemplateInfraDataObj_builtinGetterSetter_shouldRoundTrip() {
        ResumeTemplateInfraDataObj obj = new ResumeTemplateInfraDataObj();
        obj.setId("tpl-1");
        obj.setOwnerId("user-1");
        obj.setName("经典简历");
        obj.setDescription("内置经典模板");
        obj.setLayoutJson("{\"columns\":1}");
        obj.setBuiltin(true);

        TestIo.input("id", obj.getId());
        TestIo.input("ownerId", obj.getOwnerId());
        TestIo.input("name", obj.getName());
        TestIo.input("description", obj.getDescription());
        TestIo.input("layoutJson", obj.getLayoutJson());
        TestIo.input("builtin", obj.getBuiltin());
        TestIo.output("id", obj.getId());
        TestIo.output("ownerId", obj.getOwnerId());
        TestIo.output("name", obj.getName());
        TestIo.output("description", obj.getDescription());
        TestIo.output("layoutJson", obj.getLayoutJson());
        TestIo.output("builtin", obj.getBuiltin());

        assertPojo(obj, "tpl-1", "user-1", "经典简历", "内置经典模板", "{\"columns\":1}", true);
    }

    @Test
    void knowledgeEntryInfraDataObj_gettersAndSetters_shouldRoundTrip() {
        KnowledgeEntryInfraDataObj obj = new KnowledgeEntryInfraDataObj();
        obj.setId("kn-1");
        obj.setOwnerId("user-1");
        obj.setTitle("Spring 事务");
        obj.setSummary("事务摘要");
        obj.setBody("事务正文");
        obj.setBodyFormat("markdown");

        TestIo.input("id", obj.getId());
        TestIo.input("ownerId", obj.getOwnerId());
        TestIo.input("title", obj.getTitle());
        TestIo.input("summary", obj.getSummary());
        TestIo.input("body", obj.getBody());
        TestIo.input("bodyFormat", obj.getBodyFormat());
        TestIo.output("id", obj.getId());
        TestIo.output("ownerId", obj.getOwnerId());
        TestIo.output("title", obj.getTitle());
        TestIo.output("summary", obj.getSummary());
        TestIo.output("body", obj.getBody());
        TestIo.output("bodyFormat", obj.getBodyFormat());

        assertPojo(obj, "kn-1", "user-1", "Spring 事务", "事务摘要", "事务正文", "markdown");
    }

    @Test
    void resumeSkillRelInfraDataObj_gettersAndSetters_shouldRoundTrip() {
        ResumeSkillRelInfraDataObj obj = new ResumeSkillRelInfraDataObj();
        obj.setResumeId("resume-1");
        obj.setSkillId("skill-1");
        obj.setSort(1);
        obj.setCreatedAt(LocalDateTime.of(2026, 1, 1, 10, 0));

        TestIo.input("resumeId", obj.getResumeId());
        TestIo.input("skillId", obj.getSkillId());
        TestIo.input("sort", obj.getSort());
        TestIo.input("createdAt", obj.getCreatedAt());
        TestIo.output("resumeId", obj.getResumeId());
        TestIo.output("skillId", obj.getSkillId());
        TestIo.output("sort", obj.getSort());
        TestIo.output("createdAt", obj.getCreatedAt());

        assertPojo(obj, "resume-1", "skill-1", 1, LocalDateTime.of(2026, 1, 1, 10, 0));
    }

    @Test
    void resumeProjectRelInfraDataObj_gettersAndSetters_shouldRoundTrip() {
        ResumeProjectRelInfraDataObj obj = new ResumeProjectRelInfraDataObj();
        obj.setResumeId("resume-1");
        obj.setProjectId("project-1");
        obj.setSort(1);
        obj.setCreatedAt(LocalDateTime.of(2026, 1, 1, 10, 0));

        TestIo.input("resumeId", obj.getResumeId());
        TestIo.input("projectId", obj.getProjectId());
        TestIo.input("sort", obj.getSort());
        TestIo.input("createdAt", obj.getCreatedAt());
        TestIo.output("resumeId", obj.getResumeId());
        TestIo.output("projectId", obj.getProjectId());
        TestIo.output("sort", obj.getSort());
        TestIo.output("createdAt", obj.getCreatedAt());

        assertPojo(obj, "resume-1", "project-1", 1, LocalDateTime.of(2026, 1, 1, 10, 0));
    }

    @Test
    void skillKnowledgeRelInfraDataObj_gettersAndSetters_shouldRoundTrip() {
        SkillKnowledgeRelInfraDataObj obj = new SkillKnowledgeRelInfraDataObj();
        obj.setSkillId("skill-1");
        obj.setKnowledgeId("kn-1");
        obj.setCreatedAt(LocalDateTime.of(2026, 1, 1, 10, 0));

        TestIo.input("skillId", obj.getSkillId());
        TestIo.input("knowledgeId", obj.getKnowledgeId());
        TestIo.input("createdAt", obj.getCreatedAt());
        TestIo.output("skillId", obj.getSkillId());
        TestIo.output("knowledgeId", obj.getKnowledgeId());
        TestIo.output("createdAt", obj.getCreatedAt());

        assertPojo(obj, "skill-1", "kn-1", LocalDateTime.of(2026, 1, 1, 10, 0));
    }

    // ---------- 断言辅助 ----------

    private void assertPojo(ResumeInfraDataObj obj, String id, String ownerId, String name, String targetPosition,
            String status, String templateId, String profileJson) {
        assertEquals(id, obj.getId());
        assertEquals(ownerId, obj.getOwnerId());
        assertEquals(name, obj.getName());
        assertEquals(targetPosition, obj.getTargetPosition());
        assertEquals(status, obj.getStatus());
        assertEquals(templateId, obj.getTemplateId());
        assertEquals(profileJson, obj.getProfileJson());
    }

    private void assertPojo(SkillInfraDataObj obj, String id, String ownerId, String name, String category,
            Integer proficiency, Integer years, String description) {
        assertEquals(id, obj.getId());
        assertEquals(ownerId, obj.getOwnerId());
        assertEquals(name, obj.getName());
        assertEquals(category, obj.getCategory());
        assertEquals(proficiency, obj.getProficiency());
        assertEquals(years, obj.getYears());
        assertEquals(description, obj.getDescription());
    }

    private void assertPojo(ProjectExperienceInfraDataObj obj, String id, String ownerId, String name,
            String organization, String role, String startDate, String endDate, String techStack, String highlights,
            String description) {
        assertEquals(id, obj.getId());
        assertEquals(ownerId, obj.getOwnerId());
        assertEquals(name, obj.getName());
        assertEquals(organization, obj.getOrganization());
        assertEquals(role, obj.getRole());
        assertEquals(startDate, obj.getStartDate());
        assertEquals(endDate, obj.getEndDate());
        assertEquals(techStack, obj.getTechStack());
        assertEquals(highlights, obj.getHighlights());
        assertEquals(description, obj.getDescription());
    }

    private void assertPojo(ResumeTemplateInfraDataObj obj, String id, String ownerId, String name, String description,
            String layoutJson, Boolean builtin) {
        assertEquals(id, obj.getId());
        assertEquals(ownerId, obj.getOwnerId());
        assertEquals(name, obj.getName());
        assertEquals(description, obj.getDescription());
        assertEquals(layoutJson, obj.getLayoutJson());
        assertEquals(builtin, obj.getBuiltin());
    }

    private void assertPojo(KnowledgeEntryInfraDataObj obj, String id, String ownerId, String title, String summary,
            String body, String bodyFormat) {
        assertEquals(id, obj.getId());
        assertEquals(ownerId, obj.getOwnerId());
        assertEquals(title, obj.getTitle());
        assertEquals(summary, obj.getSummary());
        assertEquals(body, obj.getBody());
        assertEquals(bodyFormat, obj.getBodyFormat());
    }

    private void assertPojo(ResumeSkillRelInfraDataObj obj, String resumeId, String skillId, Integer sort,
            LocalDateTime createdAt) {
        assertEquals(resumeId, obj.getResumeId());
        assertEquals(skillId, obj.getSkillId());
        assertEquals(sort, obj.getSort());
        assertEquals(createdAt, obj.getCreatedAt());
    }

    private void assertPojo(ResumeProjectRelInfraDataObj obj, String resumeId, String projectId, Integer sort,
            LocalDateTime createdAt) {
        assertEquals(resumeId, obj.getResumeId());
        assertEquals(projectId, obj.getProjectId());
        assertEquals(sort, obj.getSort());
        assertEquals(createdAt, obj.getCreatedAt());
    }

    private void assertPojo(SkillKnowledgeRelInfraDataObj obj, String skillId, String knowledgeId,
            LocalDateTime createdAt) {
        assertEquals(skillId, obj.getSkillId());
        assertEquals(knowledgeId, obj.getKnowledgeId());
        assertEquals(createdAt, obj.getCreatedAt());
    }

    private static void assertEquals(Object expected, Object actual) {
        org.junit.jupiter.api.Assertions.assertEquals(expected, actual);
    }
}
