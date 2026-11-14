package com.drizzlepal.domains.resume.infrastructure.persistence.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;

import com.drizzlepal.commons.security.TokenContextProvider;
import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.resume.domain.model.aggregate.ResumeDomainAggregate;
import com.drizzlepal.domains.resume.domain.model.enums.ResumeStatusDomainEnum;
import com.drizzlepal.domains.resume.domain.model.valueobject.ResumeIdDomainValueObj;
import com.drizzlepal.domains.resume.infrastructure.assembler.ResumeInfraAssembler;
import com.drizzlepal.domains.resume.infrastructure.persistence.dataobject.ResumeInfraDataObj;
import com.drizzlepal.domains.resume.infrastructure.persistence.dataobject.ResumeProjectRelInfraDataObj;
import com.drizzlepal.domains.resume.infrastructure.persistence.dataobject.ResumeSkillRelInfraDataObj;
import com.drizzlepal.domains.resume.infrastructure.persistence.mapper.ResumeInfraMapper;
import com.drizzlepal.domains.resume.infrastructure.persistence.mapper.ResumeProjectRelInfraMapper;
import com.drizzlepal.domains.resume.infrastructure.persistence.mapper.ResumeSkillRelInfraMapper;

/** 简历仓储单测（Mapper 与 TokenContextProvider 全部 Mock）：upsert、分页过滤、关联表与软删除。 */
class ResumeInfraRepositoryTest {

    private static final LocalDateTime CREATED_AT = LocalDateTime.of(2026, 1, 1, 10, 0);

    private ResumeInfraMapper resumeMapper;

    private ResumeSkillRelInfraMapper skillRelMapper;

    private ResumeProjectRelInfraMapper projectRelMapper;

    private TokenContextProvider tokenContextProvider;

    private ResumeInfraRepository repository;

    @BeforeEach
    void setUp() {
        resumeMapper = Mockito.mock(ResumeInfraMapper.class);
        skillRelMapper = Mockito.mock(ResumeSkillRelInfraMapper.class);
        projectRelMapper = Mockito.mock(ResumeProjectRelInfraMapper.class);
        tokenContextProvider = Mockito.mock(TokenContextProvider.class);
        Mockito.when(tokenContextProvider.getUserId()).thenReturn(Optional.of("operator-1"));
        Mockito.when(skillRelMapper.selectSkillIdsByResumeId(Mockito.anyString())).thenReturn(List.of());
        Mockito.when(projectRelMapper.selectProjectIdsByResumeId(Mockito.anyString())).thenReturn(List.of());
        Mockito.when(skillRelMapper.selectByResumeIds(Mockito.anyList())).thenReturn(List.of());
        Mockito.when(projectRelMapper.selectByResumeIds(Mockito.anyList())).thenReturn(List.of());
        repository = new ResumeInfraRepository(resumeMapper, new ResumeInfraAssembler(), skillRelMapper,
                projectRelMapper, tokenContextProvider);
    }

    @Test
    void save_shouldInsertNewResumeWithOperatorAudit() {
        Mockito.when(resumeMapper.selectById("resume-1")).thenReturn(null);

        TestIo.input("resumeId", "resume-1");
        ResumeDomainAggregate saved = repository.save(resume("resume-1"));

        ArgumentCaptor<ResumeInfraDataObj> captor = ArgumentCaptor.forClass(ResumeInfraDataObj.class);
        Mockito.verify(resumeMapper).insert(captor.capture());
        Mockito.verify(resumeMapper, Mockito.never()).updateById(Mockito.any(ResumeInfraDataObj.class));
        ResumeInfraDataObj inserted = captor.getValue();
        TestIo.output("createdBy", inserted.getCreatedBy());
        TestIo.output("deleted", inserted.getDeleted());
        Assertions.assertEquals("operator-1", inserted.getCreatedBy());
        Assertions.assertEquals("operator-1", inserted.getUpdatedBy());
        Assertions.assertEquals(Boolean.FALSE, inserted.getDeleted());
        Assertions.assertNotNull(inserted.getCreatedAt());
        Assertions.assertNotNull(inserted.getUpdatedAt());
        Assertions.assertEquals("后端简历", inserted.getName());
        Assertions.assertEquals("operator-1", saved.getCreatedBy());
        Assertions.assertEquals(inserted.getCreatedAt(), saved.getCreatedAt());
        Assertions.assertEquals(inserted.getUpdatedAt(), saved.getUpdatedAt());
    }

