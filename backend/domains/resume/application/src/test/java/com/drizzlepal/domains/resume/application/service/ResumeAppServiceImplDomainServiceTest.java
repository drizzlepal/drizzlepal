package com.drizzlepal.domains.resume.application.service;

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
import com.drizzlepal.domains.resume.application.support.InMemoryProjectExperienceRepository;
import com.drizzlepal.domains.resume.application.support.InMemoryResumeRepository;
import com.drizzlepal.domains.resume.application.support.InMemoryResumeTemplateRepository;
import com.drizzlepal.domains.resume.application.support.InMemorySkillRepository;
import com.drizzlepal.domains.resume.domain.exception.ResumeNotFoundExceptionDomainException;
import com.drizzlepal.domains.resume.domain.model.enums.ResumeStatusDomainEnum;
import com.drizzlepal.domains.resume.domain.model.valueobject.ResumeTemplateIdDomainValueObj;
import com.drizzlepal.domains.resume.domain.repository.ResumeAttachmentRepositoryDomainRepository;
import com.drizzlepal.domains.common.domain.port.ObjectStoragePortDomainPort;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

/** 简历应用服务补充单测：状态为空不更新、替换项目、简历不存在、空分页、无模板名称装配。 */
class ResumeAppServiceImplDomainServiceTest implements com.drizzlepal.domains.common.domain.service.DomainService {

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
    void update_shouldNotChangeStatusWhenNull() {
        ResumeAppDto created = service.create(new CreateResumeAppDto("状态简历", "Java 工程师", null, null), "user-1");

        TestIo.input("resumeId", created.getId());
        TestIo.output("beforeStatus", created.getStatus());
        ResumeAppDto updated = service.update(new UpdateResumeAppDto(created.getId(), "新名称", "产品经理", null,
                "{\"summary\":\"简介\"}", (ResumeStatusDomainEnum) null), "user-1");
        TestIo.output("afterStatus", updated.getStatus());

        assertEquals("DRAFT", updated.getStatus());
        assertEquals("新名称", updated.getName());
        assertEquals("产品经理", updated.getTargetPosition());
    }

    @Test
    void replaceProjects_shouldPersistNormalizedProjectIds() {
        ResumeAppDto created = service.create(new CreateResumeAppDto("项目简历", "Java 工程师", null, null), "user-1");
        projectRepository.save(new com.drizzlepal.domains.resume.domain.model.aggregate.ProjectExperienceDomainAggregate(
                new com.drizzlepal.domains.resume.domain.model.valueobject.ProjectExperienceIdDomainValueObj("project-1"),
                "user-1", "交易中台", "某公司", "后端", "2023-01", "2024-06", "Spring", "性能提升30%", "核心服务重构"));

        service.replaceProjects(created.getId(), List.of("project-1", "project-1", " ", ""), "user-1");

        TestIo.input("projectIds", "project-1,project-1,");
        TestIo.output("stored", resumeRepository.resumeProjectIds(created.getId()));
        assertEquals(List.of("project-1"), resumeRepository.resumeProjectIds(created.getId()));
    }

    @Test
    void findById_shouldThrowWhenResumeNotFound() {
        TestIo.input("resumeId", "nonexistent-resume");
        TestIo.output("exception", ResumeNotFoundExceptionDomainException.class.getSimpleName());
        assertThrows(ResumeNotFoundExceptionDomainException.class,
                () -> service.findById("nonexistent-resume", "user-1"));
    }

    @Test
    void page_shouldReturnEmptyWhenNoResumes() {
        PageResult<ResumeAppDto> page = service.page(new ResumeQueryAppModel(1, 10, null, null), "user-1");

        TestIo.input("ownerId", "user-1");
        TestIo.output("total", page.getTotal());
        assertTrue(page.getRecords().isEmpty());
        assertEquals(0, page.getTotal());
    }

    @Test
    void findById_shouldReturnNullTemplateNameWhenNoTemplate() {
        ResumeAppDto created = service.create(new CreateResumeAppDto("无模板简历", "Java 工程师", null, null), "user-1");

        TestIo.input("resumeId", created.getId());
        TestIo.output("templateName", service.findById(created.getId(), "user-1").getTemplateName());
        assertNull(service.findById(created.getId(), "user-1").getTemplateName());
    }

}
