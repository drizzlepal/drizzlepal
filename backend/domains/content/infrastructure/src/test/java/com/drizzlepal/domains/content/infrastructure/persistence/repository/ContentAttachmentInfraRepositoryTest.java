package com.drizzlepal.domains.content.infrastructure.persistence.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.content.domain.model.enums.ContentAttachmentKindDomainEnum;
import com.drizzlepal.domains.content.domain.model.valueobject.ContentAttachmentDomainValueObj;
import com.drizzlepal.domains.content.infrastructure.assembler.ContentAttachmentInfraAssembler;
import com.drizzlepal.domains.content.infrastructure.persistence.dataobject.ContentAttachmentInfraDataObj;
import com.drizzlepal.domains.content.infrastructure.persistence.mapper.ContentAttachmentInfraMapper;

/**
 * {@link ContentAttachmentInfraRepository} 单元测试（Mockito，不依赖数据库）。
 */
class ContentAttachmentInfraRepositoryTest {

    private static final String ID = "att-1";
    private static final String CONTENT_ID = "content-1";
    private static final LocalDateTime NOW = LocalDateTime.of(2026, 8, 12, 10, 0, 0);

    private ContentAttachmentInfraMapper mapper;
    private ContentAttachmentInfraRepository repository;

    @BeforeEach
    void setUp() {
        mapper = mock(ContentAttachmentInfraMapper.class);
        repository = new ContentAttachmentInfraRepository(mapper, new ContentAttachmentInfraAssembler());
    }

    @Test
    void save_shouldInsertDataObject() {
        TestIo.input("attachmentId", ID);

        ContentAttachmentDomainValueObj saved = repository.save(attachment());

        TestIo.output("savedId", saved.getId());
        assertEquals(ID, saved.getId());
        verify(mapper).insert(any(ContentAttachmentInfraDataObj.class));
    }

    @Test
    void findById_whenFound_shouldMapToDomain() {
        when(mapper.selectById(ID)).thenReturn(dataObject());

        TestIo.input("id", ID);
        Optional<ContentAttachmentDomainValueObj> result = repository.findById(ID);

        TestIo.output("present", result.isPresent());
        assertTrue(result.isPresent());
        assertEquals(ID, result.get().getId());
        assertEquals(CONTENT_ID, result.get().getContentId());
    }

    @Test
    void findById_whenMissing_shouldReturnEmpty() {
        when(mapper.selectById(ID)).thenReturn(null);

        TestIo.input("id", "missing");
        Optional<ContentAttachmentDomainValueObj> result = repository.findById("missing");

        TestIo.output("present", result.isPresent());
        assertFalse(result.isPresent());
    }

    @Test
    void findByContentId_shouldReturnMappedList() {
        when(mapper.selectList(any())).thenReturn(List.of(dataObject()));

        TestIo.input("contentId", CONTENT_ID);
        List<ContentAttachmentDomainValueObj> result = repository.findByContentId(CONTENT_ID);

        TestIo.output("size", result.size());
        assertEquals(1, result.size());
    }

    @Test
    void deleteById_shouldDelete() {
        TestIo.input("id", ID);

        repository.deleteById(ID);

        TestIo.output("deleted", true);
        verify(mapper).deleteById(ID);
    }

    @Test
    void archiveById_whenFound_shouldMarkArchived() {
        ContentAttachmentInfraDataObj dataObject = dataObject();
        when(mapper.selectById(ID)).thenReturn(dataObject);

        TestIo.input("id", ID);
        repository.archiveById(ID, NOW, NOW.plusDays(30));

        TestIo.output("archived", dataObject.getArchived());
        assertTrue(dataObject.getArchived());
        assertEquals(NOW, dataObject.getArchivedAt());
        verify(mapper).updateById(dataObject);
    }

    @Test
    void archiveById_whenMissing_shouldNoop() {
        when(mapper.selectById(ID)).thenReturn(null);

        TestIo.input("id", "missing");
        repository.archiveById("missing", NOW, NOW.plusDays(30));

        TestIo.output("updated", false);
        verify(mapper, never()).updateById(any(ContentAttachmentInfraDataObj.class));
    }

    @Test
    void restoreById_whenFound_shouldClearArchiveFields() {
        ContentAttachmentInfraDataObj dataObject = dataObject();
        dataObject.setArchived(true);
        dataObject.setArchivedAt(NOW);
        dataObject.setPurgeAt(NOW.plusDays(30));
        when(mapper.selectById(ID)).thenReturn(dataObject);

        TestIo.input("id", ID);
        repository.restoreById(ID);

        TestIo.output("archived", dataObject.getArchived());
        assertFalse(dataObject.getArchived());
        assertNull(dataObject.getArchivedAt());
        assertNull(dataObject.getPurgeAt());
        verify(mapper).updateById(dataObject);
    }

