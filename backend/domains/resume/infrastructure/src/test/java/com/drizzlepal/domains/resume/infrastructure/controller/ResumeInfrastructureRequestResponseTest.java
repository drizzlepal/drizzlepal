package com.drizzlepal.domains.resume.infrastructure.controller;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.resume.domain.model.enums.ResumeStatusDomainEnum;
import com.drizzlepal.domains.resume.infrastructure.controller.request.KnowledgeInfraRequest;
import com.drizzlepal.domains.resume.infrastructure.controller.request.ProjectInfraRequest;
import com.drizzlepal.domains.resume.infrastructure.controller.request.ReplaceProjectsInfraRequest;
import com.drizzlepal.domains.resume.infrastructure.controller.request.ReplaceSkillsInfraRequest;
import com.drizzlepal.domains.resume.infrastructure.controller.request.ResumeCreateInfraRequest;
import com.drizzlepal.domains.resume.infrastructure.controller.request.ResumeUpdateInfraRequest;
import com.drizzlepal.domains.resume.infrastructure.controller.request.SkillInfraRequest;
import com.drizzlepal.domains.resume.infrastructure.controller.request.TemplateInfraRequest;
import com.drizzlepal.domains.resume.infrastructure.controller.response.KnowledgeInfraResult;
import com.drizzlepal.domains.resume.infrastructure.controller.response.ProjectInfraResult;
import com.drizzlepal.domains.resume.infrastructure.controller.response.ResumeInfraResult;
import com.drizzlepal.domains.resume.infrastructure.controller.response.ResumePageInfraResult;
import com.drizzlepal.domains.resume.infrastructure.controller.response.SkillInfraResult;
import com.drizzlepal.domains.resume.infrastructure.controller.response.TemplateInfraResult;

/** 简历基础设施请求与响应单测：构造函数、getter/setter 与字段圆润。 */
class ResumeInfrastructureRequestResponseTest {

    @Test
    void replaceSkillsInfraRequest_getterSetter_shouldRoundTrip() {
        ReplaceSkillsInfraRequest req = new ReplaceSkillsInfraRequest();
        req.setSkillIds(List.of("skill-1", "skill-2"));

        TestIo.input("skillIds", req.getSkillIds());
        List<String> out = req.getSkillIds();
        TestIo.output("skillIds", out);

        org.junit.jupiter.api.Assertions.assertEquals(List.of("skill-1", "skill-2"), out);
    }

    @Test
    void replaceProjectsInfraRequest_getterSetter_shouldRoundTrip() {
        ReplaceProjectsInfraRequest req = new ReplaceProjectsInfraRequest();
        req.setProjectIds(List.of("project-1"));

        TestIo.input("projectIds", req.getProjectIds());
        List<String> out = req.getProjectIds();
        TestIo.output("projectIds", out);

        org.junit.jupiter.api.Assertions.assertEquals(List.of("project-1"), out);
    }

    @Test
    void resumeUpdateInfraRequest_getterSetter_shouldRoundTrip() {
        ResumeUpdateInfraRequest req = new ResumeUpdateInfraRequest();
        req.setName("新名称");
        req.setTargetPosition("高级工程师");
        req.setTemplateId("tpl-2");
        req.setProfile("{\"summary\":\"new\"}");
        req.setStatus(ResumeStatusDomainEnum.COMPLETED);

        TestIo.input("name", req.getName());
        TestIo.input("targetPosition", req.getTargetPosition());
        TestIo.input("templateId", req.getTemplateId());
        TestIo.input("profile", req.getProfile());
        TestIo.input("status", req.getStatus());
        TestIo.output("name", req.getName());
        TestIo.output("targetPosition", req.getTargetPosition());
        TestIo.output("templateId", req.getTemplateId());
        TestIo.output("profile", req.getProfile());
        TestIo.output("status", req.getStatus());

        org.junit.jupiter.api.Assertions.assertEquals("新名称", req.getName());
        org.junit.jupiter.api.Assertions.assertEquals("高级工程师", req.getTargetPosition());
        org.junit.jupiter.api.Assertions.assertEquals("tpl-2", req.getTemplateId());
        org.junit.jupiter.api.Assertions.assertEquals("{\"summary\":\"new\"}", req.getProfile());
        org.junit.jupiter.api.Assertions.assertEquals(ResumeStatusDomainEnum.COMPLETED, req.getStatus());
    }

