package com.drizzlepal.domains.content.infrastructure.persistence.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.drizzlepal.commons.security.TokenContextProvider;
import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.content.domain.model.aggregate.ContentDomainAggregate;
import com.drizzlepal.domains.content.domain.model.enums.ContentStatusDomainEnum;
import com.drizzlepal.domains.content.domain.model.enums.ContentTypeDomainEnum;
import com.drizzlepal.domains.content.domain.model.enums.VisibilityDomainEnum;
import com.drizzlepal.domains.content.domain.model.valueobject.ContentIdDomainValueObj;
import com.drizzlepal.domains.content.infrastructure.assembler.ContentInfraAssembler;
import com.drizzlepal.domains.content.infrastructure.persistence.dataobject.ContentInfraDataObj;
import com.drizzlepal.domains.content.infrastructure.persistence.mapper.ContentInfraMapper;
import com.drizzlepal.domains.content.infrastructure.persistence.mapper.ContentTagInfraMapper;

/**
 * 内容仓储单元测试（Mockito，不依赖数据库）。
 */
class ContentInfraRepositoryTest {

    private ContentInfraMapper contentMapper;
    private ContentTagInfraMapper contentTagMapper;
    private TokenContextProvider tokenContextProvider;
    private ContentInfraAssembler contentAssembler;
    private ContentInfraRepository repository;

    private static final String ID = "content-1";
    private static final String OWNER_ID = "user-1";
    private static final String TITLE = "标题";
    private static final LocalDateTime NOW = LocalDateTime.of(2026, 8, 12, 10, 0, 0);

    @BeforeEach
    void setUp() {
        contentMapper = mock(ContentInfraMapper.class);
        contentTagMapper = mock(ContentTagInfraMapper.class);
        tokenContextProvider = mock(TokenContextProvider.class);
        contentAssembler = new ContentInfraAssembler();
        repository = new ContentInfraRepository(contentMapper, contentAssembler, contentTagMapper,
                tokenContextProvider);
    }

    @Test
    void save_shouldSaveContentAndReplaceTags() {
        ContentDomainAggregate content = new ContentDomainAggregate(new ContentIdDomainValueObj(ID), OWNER_ID,
                ContentTypeDomainEnum.NOTE, TITLE, "摘要", "MARKDOWN", "正文", ContentStatusDomainEnum.DRAFT,
                VisibilityDomainEnum.PRIVATE, null, List.of("tag-1", "tag-2"));

        when(tokenContextProvider.getUserId()).thenReturn(java.util.Optional.of("admin"));
        when(contentMapper.selectById(ID)).thenReturn(null);

        TestIo.input("contentId", content.getId().getValue());
        TestIo.input("ownerId", content.getOwnerId());
        repository.save(content);

        verify(contentMapper).insert(any(ContentInfraDataObj.class));
        verify(contentTagMapper).deleteByContentIdAndTagIdsNotIn(ID, content.getTagIds());
        verify(contentTagMapper).insertBatch(any(List.class));
        TestIo.output("insertCalled", true);
        TestIo.output("tagsReplaced", true);
        assertTrue(true);
    }

    @Test
    void save_shouldDeleteAllTagsWhenTagIdsEmpty() {
        ContentDomainAggregate content = new ContentDomainAggregate(new ContentIdDomainValueObj(ID), OWNER_ID,
                ContentTypeDomainEnum.NOTE, TITLE, "摘要", "MARKDOWN", "正文", ContentStatusDomainEnum.DRAFT,
                VisibilityDomainEnum.PRIVATE, null, List.of());

        when(tokenContextProvider.getUserId()).thenReturn(java.util.Optional.of("admin"));
        when(contentMapper.selectById(ID)).thenReturn(null);

        TestIo.input("contentId", content.getId().getValue());
        TestIo.input("tagIds", "[]");
        repository.save(content);

        verify(contentTagMapper).deleteByContentIdAndTagIdsNotIn(ID, List.of());
        verify(contentTagMapper, org.mockito.Mockito.never()).insertBatch(any(List.class));
        TestIo.output("allTagsDeleted", true);
        assertTrue(true);
    }