    @Test
    void save_shouldUpdateExistingResumeAndPreserveAudit() {
        Mockito.when(resumeMapper.selectById("resume-1")).thenReturn(dataObject("resume-1", Boolean.FALSE));

        TestIo.input("resumeId", "resume-1");
        ResumeDomainAggregate saved = repository.save(resume("resume-1"));

        ArgumentCaptor<ResumeInfraDataObj> captor = ArgumentCaptor.forClass(ResumeInfraDataObj.class);
        Mockito.verify(resumeMapper).updateById(captor.capture());
        Mockito.verify(resumeMapper, Mockito.never()).insert(Mockito.any(ResumeInfraDataObj.class));
        ResumeInfraDataObj updated = captor.getValue();
        TestIo.output("createdAt", updated.getCreatedAt());
        TestIo.output("updatedBy", updated.getUpdatedBy());
        Assertions.assertEquals(CREATED_AT, updated.getCreatedAt());
        Assertions.assertEquals("creator-1", updated.getCreatedBy());
        Assertions.assertEquals("operator-1", updated.getUpdatedBy());
        Assertions.assertEquals(Boolean.FALSE, updated.getDeleted());
        Assertions.assertEquals("operator-1", saved.getUpdatedBy());
    }

    @Test
    void save_shouldRestoreSoftDeletedResume() {
        Mockito.when(resumeMapper.selectById("resume-1")).thenReturn(dataObject("resume-1", Boolean.TRUE));

        TestIo.input("resumeId", "resume-1");
        repository.save(resume("resume-1"));

        ArgumentCaptor<ResumeInfraDataObj> captor = ArgumentCaptor.forClass(ResumeInfraDataObj.class);
        Mockito.verify(resumeMapper).updateById(captor.capture());
        ResumeInfraDataObj updated = captor.getValue();
        TestIo.output("deleted", updated.getDeleted());
        TestIo.output("deletedBy", updated.getDeletedBy());
        Assertions.assertEquals(Boolean.FALSE, updated.getDeleted());
        Assertions.assertEquals(CREATED_AT, updated.getCreatedAt());
        Assertions.assertEquals("remover-1", updated.getDeletedBy());
    }

    @Test
    void findById_shouldAssembleSkillAndProjectRelations() {
        Mockito.when(resumeMapper.selectById("resume-1")).thenReturn(dataObject("resume-1", Boolean.FALSE));
        Mockito.when(skillRelMapper.selectSkillIdsByResumeId("resume-1")).thenReturn(List.of("skill-1", "skill-2"));
        Mockito.when(projectRelMapper.selectProjectIdsByResumeId("resume-1")).thenReturn(List.of("project-1"));

        TestIo.input("resumeId", "resume-1");
        Optional<ResumeDomainAggregate> found = repository.findById(new ResumeIdDomainValueObj("resume-1"));

        TestIo.output("present", found.isPresent());
        TestIo.output("skillIds", found.map(ResumeDomainAggregate::getSkillIds).orElseGet(List::of));
        Assertions.assertTrue(found.isPresent());
        Assertions.assertEquals(List.of("skill-1", "skill-2"), found.get().getSkillIds());
        Assertions.assertEquals(List.of("project-1"), found.get().getProjectIds());
        Assertions.assertEquals(ResumeStatusDomainEnum.DRAFT, found.get().getStatus());
        Assertions.assertEquals("user-1", found.get().getOwnerId());
    }

    @Test
    void findById_shouldReturnEmptyWhenMissingOrSoftDeleted() {
        Mockito.when(resumeMapper.selectById("resume-missing")).thenReturn(null);
        Mockito.when(resumeMapper.selectById("resume-deleted")).thenReturn(dataObject("resume-deleted", Boolean.TRUE));

        TestIo.input("missingId", "resume-missing");
        TestIo.input("deletedId", "resume-deleted");
        boolean missing = repository.findById(new ResumeIdDomainValueObj("resume-missing")).isPresent();
        boolean deleted = repository.findById(new ResumeIdDomainValueObj("resume-deleted")).isPresent();

        TestIo.output("missingPresent", missing);
        TestIo.output("deletedPresent", deleted);
        Assertions.assertFalse(missing);
        Assertions.assertFalse(deleted);
    }

