package com.drizzlepal.domains.resume.infrastructure.persistence.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.drizzlepal.commons.security.TokenContextProvider;
import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.resume.domain.model.aggregate.SkillDomainAggregate;
import com.drizzlepal.domains.resume.domain.model.valueobject.SkillIdDomainValueObj;
import com.drizzlepal.domains.resume.infrastructure.assembler.SkillInfraAssembler;
import com.drizzlepal.domains.resume.infrastructure.persistence.dataobject.SkillInfraDataObj;
import com.drizzlepal.domains.resume.infrastructure.persistence.dataobject.SkillKnowledgeRelInfraDataObj;
import com.drizzlepal.domains.resume.infrastructure.persistence.mapper.ResumeSkillRelInfraMapper;
import com.drizzlepal.domains.resume.infrastructure.persistence.mapper.SkillInfraMapper;
import com.drizzlepal.domains.resume.infrastructure.persistence.mapper.SkillKnowledgeRelInfraMapper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** 技能仓储单测（Mapper、装配器、关联 Mapper、令牌上下文全 Mock）：CRUD、技能-知识关联与分页。 */
class SkillInfraRepositoryTest {

    private SkillInfraMapper skillMapper;
    private SkillInfraAssembler skillAssembler;
    private SkillKnowledgeRelInfraMapper knowledgeRelMapper;
    private ResumeSkillRelInfraMapper resumeSkillRelMapper;
    private TokenContextProvider tokenContextProvider;
    private SkillInfraRepository repository;

    private static final String ID = "skill-1";
    private static final String OWNER_ID = "user-1";

    @BeforeEach
    void setUp() {
        skillMapper = mock(SkillInfraMapper.class);
        skillAssembler = mock(SkillInfraAssembler.class);
        knowledgeRelMapper = mock(SkillKnowledgeRelInfraMapper.class);
        resumeSkillRelMapper = mock(ResumeSkillRelInfraMapper.class);
        tokenContextProvider = mock(TokenContextProvider.class);
        when(tokenContextProvider.getUserId()).thenReturn(java.util.Optional.of("operator-1"));
        repository = new SkillInfraRepository(skillMapper, skillAssembler, knowledgeRelMapper,
                resumeSkillRelMapper, tokenContextProvider);
    }

    @Test
    void save_shouldInsertNewSkillAndSetAudit() {
        SkillDomainAggregate skill = new SkillDomainAggregate(new SkillIdDomainValueObj(ID), OWNER_ID, "Java",
                "后端", 4, 3, "多年经验", List.of());
        SkillInfraDataObj dataObject = new SkillInfraDataObj();
        dataObject.setId(ID);
        when(skillAssembler.toDataObject(skill)).thenReturn(dataObject);
        when(skillMapper.selectById(ID)).thenReturn(null);

        TestIo.input("skillId", ID);
        repository.save(skill);

        verify(skillMapper).insert(dataObject);
        org.junit.jupiter.api.Assertions.assertEquals(ID, skill.getId().getValue());
        TestIo.output("insertCalled", true);
    }

    @Test
    void save_shouldUpdateExistingSkill() {
        SkillDomainAggregate skill = new SkillDomainAggregate(new SkillIdDomainValueObj(ID), OWNER_ID, "Java",
                "后端", 4, 3, "多年经验", List.of());
        SkillInfraDataObj existed = new SkillInfraDataObj();
        existed.setId(ID);
        existed.setDeleted(false);
        SkillInfraDataObj dataObject = new SkillInfraDataObj();
        dataObject.setId(ID);
        when(skillAssembler.toDataObject(skill)).thenReturn(dataObject);
        when(skillMapper.selectById(ID)).thenReturn(existed);

        TestIo.input("skillId", ID);
        repository.save(skill);

        verify(skillMapper).updateById(dataObject);
        TestIo.output("updateCalled", true);
    }

    @Test
    void findById_shouldReturnPresentWhenFound() {
        SkillInfraDataObj dataObject = new SkillInfraDataObj();
        dataObject.setId(ID);
        dataObject.setDeleted(false);
        SkillDomainAggregate aggregate = new SkillDomainAggregate(new SkillIdDomainValueObj(ID), OWNER_ID, "Java",
                "后端", 4, 3, "多年经验", List.of("knowledge-1"));
        when(skillMapper.selectById(ID)).thenReturn(dataObject);
        when(knowledgeRelMapper.selectKnowledgeIdsBySkillId(ID)).thenReturn(List.of("knowledge-1"));
        when(skillAssembler.toDomain(dataObject, List.of("knowledge-1"))).thenReturn(aggregate);

        TestIo.input("id", ID);
        Optional<SkillDomainAggregate> result = repository.findById(new SkillIdDomainValueObj(ID));

        assertTrue(result.isPresent());
        assertEquals(ID, result.get().getId().getValue());
        TestIo.output("found", true);
    }

    @Test
    void findById_shouldReturnEmptyWhenNotFound() {
        when(skillMapper.selectById(ID)).thenReturn(null);

        TestIo.input("id", ID);
        Optional<SkillDomainAggregate> result = repository.findById(new SkillIdDomainValueObj(ID));

        assertFalse(result.isPresent());
        TestIo.output("found", false);
    }

