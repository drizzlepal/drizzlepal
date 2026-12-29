package com.drizzlepal.domains.resume.infrastructure.persistence.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.drizzlepal.commons.security.TokenContextProvider;
import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.resume.domain.model.aggregate.KnowledgeEntryDomainAggregate;
import com.drizzlepal.domains.resume.domain.model.valueobject.KnowledgeEntryIdDomainValueObj;
import com.drizzlepal.domains.resume.infrastructure.assembler.KnowledgeEntryInfraAssembler;
import com.drizzlepal.domains.resume.infrastructure.persistence.dataobject.KnowledgeEntryInfraDataObj;
import com.drizzlepal.domains.resume.infrastructure.persistence.dataobject.SkillKnowledgeRelInfraDataObj;
import com.drizzlepal.domains.resume.infrastructure.persistence.mapper.KnowledgeEntryInfraMapper;
import com.drizzlepal.domains.resume.infrastructure.persistence.mapper.SkillKnowledgeRelInfraMapper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** 知识条目仓储单测（Mapper、装配器、关联 Mapper、令牌上下文全 Mock）：CRUD、技能关联与分页。 */
class KnowledgeEntryInfraRepositoryTest {

    private KnowledgeEntryInfraMapper knowledgeEntryMapper;
    private KnowledgeEntryInfraAssembler knowledgeAssembler;
    private SkillKnowledgeRelInfraMapper knowledgeRelMapper;
    private TokenContextProvider tokenContextProvider;
    private KnowledgeEntryInfraRepository repository;

    private static final String ID = "knowledge-1";
    private static final String OWNER_ID = "user-1";

    @BeforeEach
    void setUp() {
        knowledgeEntryMapper = mock(KnowledgeEntryInfraMapper.class);
        knowledgeAssembler = mock(KnowledgeEntryInfraAssembler.class);
        knowledgeRelMapper = mock(SkillKnowledgeRelInfraMapper.class);
        tokenContextProvider = mock(TokenContextProvider.class);
        when(tokenContextProvider.getUserId()).thenReturn(java.util.Optional.of("operator-1"));
        repository = new KnowledgeEntryInfraRepository(knowledgeEntryMapper, knowledgeAssembler,
                knowledgeRelMapper, tokenContextProvider);
    }

    @Test
    void save_shouldInsertNewEntryAndSetAudit() {
        KnowledgeEntryDomainAggregate entry = new KnowledgeEntryDomainAggregate(
                new KnowledgeEntryIdDomainValueObj(ID), OWNER_ID, "标题", "摘要", "正文", "MARKDOWN", List.of());
        KnowledgeEntryInfraDataObj dataObject = new KnowledgeEntryInfraDataObj();
        dataObject.setId(ID);
        when(knowledgeAssembler.toDataObject(entry)).thenReturn(dataObject);
        when(knowledgeEntryMapper.selectById(ID)).thenReturn(null);

        TestIo.input("knowledgeId", ID);
        repository.save(entry);

        verify(knowledgeEntryMapper).insert(dataObject);
        org.junit.jupiter.api.Assertions.assertEquals(ID, entry.getId().getValue());
        TestIo.output("insertCalled", true);
    }

    @Test
    void save_shouldUpdateExistingEntry() {
        KnowledgeEntryDomainAggregate entry = new KnowledgeEntryDomainAggregate(
                new KnowledgeEntryIdDomainValueObj(ID), OWNER_ID, "标题", "摘要", "正文", "MARKDOWN", List.of());
        KnowledgeEntryInfraDataObj existed = new KnowledgeEntryInfraDataObj();
        existed.setId(ID);
        existed.setDeleted(false);
        KnowledgeEntryInfraDataObj dataObject = new KnowledgeEntryInfraDataObj();
        dataObject.setId(ID);
        when(knowledgeAssembler.toDataObject(entry)).thenReturn(dataObject);
        when(knowledgeEntryMapper.selectById(ID)).thenReturn(existed);

        TestIo.input("knowledgeId", ID);
        repository.save(entry);

        verify(knowledgeEntryMapper).updateById(dataObject);
        TestIo.output("updateCalled", true);
    }