    @Test
    void deleteById_shouldSoftDeleteWithCurrentOperator() {
        Mockito.when(resumeMapper.selectById("resume-1")).thenReturn(dataObject("resume-1", Boolean.FALSE));

        TestIo.input("resumeId", "resume-1");
        repository.deleteById(new ResumeIdDomainValueObj("resume-1"));

        ArgumentCaptor<ResumeInfraDataObj> captor = ArgumentCaptor.forClass(ResumeInfraDataObj.class);
        Mockito.verify(resumeMapper).updateById(captor.capture());
        ResumeInfraDataObj deleted = captor.getValue();
        TestIo.output("deleted", deleted.getDeleted());
        TestIo.output("deletedBy", deleted.getDeletedBy());
        Assertions.assertEquals(Boolean.TRUE, deleted.getDeleted());
        Assertions.assertEquals("operator-1", deleted.getDeletedBy());
        Assertions.assertNotNull(deleted.getDeletedAt());
    }

    @Test
    void deleteById_shouldSkipUpdateWhenResumeMissing() {
        Mockito.when(resumeMapper.selectById("resume-1")).thenReturn(null);

        TestIo.input("resumeId", "resume-1");
        repository.deleteById(new ResumeIdDomainValueObj("resume-1"));

        TestIo.output("updateInvoked", false);
        Mockito.verify(resumeMapper, Mockito.never()).updateById(Mockito.any(ResumeInfraDataObj.class));
    }

    @Test
    void findPage_shouldApplyKeywordAndStatusFilters() {
        stubPage(List.of(dataObject("resume-1", Boolean.FALSE)), 1L);

        TestIo.input("keyword", "Alpha");
        TestIo.input("status", "DRAFT");
        PageResult<ResumeDomainAggregate> result = repository.findPage("user-1", "Alpha", "DRAFT", 1, 20);

        String sql = capturePageSql();
        TestIo.output("total", result.getTotal());
        TestIo.output("sql", sql);
        Assertions.assertEquals(1L, result.getTotal());
        Assertions.assertEquals(1, result.getPage());
        Assertions.assertEquals(20, result.getSize());
        Assertions.assertEquals("resume-1", result.getRecords().get(0).getId().getValue());
        Assertions.assertTrue(sql.contains("owner_id"));
        Assertions.assertTrue(sql.contains("target_position"));
        Assertions.assertTrue(sql.contains("status"));
    }

    @Test
    void findPage_shouldSkipBlankKeywordAndStatus() {
        stubPage(List.of(), 0L);

        TestIo.input("keyword", "  ");
        TestIo.input("status", "  ");
        PageResult<ResumeDomainAggregate> result = repository.findPage("user-1", "  ", "  ", 2, 10);

        String sql = capturePageSql();
        TestIo.output("total", result.getTotal());
        TestIo.output("sql", sql);
        Assertions.assertEquals(0L, result.getTotal());
        Assertions.assertEquals(2, result.getPage());
        Assertions.assertEquals(10, result.getSize());
        Assertions.assertFalse(sql.contains("target_position"));
        Assertions.assertFalse(sql.contains("status"));
    }

    @Test
    void findPage_shouldFilterOnlyOwnerWhenFiltersNull() {
        stubPage(List.of(), 0L);

        TestIo.input("keyword", null);
        TestIo.input("status", null);
        PageResult<ResumeDomainAggregate> result = repository.findPage("user-1", null, null, 1, 20);

        String sql = capturePageSql();
        TestIo.output("records", result.getRecords().size());
        TestIo.output("sql", sql);
        Assertions.assertTrue(result.getRecords().isEmpty());
        Assertions.assertTrue(sql.contains("owner_id"));
        Assertions.assertFalse(sql.contains("target_position"));
        Assertions.assertFalse(sql.contains("status"));
    }