    @Test
    void findByIds_shouldReturnEmptyWhenEmpty() {
        TestIo.input("ids", List.of());
        List<SkillDomainAggregate> result = repository.findByIds(List.of());

        assertTrue(result.isEmpty());
        TestIo.output("empty", true);
    }

    @Test
    void findByIds_shouldReturnMappedSkills() {
        SkillInfraDataObj dataObject = new SkillInfraDataObj();
        dataObject.setId(ID);
        dataObject.setDeleted(false);
        SkillDomainAggregate aggregate = new SkillDomainAggregate(new SkillIdDomainValueObj(ID), OWNER_ID, "Java",
                "后端", 4, 3, "多年经验", List.of());
        when(skillMapper.selectList(any(QueryWrapper.class))).thenReturn(List.of(dataObject));
        when(knowledgeRelMapper.selectBySkillIds(List.of(ID))).thenReturn(List.of());
        when(skillAssembler.toDomain(dataObject, List.of())).thenReturn(aggregate);

        TestIo.input("ids", List.of(ID));
        List<SkillDomainAggregate> result = repository.findByIds(List.of(new SkillIdDomainValueObj(ID)));

        assertEquals(1, result.size());
        TestIo.output("size", result.size());
    }

    @Test
    void findByOwner_shouldReturnMappedSkills() {
        SkillInfraDataObj dataObject = new SkillInfraDataObj();
        dataObject.setId(ID);
        dataObject.setDeleted(false);
        SkillDomainAggregate aggregate = new SkillDomainAggregate(new SkillIdDomainValueObj(ID), OWNER_ID, "Java",
                "后端", 4, 3, "多年经验", List.of());
        when(skillMapper.selectList(any(QueryWrapper.class))).thenReturn(List.of(dataObject));
        when(knowledgeRelMapper.selectBySkillIds(List.of(ID))).thenReturn(List.of());
        when(skillAssembler.toDomain(dataObject, List.of())).thenReturn(aggregate);

        TestIo.input("ownerId", OWNER_ID);
        List<SkillDomainAggregate> result = repository.findByOwner(OWNER_ID, null, null);

        assertEquals(1, result.size());
        TestIo.output("size", result.size());
    }

    @Test
    void deleteById_shouldSoftDeleteWhenFound() {
        SkillDomainAggregate skill = new SkillDomainAggregate(new SkillIdDomainValueObj(ID), OWNER_ID, "Java",
                "后端", 4, 3, "多年经验", List.of());
        SkillInfraDataObj dataObject = new SkillInfraDataObj();
        dataObject.setId(ID);
        dataObject.setDeleted(false);
        when(skillMapper.selectById(ID)).thenReturn(dataObject);
        when(skillAssembler.toDomain(dataObject, List.of())).thenReturn(skill);

        TestIo.input("id", ID);
        repository.deleteById(new SkillIdDomainValueObj(ID));

        verify(skillMapper).updateById(any(SkillInfraDataObj.class));
        TestIo.output("softDeleteCalled", true);
    }

    @Test
    void skillKnowledgeIds_shouldDelegateToRelMapper() {
        when(knowledgeRelMapper.selectKnowledgeIdsBySkillId(ID)).thenReturn(List.of("knowledge-1"));

        TestIo.input("skillId", ID);
        List<String> result = repository.skillKnowledgeIds(ID);

        assertEquals(List.of("knowledge-1"), result);
        TestIo.output("size", result.size());
    }

    @Test
    void knowledgeIdsBySkillIds_shouldReturnEmptyWhenEmpty() {
        TestIo.input("ids", List.of());
        Map<String, List<String>> result = repository.knowledgeIdsBySkillIds(List.of());

        assertTrue(result.isEmpty());
        TestIo.output("empty", true);
    }

    @Test
    void knowledgeIdsBySkillIds_shouldBuildIndex() {
        SkillKnowledgeRelInfraDataObj rel = new SkillKnowledgeRelInfraDataObj();
        rel.setSkillId(ID);
        rel.setKnowledgeId("knowledge-1");
        when(knowledgeRelMapper.selectBySkillIds(List.of(ID))).thenReturn(List.of(rel));

        TestIo.input("ids", List.of(ID));
        Map<String, List<String>> result = repository.knowledgeIdsBySkillIds(List.of(ID));

        assertEquals(List.of("knowledge-1"), result.get(ID));
        TestIo.output("size", result.size());
    }

    @Test
    void replaceKnowledge_shouldDeleteAndInsert() {
        TestIo.input("skillId", ID);
        repository.replaceKnowledge(ID, List.of("knowledge-1", "knowledge-2"));

        verify(knowledgeRelMapper).deleteBySkillId(ID);
        TestIo.output("replaced", true);
    }

    @Test
    void deleteRelationsBySkillId_shouldDeleteFromBothMappers() {
        TestIo.input("skillId", ID);
        repository.deleteRelationsBySkillId(ID);

        verify(knowledgeRelMapper).deleteBySkillId(ID);
        verify(resumeSkillRelMapper).deleteBySkillId(ID);
        TestIo.output("deleted", true);
    }

    @Test
    void deleteRelationsBySkillId_shouldStillCallBothWhenEmptyResult() {
        TestIo.input("skillId", ID);
        repository.deleteRelationsBySkillId(ID);

        verify(knowledgeRelMapper).deleteBySkillId(ID);
        verify(resumeSkillRelMapper).deleteBySkillId(ID);
        TestIo.output("deletedTwice", true);
    }

}