    @Test
    void restoreById_whenMissing_shouldNoop() {
        when(mapper.selectById(ID)).thenReturn(null);

        TestIo.input("id", "missing");
        repository.restoreById("missing");

        TestIo.output("updated", false);
        verify(mapper, never()).updateById(any(ContentAttachmentInfraDataObj.class));
    }

    @Test
    void findArchived_shouldReturnMappedList() {
        when(mapper.selectList(any())).thenReturn(List.of(dataObject()));

        TestIo.input("invoked", true);
        List<ContentAttachmentDomainValueObj> result = repository.findArchived();

        TestIo.output("size", result.size());
        assertEquals(1, result.size());
    }

    @Test
    void findPurgeDue_shouldReturnMappedList() {
        when(mapper.selectList(any())).thenReturn(List.of(dataObject()));

        TestIo.input("before", NOW);
        List<ContentAttachmentDomainValueObj> result = repository.findPurgeDue(NOW);

        TestIo.output("size", result.size());
        assertEquals(1, result.size());
    }

    @Test
    void findAll_shouldReturnMappedList() {
        when(mapper.selectList(any())).thenReturn(List.of(dataObject()));

        TestIo.input("invoked", true);
        List<ContentAttachmentDomainValueObj> result = repository.findAll();

        TestIo.output("size", result.size());
        assertEquals(1, result.size());
    }

    @Test
    void findPage_keywordWithContentIdsAndSizeSort_shouldQuery() {
        stubPage();

        TestIo.input("keyword", "demo");
        TestIo.input("contentIds", List.of(CONTENT_ID));
        PageResult<ContentAttachmentDomainValueObj> result = repository.findPage(1, 10, "demo", "OTHER", Boolean.TRUE,
                List.of(CONTENT_ID), "sizeBytes", true);

        TestIo.output("total", result.getTotal());
        assertEquals(1, result.getTotal());
    }

    @Test
    void findPage_keywordWithoutContentIdsAndOtherSort_shouldQuery() {
        stubPage();

        TestIo.input("keyword", "demo");
        TestIo.input("contentIds", List.of());
        PageResult<ContentAttachmentDomainValueObj> result = repository.findPage(1, 10, "demo", " ", null, List.of(),
                "createdAt", false);

        TestIo.output("total", result.getTotal());
        assertEquals(1, result.getTotal());
    }

    @Test
    void findPage_noKeywordWithContentIds_shouldQuery() {
        stubPage();

        TestIo.input("keyword", "null");
        TestIo.input("contentIds", List.of(CONTENT_ID));
        PageResult<ContentAttachmentDomainValueObj> result = repository.findPage(1, 10, null, null, null,
                List.of(CONTENT_ID), null, true);

        TestIo.output("total", result.getTotal());
        assertEquals(1, result.getTotal());
    }

    @Test
    void findPage_blankKeywordWithoutContentIds_shouldQuery() {
        stubPage();

        TestIo.input("keyword", " ");
        TestIo.input("contentIds", "null");
        PageResult<ContentAttachmentDomainValueObj> result = repository.findPage(1, 10, " ", null, null, null, null,
                true);

        TestIo.output("total", result.getTotal());
        assertEquals(1, result.getTotal());
    }

    private void stubPage() {
        Page<ContentAttachmentInfraDataObj> page = new Page<>(1, 10);
        page.setRecords(List.of(dataObject()));
        page.setTotal(1L);
        when(mapper.selectPage(any(Page.class), any())).thenReturn(page);
    }

    private ContentAttachmentDomainValueObj attachment() {
        return new ContentAttachmentDomainValueObj(ID, CONTENT_ID, "obj/key", "demo.txt", "text/plain", 12L,
                ContentAttachmentKindDomainEnum.OTHER, null, null, "text", NOW, false, null, null);
    }

    private ContentAttachmentInfraDataObj dataObject() {
        ContentAttachmentInfraDataObj dataObject = new ContentAttachmentInfraDataObj();
        dataObject.setId(ID);
        dataObject.setContentId(CONTENT_ID);
        dataObject.setObjectKey("obj/key");
        dataObject.setFileName("demo.txt");
        dataObject.setMimeType("text/plain");
        dataObject.setSizeBytes(12L);
        dataObject.setKind(ContentAttachmentKindDomainEnum.OTHER.name());
        dataObject.setCreatedAt(NOW);
        dataObject.setArchived(false);
        return dataObject;
    }
}