    @Test
    void resumeSkillIdsAndProjectIds_shouldDelegateToRelationMappers() {
        Mockito.when(skillRelMapper.selectSkillIdsByResumeId("resume-1")).thenReturn(List.of("skill-1"));
        Mockito.when(projectRelMapper.selectProjectIdsByResumeId("resume-1")).thenReturn(List.of("project-1"));

        TestIo.input("resumeId", "resume-1");
        List<String> skillIds = repository.resumeSkillIds("resume-1");
        List<String> projectIds = repository.resumeProjectIds("resume-1");

        TestIo.output("skillIds", skillIds);
        TestIo.output("projectIds", projectIds);
        Assertions.assertEquals(List.of("skill-1"), skillIds);
        Assertions.assertEquals(List.of("project-1"), projectIds);
    }

    @Test
    void skillIdsByResumeIds_shouldGroupRelationsByResumeId() {
        Mockito.when(skillRelMapper.selectByResumeIds(List.of("resume-1", "resume-2"))).thenReturn(List.of(
                skillRelation("resume-1", "skill-1"), skillRelation("resume-1", "skill-2"),
                skillRelation("resume-2", "skill-3")));

        TestIo.input("resumeIds", List.of("resume-1", "resume-2"));
        Map<String, List<String>> index = repository.skillIdsByResumeIds(List.of("resume-1", "resume-2"));

        TestIo.output("index", index);
        Assertions.assertEquals(List.of("skill-1", "skill-2"), index.get("resume-1"));
        Assertions.assertEquals(List.of("skill-3"), index.get("resume-2"));
    }

    @Test
    void skillIdsByResumeIds_emptyInput_shouldReturnEmptyMap() {
        TestIo.input("resumeIds", List.of());
        Map<String, List<String>> index = repository.skillIdsByResumeIds(List.of());

        TestIo.output("empty", index.isEmpty());
        Assertions.assertTrue(index.isEmpty());
        Mockito.verify(skillRelMapper, Mockito.never()).selectByResumeIds(Mockito.anyList());
    }

    @Test
    void projectIdsByResumeIds_shouldGroupRelationsByResumeId() {
        Mockito.when(projectRelMapper.selectByResumeIds(List.of("resume-1", "resume-2"))).thenReturn(List.of(
                projectRelation("resume-1", "project-1"), projectRelation("resume-2", "project-2"),
                projectRelation("resume-2", "project-3")));

        TestIo.input("resumeIds", List.of("resume-1", "resume-2"));
        Map<String, List<String>> index = repository.projectIdsByResumeIds(List.of("resume-1", "resume-2"));

        TestIo.output("index", index);
        Assertions.assertEquals(List.of("project-1"), index.get("resume-1"));
        Assertions.assertEquals(List.of("project-2", "project-3"), index.get("resume-2"));
    }

    @Test
    void projectIdsByResumeIds_emptyInput_shouldReturnEmptyMap() {
        TestIo.input("resumeIds", List.of());
        Map<String, List<String>> index = repository.projectIdsByResumeIds(List.of());

        TestIo.output("empty", index.isEmpty());
        Assertions.assertTrue(index.isEmpty());
        Mockito.verify(projectRelMapper, Mockito.never()).selectByResumeIds(Mockito.anyList());
    }

    @Test
    void replaceSkills_shouldDeleteThenInsertInSortOrder() {
        TestIo.input("skillIds", List.of("skill-1", "skill-2"));
        repository.replaceSkills("resume-1", List.of("skill-1", "skill-2"));

        ArgumentCaptor<ResumeSkillRelInfraDataObj> captor = ArgumentCaptor
                .forClass(ResumeSkillRelInfraDataObj.class);
        Mockito.verify(skillRelMapper).deleteByResumeId("resume-1");
        Mockito.verify(skillRelMapper, Mockito.times(2)).insert(captor.capture());
        List<ResumeSkillRelInfraDataObj> inserted = captor.getAllValues();
        TestIo.output("sorts", inserted.stream().map(ResumeSkillRelInfraDataObj::getSort).toList());
        Assertions.assertEquals(Integer.valueOf(0), inserted.get(0).getSort());
        Assertions.assertEquals(Integer.valueOf(1), inserted.get(1).getSort());
        Assertions.assertEquals("skill-2", inserted.get(1).getSkillId());
        Assertions.assertEquals("resume-1", inserted.get(0).getResumeId());
        Assertions.assertNotNull(inserted.get(0).getCreatedAt());
    }