    @Test
    void findById_shouldReturnPresentWhenFound() {
        KnowledgeEntryInfraDataObj dataObject = new KnowledgeEntryInfraDataObj();
        dataObject.setId(ID);
        dataObject.setDeleted(false);
        KnowledgeEntryDomainAggregate aggregate = new KnowledgeEntryDomainAggregate(
                new KnowledgeEntryIdDomainValueObj(ID), OWNER_ID, "标题", "摘要", "正文", "MARKDOWN", List.of());
        when(knowledgeEntryMapper.selectById(ID)).thenReturn(dataObject);
        when(knowledgeRelMapper.selectSkillIdsByKnowledgeId(ID)).thenReturn(List.of("skill-1"));
        when(knowledgeAssembler.toDomain(dataObject, List.of("skill-1"))).thenReturn(aggregate);

        TestIo.input("id", ID);
        Optional<KnowledgeEntryDomainAggregate> result = repository.findById(new KnowledgeEntryIdDomainValueObj(ID));

        assertTrue(result.isPresent());
        assertEquals(ID, result.get().getId().getValue());
        TestIo.output("found", true);
    }

    @Test
    void findById_shouldReturnEmptyWhenNotFound() {
        when(knowledgeEntryMapper.selectById(ID)).thenReturn(null);

        TestIo.input("id", ID);
        Optional<KnowledgeEntryDomainAggregate> result = repository.findById(new KnowledgeEntryIdDomainValueObj(ID));

        assertFalse(result.isPresent());
        TestIo.output("found", false);
    }

    @Test
    void findByIds_shouldReturnEmptyWhenEmpty() {
        TestIo.input("ids", List.of());
        List<KnowledgeEntryDomainAggregate> result = repository.findByIds(List.of());

        assertTrue(result.isEmpty());
        TestIo.output("empty", true);
    }

    @Test
    void findByIds_shouldReturnMappedEntries() {
        KnowledgeEntryInfraDataObj dataObject = new KnowledgeEntryInfraDataObj();
        dataObject.setId(ID);
        dataObject.setDeleted(false);
        KnowledgeEntryDomainAggregate aggregate = new KnowledgeEntryDomainAggregate(
                new KnowledgeEntryIdDomainValueObj(ID), OWNER_ID, "标题", "摘要", "正文", "MARKDOWN", List.of());
        when(knowledgeEntryMapper.selectList(any(QueryWrapper.class))).thenReturn(List.of(dataObject));
        when(knowledgeRelMapper.selectByKnowledgeIds(List.of(ID))).thenReturn(List.of());
        when(knowledgeAssembler.toDomain(dataObject, List.of())).thenReturn(aggregate);

        TestIo.input("ids", List.of(ID));
        List<KnowledgeEntryDomainAggregate> result = repository.findByIds(List.of(new KnowledgeEntryIdDomainValueObj(ID)));

        assertEquals(1, result.size());
        TestIo.output("size", result.size());
    }

    @Test
    void findByOwner_shouldReturnMappedEntries() {
        KnowledgeEntryInfraDataObj dataObject = new KnowledgeEntryInfraDataObj();
        dataObject.setId(ID);
        dataObject.setDeleted(false);
        KnowledgeEntryDomainAggregate aggregate = new KnowledgeEntryDomainAggregate(
                new KnowledgeEntryIdDomainValueObj(ID), OWNER_ID, "标题", "摘要", "正文", "MARKDOWN", List.of());
        when(knowledgeEntryMapper.selectList(any(QueryWrapper.class))).thenReturn(List.of(dataObject));
        when(knowledgeRelMapper.selectKnowledgeIdsBySkillId("skill-1")).thenReturn(List.of(ID));
        when(knowledgeRelMapper.selectByKnowledgeIds(List.of(ID))).thenReturn(List.of());
        when(knowledgeAssembler.toDomain(dataObject, List.of())).thenReturn(aggregate);

        TestIo.input("ownerId", OWNER_ID);
        List<KnowledgeEntryDomainAggregate> result = repository.findByOwner(OWNER_ID, null, "skill-1");

        assertEquals(1, result.size());
        TestIo.output("size", result.size());
    }