    @Test
    void templateInfraRequest_getterSetter_shouldRoundTrip() {
        TemplateInfraRequest req = new TemplateInfraRequest();
        req.setName("我的模板");
        req.setDescription("自定义描述");
        req.setLayout("{\"columns\":2}");

        TestIo.input("name", req.getName());
        TestIo.input("description", req.getDescription());
        TestIo.input("layout", req.getLayout());
        TestIo.output("name", req.getName());
        TestIo.output("description", req.getDescription());
        TestIo.output("layout", req.getLayout());

        org.junit.jupiter.api.Assertions.assertEquals("我的模板", req.getName());
        org.junit.jupiter.api.Assertions.assertEquals("自定义描述", req.getDescription());
        org.junit.jupiter.api.Assertions.assertEquals("{\"columns\":2}", req.getLayout());
    }

    @Test
    void knowledgeInfraRequest_getterSetter_shouldRoundTrip() {
        KnowledgeInfraRequest req = new KnowledgeInfraRequest();
        req.setTitle("Spring 事务");
        req.setSummary("事务摘要");
        req.setBody("事务正文");
        req.setBodyFormat("markdown");
        req.setSkillIds(List.of("skill-1"));

        TestIo.input("title", req.getTitle());
        TestIo.input("summary", req.getSummary());
        TestIo.input("body", req.getBody());
        TestIo.input("bodyFormat", req.getBodyFormat());
        TestIo.input("skillIds", req.getSkillIds());
        TestIo.output("title", req.getTitle());
        TestIo.output("summary", req.getSummary());
        TestIo.output("body", req.getBody());
        TestIo.output("bodyFormat", req.getBodyFormat());
        TestIo.output("skillIds", req.getSkillIds());

        org.junit.jupiter.api.Assertions.assertEquals("Spring 事务", req.getTitle());
        org.junit.jupiter.api.Assertions.assertEquals("事务摘要", req.getSummary());
        org.junit.jupiter.api.Assertions.assertEquals("事务正文", req.getBody());
        org.junit.jupiter.api.Assertions.assertEquals("markdown", req.getBodyFormat());
        org.junit.jupiter.api.Assertions.assertEquals(List.of("skill-1"), req.getSkillIds());
    }

    @Test
    void projectInfraRequest_getterSetter_shouldRoundTrip() {
        ProjectInfraRequest req = new ProjectInfraRequest();
        req.setName("交易中台");
        req.setOrganization("某公司");
        req.setRole("后端");
        req.setStartDate("2023-01");
        req.setEndDate("2024-06");
        req.setTechStack("Spring");
        req.setHighlights("性能提升30%");
        req.setDescription("核心重构");

        TestIo.input("name", req.getName());
        TestIo.input("organization", req.getOrganization());
        TestIo.input("role", req.getRole());
        TestIo.input("startDate", req.getStartDate());
        TestIo.input("endDate", req.getEndDate());
        TestIo.input("techStack", req.getTechStack());
        TestIo.input("highlights", req.getHighlights());
        TestIo.input("description", req.getDescription());
        TestIo.output("name", req.getName());
        TestIo.output("organization", req.getOrganization());
        TestIo.output("role", req.getRole());
        TestIo.output("startDate", req.getStartDate());
        TestIo.output("endDate", req.getEndDate());
        TestIo.output("techStack", req.getTechStack());
        TestIo.output("highlights", req.getHighlights());
        TestIo.output("description", req.getDescription());

        org.junit.jupiter.api.Assertions.assertEquals("交易中台", req.getName());
        org.junit.jupiter.api.Assertions.assertEquals("某公司", req.getOrganization());
        org.junit.jupiter.api.Assertions.assertEquals("后端", req.getRole());
        org.junit.jupiter.api.Assertions.assertEquals("2023-01", req.getStartDate());
        org.junit.jupiter.api.Assertions.assertEquals("2024-06", req.getEndDate());
        org.junit.jupiter.api.Assertions.assertEquals("Spring", req.getTechStack());
        org.junit.jupiter.api.Assertions.assertEquals("性能提升30%", req.getHighlights());
        org.junit.jupiter.api.Assertions.assertEquals("核心重构", req.getDescription());
    }

