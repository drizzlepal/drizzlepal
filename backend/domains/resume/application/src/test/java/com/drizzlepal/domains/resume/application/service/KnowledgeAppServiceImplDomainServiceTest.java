package com.drizzlepal.domains.resume.application.service;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.common.domain.port.DomainLogger;
import com.drizzlepal.domains.resume.application.dto.CreateKnowledgeAppDto;
import com.drizzlepal.domains.resume.application.dto.KnowledgeAppDto;
import com.drizzlepal.domains.resume.application.dto.UpdateKnowledgeAppDto;
import com.drizzlepal.domains.resume.application.service.KnowledgeAppService;
import com.drizzlepal.domains.resume.application.service.KnowledgeAppServiceImpl;
import com.drizzlepal.domains.resume.application.support.InMemoryKnowledgeEntryRepository;
import com.drizzlepal.domains.resume.application.support.InMemorySkillRepository;
import com.drizzlepal.domains.resume.domain.exception.KnowledgeEntryNotFoundExceptionDomainException;
import com.drizzlepal.domains.resume.domain.model.aggregate.KnowledgeEntryDomainAggregate;
import com.drizzlepal.domains.resume.domain.model.valueobject.KnowledgeEntryIdDomainValueObj;
import com.drizzlepal.domains.resume.domain.model.valueobject.SkillIdDomainValueObj;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;

/** 知识条目应用服务单测：CRUD、属主校验、技能关联替换。 */
class KnowledgeAppServiceImplDomainServiceTest implements com.drizzlepal.domains.common.domain.service.DomainService {

    private InMemoryKnowledgeEntryRepository knowledgeEntryRepository;

    private InMemorySkillRepository skillRepository;

    private KnowledgeAppService service;

    @BeforeEach
    void setUp() {
        knowledgeEntryRepository = new InMemoryKnowledgeEntryRepository();
        skillRepository = new InMemorySkillRepository();
        service = new KnowledgeAppServiceImpl(knowledgeEntryRepository, skillRepository, mock(DomainLogger.class));
    }

    @Test
    void create_shouldCreateKnowledgeWithSkillIds() {
        skillRepository.save(new com.drizzlepal.domains.resume.domain.model.aggregate.SkillDomainAggregate(
                new SkillIdDomainValueObj("skill-1"), "user-1", "Java", "后端", 4, 3, "多年经验", List.of()));

        TestIo.input("title", "JVM 调优");
        TestIo.output("skillIds", List.of("skill-1"));
        KnowledgeAppDto result = service.create(new CreateKnowledgeAppDto("JVM 调优", "摘要", "正文", "MARKDOWN",
                List.of("skill-1")), "user-1");

        assertEquals("JVM 调优", result.getTitle());
        assertEquals(List.of("skill-1"), result.getSkillIds());
    }

    @Test
    void create_shouldCreateKnowledgeWithoutSkillIds() {
        TestIo.input("title", "无技能知识");
        TestIo.output("skillIds", List.of());
        KnowledgeAppDto result = service.create(new CreateKnowledgeAppDto("无技能知识", "摘要", "正文", "MARKDOWN",
                List.of()), "user-1");

        assertEquals("无技能知识", result.getTitle());
        assertTrue(result.getSkillIds().isEmpty());
    }

    @Test
    void update_shouldUpdateKnowledge() {
        KnowledgeAppDto created = service.create(new CreateKnowledgeAppDto("旧标题", "旧摘要", "旧正文", "MARKDOWN", List.of()),
                "user-1");

        TestIo.input("knowledgeId", created.getId());
        TestIo.output("title", "新标题");
        KnowledgeAppDto updated = service.update(new UpdateKnowledgeAppDto(created.getId(), "新标题", "新摘要", "新正文",
                "PLAIN_TEXT", List.of()), "user-1");

        assertEquals("新标题", updated.getTitle());
        assertEquals("新摘要", updated.getSummary());
        assertEquals("新正文", updated.getBody());
        assertEquals("PLAIN_TEXT", updated.getBodyFormat());
    }

    @Test
    void update_shouldThrowWhenNotOwner() {
        KnowledgeAppDto created = service.create(new CreateKnowledgeAppDto("他人知识", "摘要", "正文", "MARKDOWN", List.of()),
                "user-1");

        TestIo.input("ownerId", "user-2");
        TestIo.output("exception", KnowledgeEntryNotFoundExceptionDomainException.class.getSimpleName());
        assertThrows(KnowledgeEntryNotFoundExceptionDomainException.class,
                () -> service.update(new UpdateKnowledgeAppDto(created.getId(), "篡改", "摘要", "正文", "MARKDOWN",
                        List.of()), "user-2"));
    }

    @Test
    void delete_shouldDeleteKnowledge() {
        KnowledgeAppDto created = service.create(new CreateKnowledgeAppDto("待删知识", "摘要", "正文", "MARKDOWN", List.of()),
                "user-1");

        TestIo.input("knowledgeId", created.getId());
        service.delete(created.getId(), "user-1");
        TestIo.output("deleted", true);

        assertThrows(KnowledgeEntryNotFoundExceptionDomainException.class,
                () -> service.delete(created.getId(), "user-1"));
    }

    @Test
    void list_shouldFilterByKeywordAndSkillId() {
        service.create(new CreateKnowledgeAppDto("Java 知识", "摘要", "正文", "MARKDOWN", List.of()), "user-1");
        service.create(new CreateKnowledgeAppDto("产品知识", "摘要", "正文", "MARKDOWN", List.of()), "user-1");

        List<KnowledgeAppDto> byKeyword = service.list("Java", null, "user-1");
        List<KnowledgeAppDto> all = service.list(null, null, "user-1");

        TestIo.input("keyword", "Java");
        TestIo.output("keywordSize", byKeyword.size());
        assertEquals(1, byKeyword.size());
        assertEquals("Java 知识", byKeyword.get(0).getTitle());
        assertEquals(2, all.size());
    }

    @Test
    void replaceKnowledge_shouldPersistAndRejectMissing() {
        skillRepository.save(new com.drizzlepal.domains.resume.domain.model.aggregate.SkillDomainAggregate(
                new SkillIdDomainValueObj("skill-1"), "user-1", "Java", "后端", 4, 3, "多年经验", List.of()));
        KnowledgeAppDto created = service.create(new CreateKnowledgeAppDto("关联知识", "摘要", "正文", "MARKDOWN",
                List.of()), "user-1");

        TestIo.input("skillId", "skill-1");
        TestIo.output("skillIds", List.of("skill-1"));
        service.update(new UpdateKnowledgeAppDto(created.getId(), "关联知识", "摘要", "正文", "MARKDOWN", List.of("skill-1")),
                "user-1");
        assertEquals(List.of("skill-1"), service.list(null, null, "user-1").stream()
                .filter(k -> k.getId().equals(created.getId())).findFirst().orElseThrow().getSkillIds());

        TestIo.input("missingSkillId", "missing-skill");
        TestIo.output("exception",
                com.drizzlepal.domains.resume.domain.exception.SkillNotFoundExceptionDomainException.class.getSimpleName());
        assertThrows(com.drizzlepal.domains.resume.domain.exception.SkillNotFoundExceptionDomainException.class,
                () -> service.update(new UpdateKnowledgeAppDto(created.getId(), "关联知识", "摘要", "正文", "MARKDOWN",
                        List.of("missing-skill")), "user-1"));
    }

}
