package com.drizzlepal.domains.resume.application.service;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.common.domain.port.DomainLogger;
import com.drizzlepal.domains.resume.application.dto.CreateSkillAppDto;
import com.drizzlepal.domains.resume.application.dto.SkillAppDto;
import com.drizzlepal.domains.resume.application.dto.UpdateSkillAppDto;
import com.drizzlepal.domains.resume.application.service.SkillAppService;
import com.drizzlepal.domains.resume.application.service.SkillAppServiceImpl;
import com.drizzlepal.domains.resume.application.support.InMemoryKnowledgeEntryRepository;
import com.drizzlepal.domains.resume.application.support.InMemorySkillRepository;
import com.drizzlepal.domains.resume.domain.model.aggregate.KnowledgeEntryDomainAggregate;
import com.drizzlepal.domains.resume.domain.model.valueobject.KnowledgeEntryIdDomainValueObj;
import com.drizzlepal.domains.resume.domain.model.valueobject.SkillIdDomainValueObj;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

/** 技能应用服务补充单测：按 ID 查询、正常更新。 */
class SkillAppServiceImplTestDomainService implements com.drizzlepal.domains.common.domain.service.DomainService {

    private InMemorySkillRepository skillRepository;

    private InMemoryKnowledgeEntryRepository knowledgeEntryRepository;

    private SkillAppService service;

    @BeforeEach
    void setUp() {
        skillRepository = new InMemorySkillRepository();
        knowledgeEntryRepository = new InMemoryKnowledgeEntryRepository();
        service = new SkillAppServiceImpl(skillRepository, knowledgeEntryRepository, mock(DomainLogger.class));
    }

    @Test
    void findById_shouldReturnSkillWithKnowledgeIds() {
        SkillAppDto created = service.create(new CreateSkillAppDto("Java", "后端", 4, 3, "多年经验"), "user-1");
        knowledgeEntryRepository.save(new KnowledgeEntryDomainAggregate(new KnowledgeEntryIdDomainValueObj("kn-1"),
                "user-1", "JVM 调优", "摘要", "正文", "MARKDOWN", List.of()));
        service.replaceKnowledge(created.getId(), List.of("kn-1"), "user-1");

        TestIo.input("skillId", created.getId());
        TestIo.output("knowledgeIds", service.findById(created.getId(), "user-1").getKnowledgeIds());
        SkillAppDto result = service.findById(created.getId(), "user-1");

        assertEquals("Java", result.getName());
        assertEquals(List.of("kn-1"), result.getKnowledgeIds());
        assertNotNull(result.getCreatedAt());
    }

    @Test
    void update_shouldUpdateSkillFields() {
        SkillAppDto created = service.create(new CreateSkillAppDto("Java", "后端", 4, 3, "多年经验"), "user-1");

        TestIo.input("skillId", created.getId());
        TestIo.output("proficiency", 5);
        SkillAppDto updated = service.update(new UpdateSkillAppDto(created.getId(), "Java 高级", "后端", 5, 5,
                "精通多年"), "user-1");

        assertEquals("Java 高级", updated.getName());
        assertEquals(5, updated.getProficiency());
        assertEquals(Integer.valueOf(5), updated.getYears());
        assertEquals("精通多年", updated.getDescription());
        assertTrue(updated.getKnowledgeIds().isEmpty());
    }

}
