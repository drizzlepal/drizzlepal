package com.drizzlepal.domains.resume.application;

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
import com.drizzlepal.domains.resume.domain.exception.KnowledgeEntryNotFoundExceptionDomainException;
import com.drizzlepal.domains.resume.domain.exception.SkillNotFoundExceptionDomainException;
import com.drizzlepal.domains.resume.domain.model.aggregate.KnowledgeEntryDomainAggregate;
import com.drizzlepal.domains.resume.domain.model.valueobject.KnowledgeEntryIdDomainValueObj;
import com.drizzlepal.domains.resume.domain.model.valueobject.SkillIdDomainValueObj;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

/** 技能应用服务单测：CRUD、熟练度校验、属主校验与知识关联替换。 */
class SkillServiceImplTest {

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
    void create_shouldCreateSkillWithoutKnowledge() {
        SkillAppDto result = service.create(new CreateSkillAppDto("Java", "后端", 4, 3, "多年经验"), "user-1");

        TestIo.input("name", "Java");
        TestIo.output("proficiency", result.getProficiency());
        assertEquals("Java", result.getName());
        assertEquals("后端", result.getCategory());
        assertEquals(4, result.getProficiency());
        assertEquals(Integer.valueOf(3), result.getYears());
        assertTrue(result.getKnowledgeIds().isEmpty());
    }

    @Test
    void create_shouldRejectProficiencyOutsideRange() {
        TestIo.input("proficiency", 6);
        TestIo.output("exception", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class,
                () -> service.create(new CreateSkillAppDto("Java", "后端", 6, 3, null), "user-1"));
    }

    @Test
    void update_shouldRejectSkillOfOtherOwner() {
        SkillAppDto created = service.create(new CreateSkillAppDto("Java", "后端", 4, 3, null), "user-1");

        TestIo.input("ownerId", "user-2");
        TestIo.output("exception", SkillNotFoundExceptionDomainException.class.getSimpleName());
        assertThrows(SkillNotFoundExceptionDomainException.class,
                () -> service.update(new UpdateSkillAppDto(created.getId(), "Java", "后端", 5, 4, null), "user-2"));
    }

    @Test
    void replaceKnowledge_shouldPersistAndRejectMissingEntry() {
        SkillAppDto created = service.create(new CreateSkillAppDto("Java", "后端", 4, 3, null), "user-1");
        knowledgeEntryRepository.save(new KnowledgeEntryDomainAggregate(new KnowledgeEntryIdDomainValueObj("kn-1"),
                "user-1", "JVM 调优", "摘要", "正文", "MARKDOWN", List.of()));

        service.replaceKnowledge(created.getId(), List.of("kn-1"), "user-1");

        TestIo.input("knowledgeId", "kn-1");
        TestIo.output("knowledgeIds", service.findById(created.getId(), "user-1").getKnowledgeIds());
        assertEquals(List.of("kn-1"), service.findById(created.getId(), "user-1").getKnowledgeIds());

        TestIo.input("missingKnowledgeId", "missing-kn");
        TestIo.output("exception", KnowledgeEntryNotFoundExceptionDomainException.class.getSimpleName());
        assertThrows(KnowledgeEntryNotFoundExceptionDomainException.class,
                () -> service.replaceKnowledge(created.getId(), List.of("missing-kn"), "user-1"));
    }

    @Test
    void list_shouldAssembleKnowledgeIdsAndFilter() {
        service.create(new CreateSkillAppDto("Java", "后端", 4, 3, null), "user-1");
        service.create(new CreateSkillAppDto("产品设计", "产品", 3, 2, null), "user-1");
        SkillAppDto second = service.list(null, null, "user-1").get(1);
        knowledgeEntryRepository.save(new KnowledgeEntryDomainAggregate(new KnowledgeEntryIdDomainValueObj("kn-1"),
                "user-1", "JVM 调优", "摘要", "正文", "MARKDOWN", List.of("skill-1")));
        service.replaceKnowledge(second.getId(), List.of("kn-1"), "user-1");

        List<SkillAppDto> backend = service.list("Java", "后端", "user-1");
        List<SkillAppDto> all = service.list(null, null, "user-1");

        TestIo.input("keyword", "Java");
        TestIo.output("keywordSize", backend.size());
        assertEquals(1, backend.size());
        assertEquals("Java", backend.get(0).getName());
        assertEquals(2, all.size());
        assertEquals(List.of("kn-1"), all.get(1).getKnowledgeIds());
    }

    @Test
    void delete_shouldClearKnowledgeRelations() {
        SkillAppDto created = service.create(new CreateSkillAppDto("Java", "后端", 4, 3, null), "user-1");
        knowledgeEntryRepository.save(new KnowledgeEntryDomainAggregate(new KnowledgeEntryIdDomainValueObj("kn-1"),
                "user-1", "JVM 调优", "摘要", "正文", "MARKDOWN", List.of()));
        service.replaceKnowledge(created.getId(), List.of("kn-1"), "user-1");

        service.delete(created.getId(), "user-1");

        TestIo.input("skillId", created.getId());
        TestIo.output("knowledgeIds", skillRepository.skillKnowledgeIds(created.getId()));
        assertTrue(skillRepository.skillKnowledgeIds(created.getId()).isEmpty());
        assertThrows(SkillNotFoundExceptionDomainException.class, () -> service.findById(created.getId(), "user-1"));
    }

}