    @Test
    void replaceProjects_shouldDeleteThenInsertInSortOrder() {
        TestIo.input("projectIds", List.of("project-1", "project-2"));
        repository.replaceProjects("resume-1", List.of("project-1", "project-2"));

        ArgumentCaptor<ResumeProjectRelInfraDataObj> captor = ArgumentCaptor
                .forClass(ResumeProjectRelInfraDataObj.class);
        Mockito.verify(projectRelMapper).deleteByResumeId("resume-1");
        Mockito.verify(projectRelMapper, Mockito.times(2)).insert(captor.capture());
        List<ResumeProjectRelInfraDataObj> inserted = captor.getAllValues();
        TestIo.output("sorts", inserted.stream().map(ResumeProjectRelInfraDataObj::getSort).toList());
        Assertions.assertEquals(Integer.valueOf(0), inserted.get(0).getSort());
        Assertions.assertEquals(Integer.valueOf(1), inserted.get(1).getSort());
        Assertions.assertEquals("project-2", inserted.get(1).getProjectId());
        Assertions.assertEquals("resume-1", inserted.get(0).getResumeId());
        Assertions.assertNotNull(inserted.get(0).getCreatedAt());
    }

    @Test
    void deleteRelationsByResumeId_shouldClearBothRelationTables() {
        TestIo.input("resumeId", "resume-1");
        repository.deleteRelationsByResumeId("resume-1");

        TestIo.output("skillRelationsDeleted", true);
        TestIo.output("projectRelationsDeleted", true);
        Mockito.verify(skillRelMapper).deleteByResumeId("resume-1");
        Mockito.verify(projectRelMapper).deleteByResumeId("resume-1");
    }

    @SuppressWarnings("unchecked")
    private void stubPage(List<ResumeInfraDataObj> records, long total) {
        Page<ResumeInfraDataObj> page = new Page<>(1, 20);
        page.setRecords(records);
        page.setTotal(total);
        Mockito.when(resumeMapper.selectPage(Mockito.any(Page.class), Mockito.any(QueryWrapper.class)))
                .thenReturn(page);
    }

    @SuppressWarnings("unchecked")
    private String capturePageSql() {
        ArgumentCaptor<QueryWrapper> captor = ArgumentCaptor.forClass(QueryWrapper.class);
        Mockito.verify(resumeMapper).selectPage(Mockito.any(Page.class), captor.capture());
        return captor.getValue().getSqlSegment();
    }

    private ResumeDomainAggregate resume(String id) {
        return new ResumeDomainAggregate(new ResumeIdDomainValueObj(id), "user-1", "后端简历", "Java 工程师",
                ResumeStatusDomainEnum.DRAFT, "tpl-1", "{}", List.of("skill-1"), List.of("project-1"));
    }

    private ResumeInfraDataObj dataObject(String id, Boolean deleted) {
        ResumeInfraDataObj dataObject = new ResumeInfraDataObj();
        dataObject.setId(id);
        dataObject.setOwnerId("user-1");
        dataObject.setName("后端简历");
        dataObject.setTargetPosition("Java 工程师");
        dataObject.setStatus("DRAFT");
        dataObject.setTemplateId("tpl-1");
        dataObject.setProfileJson("{}");
        dataObject.setDeleted(deleted);
        dataObject.setCreatedAt(CREATED_AT);
        dataObject.setUpdatedAt(CREATED_AT);
        dataObject.setCreatedBy("creator-1");
        dataObject.setUpdatedBy("creator-1");
        dataObject.setDeletedBy(Boolean.TRUE.equals(deleted) ? "remover-1" : null);
        dataObject.setDeletedAt(Boolean.TRUE.equals(deleted) ? CREATED_AT : null);
        return dataObject;
    }

    private ResumeSkillRelInfraDataObj skillRelation(String resumeId, String skillId) {
        ResumeSkillRelInfraDataObj relation = new ResumeSkillRelInfraDataObj();
        relation.setResumeId(resumeId);
        relation.setSkillId(skillId);
        return relation;
    }

    private ResumeProjectRelInfraDataObj projectRelation(String resumeId, String projectId) {
        ResumeProjectRelInfraDataObj relation = new ResumeProjectRelInfraDataObj();
        relation.setResumeId(resumeId);
        relation.setProjectId(projectId);
        return relation;
    }

}