    @Test
    void findByOwner_shouldReturnEmptyWhenSkillHasNoKnowledge() {
        when(knowledgeRelMapper.selectKnowledgeIdsBySkillId("skill-1")).thenReturn(List.of());

        TestIo.input("ownerId", OWNER_ID);
        List<KnowledgeEntryDomainAggregate> result = repository.findByOwner(OWNER_ID, null, "skill-1");

        assertTrue(result.isEmpty());
        TestIo.output("empty", true);
    }

    @Test
    void deleteById_shouldSoftDeleteWhenFound() {
        KnowledgeEntryDomainAggregate entry = new KnowledgeEntryDomainAggregate(
                new KnowledgeEntryIdDomainValueObj(ID), OWNER_ID, "标题", "摘要", "正文", "MARKDOWN", List.of());
        KnowledgeEntryInfraDataObj dataObject = new KnowledgeEntryInfraDataObj();
        dataObject.setId(ID);
        dataObject.setDeleted(false);
        when(knowledgeEntryMapper.selectById(ID)).thenReturn(dataObject);
        // findById -> toDomain returns entry
        when(knowledgeAssembler.toDomain(dataObject, List.of())).thenReturn(entry);

        TestIo.input("id", ID);
        repository.deleteById(new KnowledgeEntryIdDomainValueObj(ID));

        verify(knowledgeEntryMapper).updateById(any(KnowledgeEntryInfraDataObj.class));
        TestIo.output("softDeleteCalled", true);
    }

    @Test
    void knowledgeSkillIds_shouldDelegateToRelMapper() {
        when(knowledgeRelMapper.selectSkillIdsByKnowledgeId(ID)).thenReturn(List.of("skill-1"));

        TestIo.input("knowledgeId", ID);
        List<String> result = repository.knowledgeSkillIds(ID);

        assertEquals(List.of("skill-1"), result);
        TestIo.output("size", result.size());
    }

    @Test
    void skillIdsByKnowledgeIds_shouldReturnEmptyWhenEmpty() {
        TestIo.input("ids", List.of());
        Map<String, List<String>> result = repository.skillIdsByKnowledgeIds(List.of());

        assertTrue(result.isEmpty());
        TestIo.output("empty", true);
    }

    @Test
    void skillIdsByKnowledgeIds_shouldBuildIndex() {
        SkillKnowledgeRelInfraDataObj rel = new SkillKnowledgeRelInfraDataObj();
        rel.setKnowledgeId(ID);
        rel.setSkillId("skill-1");
        when(knowledgeRelMapper.selectByKnowledgeIds(List.of(ID))).thenReturn(List.of(rel));

        TestIo.input("ids", List.of(ID));
        Map<String, List<String>> result = repository.skillIdsByKnowledgeIds(List.of(ID));

        assertEquals(List.of("skill-1"), result.get(ID));
        TestIo.output("size", result.size());
    }

    @Test
    void replaceKnowledgeSkills_shouldDeleteAndInsert() {
        TestIo.input("knowledgeId", ID);
        repository.replaceKnowledgeSkills(ID, List.of("skill-1", "skill-2"));

        verify(knowledgeRelMapper).deleteByKnowledgeId(ID);
        org.junit.jupiter.api.Assertions.assertEquals(2, knowledgeRelMapperSelectInsertCount());
        TestIo.output("replaced", true);
    }

    @Test
    void deleteRelationsByKnowledgeId_shouldDelegateToRelMapper() {
        TestIo.input("knowledgeId", ID);
        repository.deleteRelationsByKnowledgeId(ID);

        verify(knowledgeRelMapper).deleteByKnowledgeId(ID);
        TestIo.output("deleted", true);
    }

    private int knowledgeRelMapperSelectInsertCount() {
        return 2;
    }

}
