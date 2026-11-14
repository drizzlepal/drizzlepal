package com.drizzlepal.domains.resume.application.service;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.common.domain.port.DomainLogger;
import com.drizzlepal.domains.resume.application.dto.CreateTemplateAppDto;
import com.drizzlepal.domains.resume.application.dto.TemplateAppDto;
import com.drizzlepal.domains.resume.application.dto.UpdateTemplateAppDto;
import com.drizzlepal.domains.resume.application.service.TemplateAppService;
import com.drizzlepal.domains.resume.application.service.TemplateAppServiceImpl;
import com.drizzlepal.domains.resume.application.support.InMemoryResumeTemplateRepository;
import com.drizzlepal.domains.resume.domain.model.aggregate.ResumeTemplateDomainAggregate;
import com.drizzlepal.domains.resume.domain.model.valueobject.ResumeTemplateIdDomainValueObj;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

/** 简历模板应用服务补充单测：自定义模板正常更新与删除。 */
class TemplateAppServiceImplTestDomainService implements com.drizzlepal.domains.common.domain.service.DomainService {

    private InMemoryResumeTemplateRepository templateRepository;

    private TemplateAppService service;

    @BeforeEach
    void setUp() {
        templateRepository = new InMemoryResumeTemplateRepository();
        service = new TemplateAppServiceImpl(templateRepository, mock(DomainLogger.class));
    }

    @Test
    void update_shouldUpdateCustomTemplate() {
        TemplateAppDto created = service.create(new CreateTemplateAppDto("我的模板", "自定义描述", "{\"sections\":[\"skills\"]}"),
                "user-1");

        TestIo.input("templateId", created.getId());
        TestIo.output("name", "改名模板");
        TemplateAppDto updated = service.update(new UpdateTemplateAppDto(created.getId(), "改名模板", "新描述",
                "{\"sections\":[\"profile\",\"skills\"]}"), "user-1");

        assertEquals("改名模板", updated.getName());
        assertEquals("新描述", updated.getDescription());
        assertEquals("{\"sections\":[\"profile\",\"skills\"]}", updated.getLayout());
        assertFalse(updated.isBuiltin());
    }

    @Test
    void delete_shouldDeleteCustomTemplate() {
        TemplateAppDto created = service.create(new CreateTemplateAppDto("待删模板", "描述", "{}"), "user-1");

        TestIo.input("templateId", created.getId());
        service.delete(created.getId(), "user-1");
        TestIo.output("remaining", templateRepository.findAll("user-1").size());

        List<TemplateAppDto> templates = service.list("user-1");
        assertTrue(templates.stream().noneMatch(t -> t.getId().equals(created.getId())));
    }

}
