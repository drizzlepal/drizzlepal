package com.drizzlepal.domains.resume.infrastructure.persistence.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.common.domain.repository.Pageable;
import com.drizzlepal.domains.resume.domain.model.valueobject.ResumeAttachmentDomainValueObj;
import com.drizzlepal.domains.resume.infrastructure.assembler.ResumeAttachmentInfraAssembler;
import com.drizzlepal.domains.resume.infrastructure.persistence.dataobject.ResumeAttachmentInfraDataObj;
import com.drizzlepal.domains.resume.infrastructure.persistence.mapper.ResumeAttachmentInfraMapper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anySet;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** 简历附件仓储单测（Mapper 与装配器全 Mock）：CRUD、归档状态、PDF 关联与分页。 */
class ResumeAttachmentInfraRepositoryTest {

    private ResumeAttachmentInfraMapper attachmentMapper;
    private ResumeAttachmentInfraAssembler assembler;
    private ResumeAttachmentInfraRepository repository;

    private static final String ID = "attach-1";
    private static final String RESUME_ID = "resume-1";
    private static final LocalDateTime NOW = LocalDateTime.of(2026, 8, 12, 10, 0);

    @BeforeEach
    void setUp() {
        attachmentMapper = mock(ResumeAttachmentInfraMapper.class);
        assembler = mock(ResumeAttachmentInfraAssembler.class);
        repository = new ResumeAttachmentInfraRepository(attachmentMapper, assembler);
    }

    @Test
    void save_shouldInsertWhenIdNull() {
        ResumeAttachmentDomainValueObj attachment = new ResumeAttachmentDomainValueObj(null, RESUME_ID, "obj-key",
                "简历.pdf", "application/pdf", 1024L, null, null, NOW, null, null, null);
        ResumeAttachmentInfraDataObj dataObj = new ResumeAttachmentInfraDataObj();
        when(assembler.toDataObj(attachment)).thenReturn(dataObj);

        TestIo.input("attachmentId", attachment.getId());
        repository.save(attachment);

        verify(attachmentMapper).insert(dataObj);
        TestIo.output("insertCalled", true);
    }

    @Test
    void save_shouldUpdateWhenIdNotNull() {
        ResumeAttachmentDomainValueObj attachment = new ResumeAttachmentDomainValueObj(ID, RESUME_ID, "obj-key",
                "简历.pdf", "application/pdf", 1024L, null, null, NOW, null, null, null);
        ResumeAttachmentInfraDataObj dataObj = new ResumeAttachmentInfraDataObj();
        when(assembler.toDataObj(attachment)).thenReturn(dataObj);

        TestIo.input("attachmentId", ID);
        repository.save(attachment);

        verify(attachmentMapper).updateById(dataObj);
        TestIo.output("updateCalled", true);
    }

    @Test
    void findById_shouldReturnPresentWhenExists() {
        ResumeAttachmentInfraDataObj dataObj = new ResumeAttachmentInfraDataObj();
        dataObj.setId(ID);
        when(attachmentMapper.selectById(ID)).thenReturn(dataObj);
        when(assembler.toDomain(dataObj)).thenReturn(
                new ResumeAttachmentDomainValueObj(ID, RESUME_ID, "obj-key", "简历.pdf", "application/pdf", 1024L, null,
                        null, NOW, null, null, null));

        TestIo.input("id", ID);
        Optional<ResumeAttachmentDomainValueObj> result = repository.findById(ID);

        assertTrue(result.isPresent());
        assertEquals(ID, result.get().getId());
        TestIo.output("found", true);
    }

    @Test
    void findById_shouldReturnEmptyWhenNotExists() {
        when(attachmentMapper.selectById(ID)).thenReturn(null);

        TestIo.input("id", ID);
        Optional<ResumeAttachmentDomainValueObj> result = repository.findById(ID);

        assertFalse(result.isPresent());
        TestIo.output("found", false);
    }

