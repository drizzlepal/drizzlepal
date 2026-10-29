package com.drizzlepal.domains.resume.application;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.common.domain.port.DomainLogger;
import com.drizzlepal.domains.resume.application.dto.CreateTemplateCommand;
import com.drizzlepal.domains.resume.application.dto.TemplateResult;
import com.drizzlepal.domains.resume.application.dto.UpdateTemplateCommand;
import com.drizzlepal.domains.resume.application.service.TemplateService;
import com.drizzlepal.domains.resume.application.service.TemplateServiceImpl;
import com.drizzlepal.domains.resume.application.support.InMemoryResumeTemplateRepository;
import com.drizzlepal.domains.resume.domain.exception.BuiltinTemplateOperationException;
import com.drizzlepal.domains.resume.domain.exception.ResumeTemplateNotFoundException;
import com.drizzlepal.domains.resume.domain.model.aggregate.ResumeTemplate;
import com.drizzlepal.domains.resume.domain.model.valueobject.ResumeTemplateId;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

/** 简历模板应用服务单测：内置模板只读 + 自定义模板 CRUD。 */
class TemplateServiceImplTest {

    private InMemoryResumeTemplateRepository templateRepository;

    private TemplateService service;

    @BeforeEach
    void setUp() {
        templateRepository = new InMemoryResumeTemplateRepository();
        templateRepository.save(new ResumeTemplate(new ResumeTemplateId("tpl-classic"), null, "经典简历", "单栏排版",
                "{\"sections\":[\"profile\"]}", true));
        service = new TemplateServiceImpl(templateRepository, mock(DomainLogger.class));
    }

    @Test
    void list_shouldReturnBuiltinAndOwnTemplates() {
        service.create(new CreateTemplateCommand("我的模板", "自定义", "{\"sections\":[\"skills\"]}"), "user-1");

        List<TemplateResult> templates = service.list("user-1");

        TestIo.input("ownerId", "user-1");
        TestIo.output("size", templates.size());
        assertEquals(2, templates.size());
        assertTrue(templates.get(0).isBuiltin());
        assertEquals("经典简历", templates.get(0).getName());
        assertEquals("我的模板", templates.get(1).getName());
        assertEquals("{\"sections\":[\"skills\"]}", templates.get(1).getLayout());
    }

    @Test
    void create_shouldCreateCustomTemplate() {
        TemplateResult result = service
                .create(new CreateTemplateCommand("我的模板", "自定义", "{\"accentColor\":\"#ff0000\"}"), "user-1");

        TestIo.input("name", "我的模板");
        TestIo.output("builtin", result.isBuiltin());
        assertEquals("我的模板", result.getName());
        assertEquals("{\"accentColor\":\"#ff0000\"}", result.getLayout());
        assertTrue(!result.isBuiltin());
    }

    @Test
    void update_shouldRejectBuiltinTemplate() {
        TestIo.input("templateId", "tpl-classic");
        TestIo.output("exception", BuiltinTemplateOperationException.class.getSimpleName());
        assertThrows(BuiltinTemplateOperationException.class,
                () -> service.update(new UpdateTemplateCommand("tpl-classic", "改名", null, "{}"), "user-1"));
    }

    @Test
    void delete_shouldRejectBuiltinTemplate() {
        TestIo.input("templateId", "tpl-classic");
        TestIo.output("exception", BuiltinTemplateOperationException.class.getSimpleName());
        assertThrows(BuiltinTemplateOperationException.class, () -> service.delete("tpl-classic", "user-1"));
    }

    @Test
    void update_shouldRejectTemplateOfOtherOwner() {
        TemplateResult created = service.create(new CreateTemplateCommand("我的模板", "自定义", "{}"), "user-1");

        TestIo.input("ownerId", "user-2");
        TestIo.output("exception", ResumeTemplateNotFoundException.class.getSimpleName());
        assertThrows(ResumeTemplateNotFoundException.class,
                () -> service.update(new UpdateTemplateCommand(created.getId(), "改名", null, "{}"), "user-2"));
    }

}