    @Test
    void findById_shouldReturnContentWhenExists() {
        ContentInfraDataObj dataObject = new ContentInfraDataObj();
        dataObject.setId(ID);
        dataObject.setOwnerId(OWNER_ID);
        dataObject.setType(ContentTypeDomainEnum.NOTE.name());
        dataObject.setTitle(TITLE);
        dataObject.setSummary("摘要");
        dataObject.setBodyFormat("MARKDOWN");
        dataObject.setBody("正文");
        dataObject.setStatus(ContentStatusDomainEnum.DRAFT.name());
        dataObject.setVisibility(VisibilityDomainEnum.PRIVATE.name());
        dataObject.setDeleted(false);
        when(contentMapper.selectById(ID)).thenReturn(dataObject);
        when(contentTagMapper.selectTagIdsByContentId(ID)).thenReturn(List.of());

        TestIo.input("id", ID);
        Optional<ContentDomainAggregate> result = repository.findById(new ContentIdDomainValueObj(ID));

        assertTrue(result.isPresent());
        assertEquals(ID, result.get().getId().getValue());
        assertEquals(TITLE, result.get().getTitle());
        TestIo.output("found", true);
        TestIo.output("title", result.get().getTitle());
    }

    @Test
    void findById_shouldReturnEmptyWhenNotExists() {
        when(contentMapper.selectById(ID)).thenReturn(null);

        TestIo.input("id", ID);
        Optional<ContentDomainAggregate> result = repository.findById(new ContentIdDomainValueObj(ID));

        assertFalse(result.isPresent());
        TestIo.output("found", false);
    }

    @Test
    void findPage_shouldReturnPagedResult() {
        ContentInfraDataObj dataObject = new ContentInfraDataObj();
        dataObject.setId(ID);
        dataObject.setOwnerId(OWNER_ID);
        dataObject.setType(ContentTypeDomainEnum.NOTE.name());
        dataObject.setTitle(TITLE);
        dataObject.setSummary("摘要");
        dataObject.setBodyFormat("MARKDOWN");
        dataObject.setBody("正文");
        dataObject.setStatus(ContentStatusDomainEnum.DRAFT.name());
        dataObject.setVisibility(VisibilityDomainEnum.PRIVATE.name());
        dataObject.setDeleted(false);

        Page<ContentInfraDataObj> pageResult = new Page<>(1, 10);
        pageResult.setRecords(List.of(dataObject));
        pageResult.setTotal(1L);
        when(contentMapper.selectPage(any(Page.class), any())).thenReturn(pageResult);
        when(contentTagMapper.selectTagIdsByContentId(ID)).thenReturn(List.of());

        TestIo.input("page", 1);
        TestIo.input("size", 10);
        PageResult<ContentDomainAggregate> result = repository.findPage(1, 10, null, null, null, OWNER_ID);

        assertEquals(1, result.getTotal());
        assertEquals(1, result.getRecords().size());
        TestIo.output("total", result.getTotal());
        TestIo.output("recordsSize", result.getRecords().size());
    }

    @Test
    void findPublicPage_shouldReturnPublishedPublicContents() {
        ContentInfraDataObj dataObject = new ContentInfraDataObj();
        dataObject.setId(ID);
        dataObject.setOwnerId(OWNER_ID);
        dataObject.setType(ContentTypeDomainEnum.NOTE.name());
        dataObject.setTitle(TITLE);
        dataObject.setSummary("摘要");
        dataObject.setBodyFormat("MARKDOWN");
        dataObject.setBody("正文");
        dataObject.setStatus(ContentStatusDomainEnum.PUBLISHED.name());
        dataObject.setVisibility(VisibilityDomainEnum.PUBLIC.name());
        dataObject.setDeleted(false);

        Page<ContentInfraDataObj> pageResult = new Page<>(1, 10);
        pageResult.setRecords(List.of(dataObject));
        pageResult.setTotal(1L);
        when(contentMapper.selectPage(any(Page.class), any())).thenReturn(pageResult);
        when(contentTagMapper.selectContentIdsByTagIds(any())).thenReturn(List.of(ID));

        TestIo.input("page", 1);
        TestIo.input("size", 10);
        PageResult<ContentDomainAggregate> result = repository.findPublicPage(1, 10, null, null, List.of());

        assertEquals(1, result.getTotal());
        TestIo.output("total", result.getTotal());
    }

