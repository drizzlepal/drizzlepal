package com.drizzlepal.domains.resume.application;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.common.domain.port.DomainLogger;
import com.drizzlepal.domains.common.domain.port.ObjectStoragePortDomainPort;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.resume.application.dto.CreateResumeAppDto;
import com.drizzlepal.domains.resume.application.dto.ResumeAppDto;
import com.drizzlepal.domains.resume.application.dto.UpdateResumeAppDto;
import com.drizzlepal.domains.resume.application.model.ResumeQueryAppModel;
import com.drizzlepal.domains.resume.application.service.ResumeAppService;
import com.drizzlepal.domains.resume.application.service.ResumeAppServiceImpl;
import com.drizzlepal.domains.resume.application.support.InMemoryProjectExperienceRepository;
import com.drizzlepal.domains.resume.application.support.InMemoryResumeRepository;
import com.drizzlepal.domains.resume.application.support.InMemoryResumeTemplateRepository;
import com.drizzlepal.domains.resume.application.support.InMemorySkillRepository;
import com.drizzlepal.domains.resume.domain.exception.ResumeNotBelongToUserExceptionDomainException;
import com.drizzlepal.domains.resume.domain.exception.SkillNotFoundExceptionDomainException;
import com.drizzlepal.domains.resume.domain.model.aggregate.ProjectExperienceDomainAggregate;
import com.drizzlepal.domains.resume.domain.model.aggregate.ResumeTemplateDomainAggregate;
import com.drizzlepal.domains.resume.domain.model.aggregate.SkillDomainAggregate;
import com.drizzlepal.domains.resume.domain.model.enums.ResumeStatusDomainEnum;
import com.drizzlepal.domains.resume.domain.model.valueobject.ProjectExperienceIdDomainValueObj;
import com.drizzlepal.domains.resume.domain.model.valueobject.ResumeTemplateIdDomainValueObj;
import com.drizzlepal.domains.resume.domain.model.valueobject.SkillIdDomainValueObj;
import com.drizzlepal.domains.resume.domain.repository.ResumeAttachmentRepositoryDomainRepository;
import com.drizzlepal.domains.common.domain.port.ObjectStoragePortDomainPort;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

/** 简历应用服务单测：CRUD、属主校验、关联替换与批量装配。 */
class ResumeServiceImplTest {

    private InMemoryResumeRepository resumeRepository;

    private InMemorySkillRepository skillRepository;

    private InMemoryProjectExperienceRepository projectRepository;

    private InMemoryResumeTemplateRepository templateRepository;

    private ResumeAppService service;

    @BeforeEach
    void setUp() {
        resumeRepository = new InMemoryResumeRepository();
        skillRepository = new InMemorySkillRepository();
        projectRepository = new InMemoryProjectExperienceRepository();
        templateRepository = new InMemoryResumeTemplateRepository();
        service = new ResumeAppServiceImpl(resumeRepository, skillRepository, projectRepository, templateRepository,
                mock(ResumeAttachmentRepositoryDomainRepository.class),
                mock(ObjectStoragePortDomainPort.class),
                mock(DomainLogger.class));
    }

    @Test
    void create_shouldCreateDraftResume() {
        ResumeAppDto result = service
                .create(new CreateResumeAppDto("后端简历", "Java 工程师", "tpl-classic", "{\"fullName\":\"张三\"}"), "user-1");

        TestIo.input("name", "后端简历");
        TestIo.output("status", result.getStatus());
        assertEquals("后端简历", result.getName());
        assertEquals("DRAFT", result.getStatus());
        assertEquals("tpl-classic", result.getTemplateId());
        assertEquals("{\"fullName\":\"张三\"}", result.getProfile());
        assertNotNull(result.getCreatedAt());
        assertTrue(result.getSkills().isEmpty());
        assertTrue(result.getProjects().isEmpty());
    }

    @Test
    void findById_shouldRejectResumeOfOtherOwner() {
        ResumeAppDto created = service.create(new CreateResumeAppDto("共享简历", "Java 工程师", null, null), "user-1");

        TestIo.input("ownerId", "user-2");
        TestIo.output("exception", ResumeNotBelongToUserExceptionDomainException.class.getSimpleName());
        assertThrows(ResumeNotBelongToUserExceptionDomainException.class,
                () -> service.findById(created.getId(), "user-2"));
    }

    @Test
    void update_shouldChangeStatusNameAndProfile() {
        ResumeAppDto created = service.create(new CreateResumeAppDto("旧名称", "Java 工程师", null, null), "user-1");

        ResumeAppDto updated = service.update(new UpdateResumeAppDto(created.getId(), "新名称", "产品经理", null,
                "{\"summary\":\"简介\"}", ResumeStatusDomainEnum.COMPLETED), "user-1");

        TestIo.input("resumeId", created.getId());
        TestIo.output("status", updated.getStatus());
        assertEquals("新名称", updated.getName());
        assertEquals("产品经理", updated.getTargetPosition());
        assertEquals("COMPLETED", updated.getStatus());
        assertEquals("{\"summary\":\"简介\"}", updated.getProfile());
    }