    @Test
    void findByResumeId_shouldReturnList() {
        ResumeAttachmentInfraDataObj dataObj = new ResumeAttachmentInfraDataObj();
        dataObj.setId(ID);
        when(attachmentMapper.selectByResumeId(RESUME_ID)).thenReturn(List.of(dataObj));
        when(assembler.toDomain(dataObj)).thenReturn(
                new ResumeAttachmentDomainValueObj(ID, RESUME_ID, "obj-key", "简历.pdf", "application/pdf", 1024L, null,
                        null, NOW, null, null, null));

        TestIo.input("resumeId", RESUME_ID);
        List<ResumeAttachmentDomainValueObj> result = repository.findByResumeId(RESUME_ID);

        assertEquals(1, result.size());
        TestIo.output("size", result.size());
    }

    @Test
    void findByResumeIdAndMimeTypes_shouldDelegateToMapper() {
        when(attachmentMapper.selectByResumeIdAndMimeTypes(RESUME_ID, Set.of("application/pdf")))
                .thenReturn(List.of());

        TestIo.input("resumeId", RESUME_ID);
        List<ResumeAttachmentDomainValueObj> result = repository.findByResumeIdAndMimeTypes(RESUME_ID,
                Set.of("application/pdf"));

        assertTrue(result.isEmpty());
        TestIo.output("size", result.size());
    }

    @Test
    void findByPdfAttachmentId_shouldDelegateToMapper() {
        when(attachmentMapper.selectByPdfAttachmentId("pdf-1")).thenReturn(List.of());

        TestIo.input("pdfAttachmentId", "pdf-1");
        List<ResumeAttachmentDomainValueObj> result = repository.findByPdfAttachmentId("pdf-1");

        assertTrue(result.isEmpty());
        TestIo.output("size", result.size());
    }

    @Test
    void updateArchivedStatus_shouldDelegateToMapper() {
        LocalDateTime archivedAt = NOW;
        LocalDateTime purgeAt = NOW.plusDays(30);

        TestIo.input("id", ID);
        repository.updateArchivedStatus(ID, Boolean.TRUE, archivedAt, purgeAt);

        verify(attachmentMapper).updateArchivedStatus(ID, Boolean.TRUE, archivedAt, purgeAt);
        TestIo.output("updated", true);
    }

    @Test
    void updatePdfAttachmentId_shouldDelegateToMapper() {
        TestIo.input("id", ID);
        repository.updatePdfAttachmentId(ID, "pdf-1");

        verify(attachmentMapper).updatePdfAttachmentId(ID, "pdf-1");
        TestIo.output("updated", true);
    }

    @Test
    void deleteById_shouldDelegateToMapper() {
        TestIo.input("id", ID);
        repository.deleteById(ID);

        verify(attachmentMapper).deleteById(ID);
        TestIo.output("deleted", true);
    }

    @Test
    void findPage_shouldReturnPagedResult() {
        ResumeAttachmentInfraDataObj dataObj = new ResumeAttachmentInfraDataObj();
        dataObj.setId(ID);
        Set<String> resumeIds = Set.of(RESUME_ID);
        when(attachmentMapper.selectPage(anyInt(), anyInt(), anyString(), anyString(), anyString(), anyBoolean(),
                eq(resumeIds))).thenReturn(List.of(dataObj));
        when(attachmentMapper.countPage(anyString(), anyString(), anyString(), anyBoolean(), eq(resumeIds)))
                .thenReturn(1L);
        when(assembler.toDomain(dataObj)).thenReturn(
                new ResumeAttachmentDomainValueObj(ID, RESUME_ID, "obj-key", "简历.pdf", "application/pdf", 1024L, null,
                        null, NOW, null, null, null));

        TestIo.input("page", 1);
        TestIo.input("size", 10);
        PageResult<ResumeAttachmentDomainValueObj> result = repository.findPage(1, 10, "", "IMAGE",
                Boolean.FALSE, resumeIds, new Pageable(1, 10));

        assertEquals(1L, result.getTotal());
        assertEquals(1, result.getRecords().size());
        TestIo.output("total", result.getTotal());
    }

}