    @Test
    void findByTitleLike_shouldReturnMatchingContents() {
        ContentInfraDataObj dataObject = new ContentInfraDataObj();
        dataObject.setId(ID);
        dataObject.setOwnerId(OWNER_ID);
        dataObject.setType(ContentTypeDomainEnum.NOTE.name());
        dataObject.setTitle(TITLE);
        dataObject.setSummary("摘要");
        dataObject.setBodyFormat("MARKDOWN");
        dataObject.setBody("正文");
        dataObject.setStatus(ContentStatusDomainEnum.DRAFT.name());
        dataObject.setVisibility(VisibilityDomainEnum.PRIVATE.name());
        dataObject.setDeleted(false);
        when(contentMapper.selectList(any())).thenReturn(List.of(dataObject));
        when(contentTagMapper.selectTagIdsByContentId(ID)).thenReturn(List.of());

        TestIo.input("keyword", TITLE);
        List<ContentDomainAggregate> result = repository.findByTitleLike(TITLE);

        assertEquals(1, result.size());
        TestIo.output("resultSize", result.size());
    }

    @Test
    void deleteById_shouldSoftDelete() {
        ContentInfraDataObj dataObject = new ContentInfraDataObj();
        dataObject.setId(ID);
        dataObject.setOwnerId(OWNER_ID);
        dataObject.setType(ContentTypeDomainEnum.NOTE.name());
        dataObject.setTitle(TITLE);
        dataObject.setSummary("摘要");
        dataObject.setBodyFormat("MARKDOWN");
        dataObject.setBody("正文");
        dataObject.setStatus(ContentStatusDomainEnum.DRAFT.name());
        dataObject.setVisibility(VisibilityDomainEnum.PRIVATE.name());
        dataObject.setDeleted(false);
        when(contentMapper.selectById(ID)).thenReturn(dataObject);
        when(contentTagMapper.selectTagIdsByContentId(ID)).thenReturn(List.of());
        when(tokenContextProvider.getUserId()).thenReturn(java.util.Optional.of("admin"));

        TestIo.input("id", ID);
        repository.deleteById(new ContentIdDomainValueObj(ID));

        verify(contentMapper).updateById(any(ContentInfraDataObj.class));
        TestIo.output("softDeleteCalled", true);
        assertTrue(true);
    }

    @Test
    void findByOwnerAndKeyword_shouldReturnContents() {
        ContentInfraDataObj dataObject = new ContentInfraDataObj();
        dataObject.setId(ID);
        dataObject.setOwnerId(OWNER_ID);
        dataObject.setType(ContentTypeDomainEnum.NOTE.name());
        dataObject.setTitle(TITLE);
        dataObject.setSummary("摘要");
        dataObject.setBodyFormat("MARKDOWN");
        dataObject.setBody("正文");
        dataObject.setStatus(ContentStatusDomainEnum.DRAFT.name());
        dataObject.setVisibility(VisibilityDomainEnum.PRIVATE.name());
        dataObject.setDeleted(false);
        when(contentMapper.selectList(any())).thenReturn(List.of(dataObject));
        when(contentTagMapper.selectTagIdsByContentId(ID)).thenReturn(List.of());

        TestIo.input("ownerId", OWNER_ID);
        TestIo.input("keyword", TITLE);
        List<ContentDomainAggregate> result = repository.findByOwnerAndKeyword(OWNER_ID, TITLE);

        assertEquals(1, result.size());
        TestIo.output("resultSize", result.size());
    }

}