    @Test
    void skillInfraRequest_getterSetter_shouldRoundTrip() {
        SkillInfraRequest req = new SkillInfraRequest();
        req.setName("Java");
        req.setCategory("后端");
        req.setProficiency(4);
        req.setYears(3);
        req.setDescription("多年经验");

        TestIo.input("name", req.getName());
        TestIo.input("category", req.getCategory());
        TestIo.input("proficiency", req.getProficiency());
        TestIo.input("years", req.getYears());
        TestIo.input("description", req.getDescription());
        TestIo.output("name", req.getName());
        TestIo.output("category", req.getCategory());
        TestIo.output("proficiency", req.getProficiency());
        TestIo.output("years", req.getYears());
        TestIo.output("description", req.getDescription());

        org.junit.jupiter.api.Assertions.assertEquals("Java", req.getName());
        org.junit.jupiter.api.Assertions.assertEquals("后端", req.getCategory());
        org.junit.jupiter.api.Assertions.assertEquals(Integer.valueOf(4), req.getProficiency());
        org.junit.jupiter.api.Assertions.assertEquals(Integer.valueOf(3), req.getYears());
        org.junit.jupiter.api.Assertions.assertEquals("多年经验", req.getDescription());
    }

    @Test
    void resumeCreateInfraRequest_getterSetter_shouldRoundTrip() {
        ResumeCreateInfraRequest req = new ResumeCreateInfraRequest();
        req.setName("后端简历");
        req.setTargetPosition("Java 工程师");
        req.setTemplateId("tpl-1");
        req.setProfile("{\"summary\":\"hi\"}");

        TestIo.input("name", req.getName());
        TestIo.input("targetPosition", req.getTargetPosition());
        TestIo.input("templateId", req.getTemplateId());
        TestIo.input("profile", req.getProfile());
        TestIo.output("name", req.getName());
        TestIo.output("targetPosition", req.getTargetPosition());
        TestIo.output("templateId", req.getTemplateId());
        TestIo.output("profile", req.getProfile());

        org.junit.jupiter.api.Assertions.assertEquals("后端简历", req.getName());
        org.junit.jupiter.api.Assertions.assertEquals("Java 工程师", req.getTargetPosition());
        org.junit.jupiter.api.Assertions.assertEquals("tpl-1", req.getTemplateId());
        org.junit.jupiter.api.Assertions.assertEquals("{\"summary\":\"hi\"}", req.getProfile());
    }

    @Test
    void resumeInfraResult_constructorAndGetters_shouldRoundTrip() {
        LocalDateTime createdAt = LocalDateTime.of(2026, 1, 1, 10, 0);
        ResumeInfraResult result = new ResumeInfraResult("resume-1", "后端简历", "Java 工程师", "DRAFT", "tpl-1",
                "经典简历", "{}", List.of(), List.of(), createdAt);

        TestIo.input("id", result.getId());
        TestIo.input("name", result.getName());
        TestIo.input("targetPosition", result.getTargetPosition());
        TestIo.input("status", result.getStatus());
        TestIo.input("templateId", result.getTemplateId());
        TestIo.input("templateName", result.getTemplateName());
        TestIo.input("profile", result.getProfile());
        TestIo.input("skills", result.getSkills());
        TestIo.input("projects", result.getProjects());
        TestIo.input("createdAt", result.getCreatedAt());
        TestIo.output("id", result.getId());
        TestIo.output("name", result.getName());
        TestIo.output("targetPosition", result.getTargetPosition());
        TestIo.output("status", result.getStatus());
        TestIo.output("templateId", result.getTemplateId());
        TestIo.output("templateName", result.getTemplateName());
        TestIo.output("profile", result.getProfile());
        TestIo.output("skills", result.getSkills());
        TestIo.output("projects", result.getProjects());
        TestIo.output("createdAt", result.getCreatedAt());

        org.junit.jupiter.api.Assertions.assertEquals("resume-1", result.getId());
        org.junit.jupiter.api.Assertions.assertEquals("后端简历", result.getName());
        org.junit.jupiter.api.Assertions.assertEquals("Java 工程师", result.getTargetPosition());
        org.junit.jupiter.api.Assertions.assertEquals("DRAFT", result.getStatus());
        org.junit.jupiter.api.Assertions.assertEquals("tpl-1", result.getTemplateId());
        org.junit.jupiter.api.Assertions.assertEquals("经典简历", result.getTemplateName());
        org.junit.jupiter.api.Assertions.assertEquals("{}", result.getProfile());
        org.junit.jupiter.api.Assertions.assertEquals(List.of(), result.getSkills());
        org.junit.jupiter.api.Assertions.assertEquals(List.of(), result.getProjects());
        org.junit.jupiter.api.Assertions.assertEquals(createdAt, result.getCreatedAt());
    }

