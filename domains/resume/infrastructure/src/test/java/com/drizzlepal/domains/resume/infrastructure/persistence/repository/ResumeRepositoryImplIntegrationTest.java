package com.drizzlepal.domains.resume.infrastructure.persistence.repository;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.resume.domain.model.aggregate.Resume;
import com.drizzlepal.domains.resume.domain.model.aggregate.ResumeTemplate;
import com.drizzlepal.domains.resume.domain.model.enums.ResumeStatus;
import com.drizzlepal.domains.resume.domain.model.valueobject.ResumeId;
import com.drizzlepal.domains.resume.domain.repository.ResumeRepository;
import com.drizzlepal.domains.resume.domain.repository.ResumeTemplateRepository;
import com.drizzlepal.domains.resume.infrastructure.AbstractIntegrationTest;
import com.drizzlepal.domains.resume.infrastructure.persistence.dataobject.ResumeDO;
import com.drizzlepal.domains.resume.infrastructure.persistence.mapper.ResumeMapper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** 简历仓储集成测试（Testcontainers + PostgreSQL）：主档、审计、分页与关联表读写。 */
class ResumeRepositoryImplIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private ResumeRepository resumeRepository;

    @Autowired
    private ResumeTemplateRepository templateRepository;

    @Autowired
    private ResumeMapper resumeMapper;

    @Test
    void saveAndFindById_shouldReturnResumeWithRelations() {
        Resume saved = resumeRepository.save(resume("resume-1", "user-1", "后端简历", ResumeStatus.DRAFT));
        resumeRepository.replaceSkills("resume-1", List.of("skill-1", "skill-2"));
        resumeRepository.replaceProjects("resume-1", List.of("project-1"));

        Optional<Resume> found = resumeRepository.findById(new ResumeId("resume-1"));

        TestIo.input("resumeId", "resume-1");
        TestIo.output("found", found.isPresent());
        assertTrue(found.isPresent());
        assertEquals("后端简历", found.get().getName());
        assertEquals(ResumeStatus.DRAFT, found.get().getStatus());
        assertEquals(List.of("skill-1", "skill-2"), found.get().getSkillIds());
        assertEquals(List.of("project-1"), found.get().getProjectIds());
        assertEquals("operator-1", saved.getCreatedBy());
        assertEquals("operator-1", saved.getUpdatedBy());
    }

    @Test
    void save_shouldPersistOperatorAuditFields() {
        resumeRepository.save(resume("resume-audit", "user-1", "审计简历", ResumeStatus.DRAFT));

        ResumeDO dataObject = resumeMapper.selectById("resume-audit");

        TestIo.input("operatorId", "operator-1");
        TestIo.output("createdBy", dataObject.getCreatedBy());
        assertEquals("operator-1", dataObject.getCreatedBy());
        assertEquals("operator-1", dataObject.getUpdatedBy());
    }

    @Test
    void deleteById_shouldSoftDeleteResume() {
        resumeRepository.save(resume("resume-delete", "user-1", "待删简历", ResumeStatus.DRAFT));
        resumeRepository.deleteRelationsByResumeId("resume-delete");

        resumeRepository.deleteById(new ResumeId("resume-delete"));

        ResumeDO dataObject = resumeMapper.selectById("resume-delete");

        TestIo.input("resumeId", "resume-delete");
        TestIo.output("deleted", dataObject.getDeleted());
        assertTrue(dataObject.getDeleted());
        assertFalse(resumeRepository.findById(new ResumeId("resume-delete")).isPresent());
        assertTrue(resumeRepository.resumeSkillIds("resume-delete").isEmpty());
    }

    @Test
    void findPage_shouldFilterByOwnerKeywordAndStatus() {
        resumeRepository.save(resume("resume-page-1", "user-1", "Alpha 简历", ResumeStatus.DRAFT));
        resumeRepository.save(resume("resume-page-2", "user-1", "Beta 简历", ResumeStatus.COMPLETED));
        resumeRepository.save(resume("resume-page-3", "user-2", "Alpha 简历", ResumeStatus.DRAFT));

        var byKeyword = resumeRepository.findPage("user-1", "Alpha", null, 1, 10);
        var byStatus = resumeRepository.findPage("user-1", null, "COMPLETED", 1, 10);
        var byOtherOwner = resumeRepository.findPage("user-2", "Alpha", null, 1, 10);

        TestIo.input("keyword", "Alpha");
        TestIo.output("keywordTotal", byKeyword.getTotal());
        TestIo.output("completedTotal", byStatus.getTotal());
        assertEquals(1, byKeyword.getTotal());
        assertEquals("resume-page-1", byKeyword.getRecords().get(0).getId().getValue());
        assertEquals(1, byStatus.getTotal());
        assertEquals("resume-page-2", byStatus.getRecords().get(0).getId().getValue());
        assertEquals(1, byOtherOwner.getTotal());
        assertEquals("resume-page-3", byOtherOwner.getRecords().get(0).getId().getValue());
    }

    @Test
    void replaceSkillsAndProjects_shouldRebuildRelationsInOrder() {
        resumeRepository.save(resume("resume-rel", "user-1", "关联简历", ResumeStatus.DRAFT));
        resumeRepository.replaceSkills("resume-rel", List.of("skill-1", "skill-2"));
        resumeRepository.replaceProjects("resume-rel", List.of("project-2"));

        resumeRepository.replaceSkills("resume-rel", List.of("skill-3"));

        TestIo.input("resumeId", "resume-rel");
        TestIo.output("skillIds", resumeRepository.skillIdsByResumeIds(List.of("resume-rel")));
        assertEquals(List.of("skill-3"), resumeRepository.resumeSkillIds("resume-rel"));
        assertEquals(List.of("project-2"), resumeRepository.resumeProjectIds("resume-rel"));
        assertEquals(List.of("skill-3"), resumeRepository.skillIdsByResumeIds(List.of("resume-rel"))
                .get("resume-rel"));
        assertEquals(List.of("project-2"), resumeRepository.projectIdsByResumeIds(List.of("resume-rel"))
                .get("resume-rel"));
    }

    @Test
    void seed_shouldProvideThreeBuiltinTemplates() {
        List<ResumeTemplate> templates = templateRepository.findAll("user-1");

        TestIo.input("ownerId", "user-1");
        TestIo.output("builtinCount", templates.stream().filter(ResumeTemplate::isBuiltin).count());
        assertEquals(3, templates.stream().filter(ResumeTemplate::isBuiltin).count());
        assertTrue(templates.stream().allMatch(template -> template.getOwnerId() == null));
        assertTrue(templates.stream().map(ResumeTemplate::getId).map(id -> id.getValue()).distinct().count() == 3);
    }

    private Resume resume(String id, String ownerId, String name, ResumeStatus status) {
        return new Resume(new ResumeId(id), ownerId, name, "Java 工程师", status, null, "{\"summary\":\"简介\"}",
                List.of(), List.of());
    }

}
