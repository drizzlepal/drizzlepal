package com.drizzlepal.domains.resume.application.service;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.common.domain.port.DomainLogger;
import com.drizzlepal.domains.resume.application.dto.CreateProjectAppDto;
import com.drizzlepal.domains.resume.application.dto.ProjectAppDto;
import com.drizzlepal.domains.resume.application.dto.UpdateProjectAppDto;
import com.drizzlepal.domains.resume.application.service.ProjectAppService;
import com.drizzlepal.domains.resume.application.service.ProjectAppServiceImpl;
import com.drizzlepal.domains.resume.application.support.InMemoryProjectExperienceRepository;
import com.drizzlepal.domains.resume.domain.exception.ProjectExperienceNotFoundExceptionDomainException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

/** 项目经历应用服务单测：CRUD、属主校验、列表查询。 */
class ProjectAppServiceImplDomainServiceTest implements com.drizzlepal.domains.common.domain.service.DomainService {

    private InMemoryProjectExperienceRepository projectRepository;

    private ProjectAppService service;

    @BeforeEach
    void setUp() {
        projectRepository = new InMemoryProjectExperienceRepository();
        service = new ProjectAppServiceImpl(projectRepository, mock(DomainLogger.class));
    }

    @Test
    void create_shouldCreateProject() {
        TestIo.input("name", "交易中台");
        TestIo.output("organization", "某公司");
        ProjectAppDto result = service.create(new CreateProjectAppDto("交易中台", "某公司", "后端", "2023-01", "2024-06",
                "Spring", "性能提升30%", "核心服务重构"), "user-1");

        assertEquals("交易中台", result.getName());
        assertEquals("某公司", result.getOrganization());
        assertEquals("后端", result.getRole());
        assertEquals("2023-01", result.getStartDate());
        assertEquals("2024-06", result.getEndDate());
    }

    @Test
    void update_shouldUpdateProject() {
        ProjectAppDto created = service.create(new CreateProjectAppDto("旧项目", "旧公司", "角色", "2023-01", "2024-06",
                "Java", "亮点", "描述"), "user-1");

        TestIo.input("projectId", created.getId());
        TestIo.output("name", "新项目");
        ProjectAppDto updated = service.update(new UpdateProjectAppDto(created.getId(), "新项目", "新公司", "架构", "2024-01",
                null, "Go", "新亮点", "新描述"), "user-1");

        assertEquals("新项目", updated.getName());
        assertEquals("新公司", updated.getOrganization());
        assertEquals("架构", updated.getRole());
        assertEquals("2024-01", updated.getStartDate());
        assertNull(updated.getEndDate());
        assertEquals("Go", updated.getTechStack());
    }

    @Test
    void update_shouldThrowWhenNotOwner() {
        ProjectAppDto created = service.create(new CreateProjectAppDto("他人项目", "他人公司", "角色", "2023-01", "2024-06",
                "Java", "亮点", "描述"), "user-1");

        TestIo.input("ownerId", "user-2");
        TestIo.output("exception", ProjectExperienceNotFoundExceptionDomainException.class.getSimpleName());
        assertThrows(ProjectExperienceNotFoundExceptionDomainException.class,
                () -> service.update(new UpdateProjectAppDto(created.getId(), "篡改", "公司", "角色", "2023-01", "2024-06",
                        "Java", "亮点", "描述"), "user-2"));
    }

    @Test
    void delete_shouldDeleteProject() {
        ProjectAppDto created = service.create(new CreateProjectAppDto("待删项目", "公司", "角色", "2023-01", "2024-06",
                "Java", "亮点", "描述"), "user-1");

        TestIo.input("projectId", created.getId());
        service.delete(created.getId(), "user-1");
        TestIo.output("remaining", projectRepository.findByOwner("user-1").size());

        assertTrue(service.list("user-1").isEmpty());
    }

    @Test
    void list_shouldReturnProjectsByOwner() {
        service.create(new CreateProjectAppDto("项目 A", "公司 A", "角色", "2023-01", "2024-06", "Java", "亮点", "描述"),
                "user-1");
        service.create(new CreateProjectAppDto("项目 B", "公司 B", "角色", "2024-01", null, "Go", "亮点", "描述"), "user-2");

        List<ProjectAppDto> user1Projects = service.list("user-1");

        TestIo.input("ownerId", "user-1");
        TestIo.output("size", user1Projects.size());
        assertEquals(1, user1Projects.size());
        assertEquals("项目 A", user1Projects.get(0).getName());
    }

    @Test
    void list_shouldReturnEmptyWhenNoProjects() {
        TestIo.input("ownerId", "user-999");
        TestIo.output("size", service.list("user-999").size());

        assertTrue(service.list("user-999").isEmpty());
    }

}