    @Test
    void resumePageInfraResult_constructorAndGetters_shouldRoundTrip() {
        LocalDateTime createdAt = LocalDateTime.of(2026, 1, 1, 10, 0);
        ResumeInfraResult record = new ResumeInfraResult("resume-1", "后端简历", "Java 工程师", "DRAFT", "tpl-1",
                "经典简历", "{}", List.of(), List.of(), createdAt);
        ResumePageInfraResult result = new ResumePageInfraResult(List.of(record), 1, 1, 20);

        TestIo.input("records", result.getRecords());
        TestIo.input("total", result.getTotal());
        TestIo.input("page", result.getPage());
        TestIo.input("size", result.getSize());
        TestIo.output("records", result.getRecords());
        TestIo.output("total", result.getTotal());
        TestIo.output("page", result.getPage());
        TestIo.output("size", result.getSize());

        org.junit.jupiter.api.Assertions.assertEquals(1, result.getRecords().size());
        org.junit.jupiter.api.Assertions.assertEquals(1L, result.getTotal());
        org.junit.jupiter.api.Assertions.assertEquals(1, result.getPage());
        org.junit.jupiter.api.Assertions.assertEquals(20, result.getSize());
    }

    @Test
    void skillInfraResult_constructorAndGetters_shouldRoundTrip() {
        LocalDateTime createdAt = LocalDateTime.of(2026, 1, 1, 10, 0);
        SkillInfraResult result = new SkillInfraResult("skill-1", "Java", "后端", 4, 3, "多年经验", List.of("kn-1"),
                createdAt);

        TestIo.input("id", result.getId());
        TestIo.input("name", result.getName());
        TestIo.input("category", result.getCategory());
        TestIo.input("proficiency", result.getProficiency());
        TestIo.input("years", result.getYears());
        TestIo.input("description", result.getDescription());
        TestIo.input("knowledgeIds", result.getKnowledgeIds());
        TestIo.input("createdAt", result.getCreatedAt());
        TestIo.output("id", result.getId());
        TestIo.output("name", result.getName());
        TestIo.output("category", result.getCategory());
        TestIo.output("proficiency", result.getProficiency());
        TestIo.output("years", result.getYears());
        TestIo.output("description", result.getDescription());
        TestIo.output("knowledgeIds", result.getKnowledgeIds());
        TestIo.output("createdAt", result.getCreatedAt());

        org.junit.jupiter.api.Assertions.assertEquals("skill-1", result.getId());
        org.junit.jupiter.api.Assertions.assertEquals("Java", result.getName());
        org.junit.jupiter.api.Assertions.assertEquals("后端", result.getCategory());
        org.junit.jupiter.api.Assertions.assertEquals(4, result.getProficiency());
        org.junit.jupiter.api.Assertions.assertEquals(Integer.valueOf(3), result.getYears());
        org.junit.jupiter.api.Assertions.assertEquals("多年经验", result.getDescription());
        org.junit.jupiter.api.Assertions.assertEquals(List.of("kn-1"), result.getKnowledgeIds());
        org.junit.jupiter.api.Assertions.assertEquals(createdAt, result.getCreatedAt());
    }

    @Test
    void projectInfraResult_constructorAndGetters_shouldRoundTrip() {
        LocalDateTime createdAt = LocalDateTime.of(2026, 1, 1, 10, 0);
        ProjectInfraResult result = new ProjectInfraResult("project-1", "交易中台", "某公司", "后端", "2023-01", "2024-06",
                "Spring", "性能提升30%", "核心重构", createdAt);

        TestIo.input("id", result.getId());
        TestIo.input("name", result.getName());
        TestIo.input("organization", result.getOrganization());
        TestIo.input("role", result.getRole());
        TestIo.input("startDate", result.getStartDate());
        TestIo.input("endDate", result.getEndDate());
        TestIo.input("techStack", result.getTechStack());
        TestIo.input("highlights", result.getHighlights());
        TestIo.input("description", result.getDescription());
        TestIo.input("createdAt", result.getCreatedAt());
        TestIo.output("id", result.getId());
        TestIo.output("name", result.getName());
        TestIo.output("organization", result.getOrganization());
        TestIo.output("role", result.getRole());
        TestIo.output("startDate", result.getStartDate());
        TestIo.output("endDate", result.getEndDate());
        TestIo.output("techStack", result.getTechStack());
        TestIo.output("highlights", result.getHighlights());
        TestIo.output("description", result.getDescription());
        TestIo.output("createdAt", result.getCreatedAt());

        org.junit.jupiter.api.Assertions.assertEquals("project-1", result.getId());
        org.junit.jupiter.api.Assertions.assertEquals("交易中台", result.getName());
        org.junit.jupiter.api.Assertions.assertEquals("某公司", result.getOrganization());
        org.junit.jupiter.api.Assertions.assertEquals("后端", result.getRole());
        org.junit.jupiter.api.Assertions.assertEquals("2023-01", result.getStartDate());
        org.junit.jupiter.api.Assertions.assertEquals("2024-06", result.getEndDate());
        org.junit.jupiter.api.Assertions.assertEquals("Spring", result.getTechStack());
        org.junit.jupiter.api.Assertions.assertEquals("性能提升30%", result.getHighlights());
        org.junit.jupiter.api.Assertions.assertEquals("核心重构", result.getDescription());
        org.junit.jupiter.api.Assertions.assertEquals(createdAt, result.getCreatedAt());
    }