    @Test
    void page_shouldFilterByKeywordAndStatus() {
        service.create(new CreateResumeAppDto("Java 简历", "Java 工程师", null, null), "user-1");
        ResumeAppDto second = service.create(new CreateResumeAppDto("产品简历", "产品经理", null, null), "user-1");
        service.update(
                new UpdateResumeAppDto(second.getId(), "产品简历", "产品经理", null, null, ResumeStatusDomainEnum.COMPLETED),
                "user-1");

        PageResult<ResumeAppDto> byKeyword = service.page(new ResumeQueryAppModel(1, 10, "Java", null), "user-1");
        PageResult<ResumeAppDto> byStatus = service.page(new ResumeQueryAppModel(1, 10, null, "COMPLETED"), "user-1");

        TestIo.input("keyword", "Java");
        TestIo.output("keywordTotal", byKeyword.getTotal());
        TestIo.output("completedTotal", byStatus.getTotal());
        assertEquals(1, byKeyword.getTotal());
        assertEquals("Java 简历", byKeyword.getRecords().get(0).getName());
        assertEquals(1, byStatus.getTotal());
        assertEquals("产品简历", byStatus.getRecords().get(0).getName());
    }

    @Test
    void findById_shouldAssembleSkillsProjectsAndTemplateName() {
        ResumeAppDto created = service.create(new CreateResumeAppDto("完整简历", "Java 工程师", "tpl-classic", null),
                "user-1");
        skillRepository.save(new SkillDomainAggregate(new SkillIdDomainValueObj("skill-1"), "user-1", "Java", "后端", 4,
                3, "多年经验", List.of("kn-1")));
        projectRepository.save(new ProjectExperienceDomainAggregate(new ProjectExperienceIdDomainValueObj("project-1"),
                "user-1", "交易中台", "某公司", "后端", "2023-01", "2024-06", "Spring", "性能提升30%", "核心服务重构"));
        templateRepository.save(new ResumeTemplateDomainAggregate(new ResumeTemplateIdDomainValueObj("tpl-classic"),
                null, "经典简历", "单栏排版", "{}", true));
        service.replaceSkills(created.getId(), List.of("skill-1"), "user-1");
        service.replaceProjects(created.getId(), List.of("project-1"), "user-1");

        ResumeAppDto result = service.findById(created.getId(), "user-1");

        TestIo.input("resumeId", created.getId());
        TestIo.output("skillCount", result.getSkills().size());
        assertEquals("经典简历", result.getTemplateName());
        assertEquals(1, result.getSkills().size());
        assertEquals("Java", result.getSkills().get(0).getName());
        assertEquals(List.of("kn-1"), result.getSkills().get(0).getKnowledgeIds());
        assertEquals(1, result.getProjects().size());
        assertEquals("交易中台", result.getProjects().get(0).getName());
    }

    @Test
    void replaceSkills_shouldPersistNormalizedSkillIds() {
        ResumeAppDto created = service.create(new CreateResumeAppDto("技能简历", "Java 工程师", null, null), "user-1");
        skillRepository.save(new SkillDomainAggregate(new SkillIdDomainValueObj("skill-1"), "user-1", "Java", "后端", 4,
                3, null, List.of()));

        service.replaceSkills(created.getId(), List.of("skill-1", "skill-1", " ", ""), "user-1");

        TestIo.input("skillIds", "skill-1,skill-1,");
        TestIo.output("stored", resumeRepository.resumeSkillIds(created.getId()));
        assertEquals(List.of("skill-1"), resumeRepository.resumeSkillIds(created.getId()));
    }

    @Test
    void replaceSkills_shouldRejectMissingSkill() {
        ResumeAppDto created = service.create(new CreateResumeAppDto("技能简历", "Java 工程师", null, null), "user-1");

        TestIo.input("skillId", "missing-skill");
        TestIo.output("exception", SkillNotFoundExceptionDomainException.class.getSimpleName());
        assertThrows(SkillNotFoundExceptionDomainException.class,
                () -> service.replaceSkills(created.getId(), List.of("missing-skill"), "user-1"));
    }

    @Test
    void delete_shouldRemoveResumeAndRelations() {
        ResumeAppDto created = service.create(new CreateResumeAppDto("待删简历", "Java 工程师", null, null), "user-1");
        skillRepository.save(new SkillDomainAggregate(new SkillIdDomainValueObj("skill-1"), "user-1", "Java", "后端", 4,
                3, null, List.of()));
        service.replaceSkills(created.getId(), List.of("skill-1"), "user-1");

        service.delete(created.getId(), "user-1");

        TestIo.input("resumeId", created.getId());
        TestIo.output("remaining", resumeRepository.all().size());
        assertTrue(resumeRepository.all().isEmpty());
        assertTrue(resumeRepository.resumeSkillIds(created.getId()).isEmpty());
    }

}