    @Test
    void templateInfraResult_constructorAndGetters_shouldRoundTrip() {
        LocalDateTime createdAt = LocalDateTime.of(2026, 1, 1, 10, 0);
        TemplateInfraResult result = new TemplateInfraResult("tpl-1", "经典简历", "内置模板", "{\"columns\":1}", true,
                createdAt);

        TestIo.input("id", result.getId());
        TestIo.input("name", result.getName());
        TestIo.input("description", result.getDescription());
        TestIo.input("layout", result.getLayout());
        TestIo.input("builtin", result.isBuiltin());
        TestIo.input("createdAt", result.getCreatedAt());
        TestIo.output("id", result.getId());
        TestIo.output("name", result.getName());
        TestIo.output("description", result.getDescription());
        TestIo.output("layout", result.getLayout());
        TestIo.output("builtin", result.isBuiltin());
        TestIo.output("createdAt", result.getCreatedAt());

        org.junit.jupiter.api.Assertions.assertEquals("tpl-1", result.getId());
        org.junit.jupiter.api.Assertions.assertEquals("经典简历", result.getName());
        org.junit.jupiter.api.Assertions.assertEquals("内置模板", result.getDescription());
        org.junit.jupiter.api.Assertions.assertEquals("{\"columns\":1}", result.getLayout());
        org.junit.jupiter.api.Assertions.assertTrue(result.isBuiltin());
        org.junit.jupiter.api.Assertions.assertEquals(createdAt, result.getCreatedAt());
    }

    @Test
    void knowledgeInfraResult_constructorAndGetters_shouldRoundTrip() {
        LocalDateTime createdAt = LocalDateTime.of(2026, 1, 1, 10, 0);
        KnowledgeInfraResult result = new KnowledgeInfraResult("kn-1", "Spring 事务", "事务摘要", "事务正文", "markdown",
                List.of("skill-1"), createdAt);

        TestIo.input("id", result.getId());
        TestIo.input("title", result.getTitle());
        TestIo.input("summary", result.getSummary());
        TestIo.input("body", result.getBody());
        TestIo.input("bodyFormat", result.getBodyFormat());
        TestIo.input("skillIds", result.getSkillIds());
        TestIo.input("createdAt", result.getCreatedAt());
        TestIo.output("id", result.getId());
        TestIo.output("title", result.getTitle());
        TestIo.output("summary", result.getSummary());
        TestIo.output("body", result.getBody());
        TestIo.output("bodyFormat", result.getBodyFormat());
        TestIo.output("skillIds", result.getSkillIds());
        TestIo.output("createdAt", result.getCreatedAt());

        org.junit.jupiter.api.Assertions.assertEquals("kn-1", result.getId());
        org.junit.jupiter.api.Assertions.assertEquals("Spring 事务", result.getTitle());
        org.junit.jupiter.api.Assertions.assertEquals("事务摘要", result.getSummary());
        org.junit.jupiter.api.Assertions.assertEquals("事务正文", result.getBody());
        org.junit.jupiter.api.Assertions.assertEquals("markdown", result.getBodyFormat());
        org.junit.jupiter.api.Assertions.assertEquals(List.of("skill-1"), result.getSkillIds());
        org.junit.jupiter.api.Assertions.assertEquals(createdAt, result.getCreatedAt());
    }
}
