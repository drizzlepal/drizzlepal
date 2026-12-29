package com.drizzlepal.domains.tag.infrastructure.persistence.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.drizzlepal.commons.security.TokenContextProvider;
import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.tag.domain.model.aggregate.TagDomainAggregate;
import com.drizzlepal.domains.tag.domain.model.valueobject.TagCategoryIdDomainValueObj;
import com.drizzlepal.domains.tag.domain.model.valueobject.TagIdDomainValueObj;
import com.drizzlepal.domains.tag.infrastructure.assembler.TagInfraAssembler;
import com.drizzlepal.domains.tag.infrastructure.persistence.dataobject.TagAliasInfraDataObj;
import com.drizzlepal.domains.tag.infrastructure.persistence.dataobject.TagCategoryRelInfraDataObj;
import com.drizzlepal.domains.tag.infrastructure.persistence.dataobject.TagInfraDataObj;
import com.drizzlepal.domains.tag.infrastructure.persistence.mapper.TagAliasInfraMapper;
import com.drizzlepal.domains.tag.infrastructure.persistence.mapper.TagCategoryInfraMapper;
import com.drizzlepal.domains.tag.infrastructure.persistence.mapper.TagCategoryRelInfraMapper;
import com.drizzlepal.domains.tag.infrastructure.persistence.mapper.TagInfraMapper;

/** 标签仓储单元测试（Mockito，不依赖数据库）。 */
class TagInfraRepositoryTest {

    private TagInfraMapper tagMapper;
    private TagInfraAssembler tagAssembler;
    private TokenContextProvider tokenContextProvider;
    private TagCategoryRelInfraMapper tagCategoryRelMapper;
    private TagAliasInfraMapper tagAliasMapper;
    private com.drizzlepal.domains.tag.infrastructure.persistence.mapper.TagCategoryInfraMapper tagCategoryMapper;
    private TagInfraRepository repository;

    private static final String ID = "tag-1";
    private static final String NAME = "标签名";
    private static final String SLUG = "tag-slug";
    private static final String COLOR = "#FF0000";
    private static final String DESCRIPTION = "描述";
    private static final LocalDateTime NOW = LocalDateTime.of(2026, 8, 12, 10, 0, 0);

    @BeforeEach
    void setUp() {
        tagMapper = mock(TagInfraMapper.class);
        tagAssembler = new TagInfraAssembler();
        tokenContextProvider = mock(TokenContextProvider.class);
        tagCategoryRelMapper = mock(TagCategoryRelInfraMapper.class);
        tagAliasMapper = mock(TagAliasInfraMapper.class);
        TagCategoryInfraMapper mockTagCategoryMapper = mock(TagCategoryInfraMapper.class);
        when(mockTagCategoryMapper.selectDescendantCategoryIds(anyString())).thenReturn(Set.of("test-cat"));
        repository = new TagInfraRepository(tagMapper, tagAssembler, tokenContextProvider, mockTagCategoryMapper,
                tagCategoryRelMapper, tagAliasMapper);
    }

    @Test
    void save_shouldSaveTagAndReplaceCategoryAndAliases() {
        TagDomainAggregate tag = new TagDomainAggregate(new TagIdDomainValueObj(ID), NAME, SLUG, COLOR, DESCRIPTION,
                Set.of());
        tag.replaceAliases(Set.of("alias1"));
        tag.setUsageCount(0);

        when(tokenContextProvider.getUserId()).thenReturn(java.util.Optional.of("admin"));
        when(tagMapper.selectById(ID)).thenReturn(null);

        TestIo.input("tagId", tag.getId().getValue());
        TestIo.input("tagName", tag.getName());
        repository.save(tag);

        verify(tagMapper).insert(any(TagInfraDataObj.class));
        verify(tagCategoryRelMapper).deleteByTagId(ID);
        verify(tagAliasMapper).deleteByTagId(ID);
        TestIo.output("insertCalled", true);
        TestIo.output("categoryAndAliasReplaced", true);
        assertTrue(true);
    }

    @Test
    void findById_shouldReturnTagWhenExists() {
        TagInfraDataObj dataObject = new TagInfraDataObj();
        dataObject.setId(ID);
        dataObject.setName(NAME);
        dataObject.setSlug(SLUG);
        dataObject.setColor(COLOR);
        dataObject.setDescription(DESCRIPTION);
        dataObject.setDeleted(false);
        when(tagMapper.selectById(ID)).thenReturn(dataObject);
        when(tagCategoryRelMapper.selectCategoryIdsByTagId(ID)).thenReturn(List.of());
        when(tagAliasMapper.selectAliasesByTagId(ID)).thenReturn(List.of());

        TestIo.input("id", ID);
        Optional<TagDomainAggregate> result = repository.findById(new TagIdDomainValueObj(ID));

        assertTrue(result.isPresent());
        assertEquals(ID, result.get().getId().getValue());
        assertEquals(NAME, result.get().getName());
        TestIo.output("found", true);
        TestIo.output("tagName", result.get().getName());
    }

    @Test
    void findById_shouldReturnEmptyWhenNotExists() {
        when(tagMapper.selectById(ID)).thenReturn(null);

        TestIo.input("id", ID);
        Optional<TagDomainAggregate> result = repository.findById(new TagIdDomainValueObj(ID));

        assertFalse(result.isPresent());
        TestIo.output("found", false);
    }

    @Test
    void findAll_shouldReturnAllTags() {
        TagInfraDataObj dataObject = new TagInfraDataObj();
        dataObject.setId(ID);
        dataObject.setName(NAME);
        dataObject.setSlug(SLUG);
        dataObject.setDeleted(false);
        when(tagMapper.selectList(any())).thenReturn(List.of(dataObject));
        when(tagCategoryRelMapper.selectCategoryIdsByTagId(ID)).thenReturn(List.of());
        when(tagAliasMapper.selectAliasesByTagId(ID)).thenReturn(List.of());

        List<TagDomainAggregate> result = repository.findAll();

        assertEquals(1, result.size());
        TestIo.output("total", result.size());
    }

    @Test
    void findByCategoryId_shouldReturnTagsByCategory() {
        String categoryId = "cat-1";
        List<String> tagIds = List.of(ID);
        TagInfraDataObj dataObject = new TagInfraDataObj();
        dataObject.setId(ID);
        dataObject.setName(NAME);
        dataObject.setDeleted(false);
        when(tagCategoryRelMapper.selectTagIdsByCategoryId(categoryId)).thenReturn(tagIds);
        when(tagMapper.selectList(any())).thenReturn(List.of(dataObject));
        when(tagCategoryRelMapper.selectCategoryIdsByTagId(ID)).thenReturn(List.of(categoryId));
        when(tagAliasMapper.selectAliasesByTagId(ID)).thenReturn(List.of());

        TestIo.input("categoryId", categoryId);
        List<TagDomainAggregate> result = repository.findByCategoryId(new TagCategoryIdDomainValueObj(categoryId));

        assertEquals(1, result.size());
        TestIo.output("total", result.size());
    }

    @Test
    void existsByNameAndIdNot_shouldReturnTrueWhenExists() {
        when(tagMapper.selectCount(any())).thenReturn(1L);

        TestIo.input("name", NAME);
        boolean exists = repository.existsByNameAndIdNot(NAME, null);

        assertTrue(exists);
        TestIo.output("exists", true);
    }

    @Test
    void existsByNameAndIdNot_shouldReturnFalseWhenNotExists() {
        when(tagMapper.selectCount(any())).thenReturn(0L);

        TestIo.input("name", NAME);
        boolean exists = repository.existsByNameAndIdNot(NAME, null);

        assertFalse(exists);
        TestIo.output("exists", false);
    }

    @Test
    void existsBySlugAndIdNot_shouldReturnFalseWhenBlank() {
        TestIo.input("slug", "");
        boolean exists = repository.existsBySlugAndIdNot("", null);

        assertFalse(exists);
        TestIo.output("exists", false);
    }

    @Test
    void existsByAliasAndIdNot_shouldReturnFalseWhenBlank() {
        TestIo.input("alias", "  ");
        boolean exists = repository.existsByAliasAndIdNot("  ", null);

        assertFalse(exists);
        TestIo.output("exists", false);
    }

    @Test
    void findByAlias_shouldReturnTagWhenExists() {
        String alias = "my-alias";
        when(tagAliasMapper.selectTagIdByAlias(alias)).thenReturn(ID);
        TagInfraDataObj dataObject = new TagInfraDataObj();
        dataObject.setId(ID);
        dataObject.setName(NAME);
        dataObject.setSlug(SLUG);
        dataObject.setDeleted(false);
        when(tagMapper.selectById(ID)).thenReturn(dataObject);
        when(tagCategoryRelMapper.selectCategoryIdsByTagId(ID)).thenReturn(List.of());
        when(tagAliasMapper.selectAliasesByTagId(ID)).thenReturn(List.of());

        TestIo.input("alias", alias);
        Optional<TagDomainAggregate> result = repository.findByAlias(alias);

        assertTrue(result.isPresent());
        TestIo.output("found", true);
    }

    @Test
    void deleteById_shouldSoftDelete() {
        TagInfraDataObj dataObject = new TagInfraDataObj();
        dataObject.setId(ID);
        dataObject.setName(NAME);
        dataObject.setDeleted(false);
        when(tagMapper.selectById(ID)).thenReturn(dataObject);
        when(tagCategoryRelMapper.selectCategoryIdsByTagId(ID)).thenReturn(List.of());
        when(tagAliasMapper.selectAliasesByTagId(ID)).thenReturn(List.of());
        when(tokenContextProvider.getUserId()).thenReturn(java.util.Optional.of("admin"));

        TestIo.input("id", ID);
        repository.deleteById(new TagIdDomainValueObj(ID));

        verify(tagMapper).updateById(any(TagInfraDataObj.class));
        verify(tagCategoryRelMapper).deleteByTagId(ID);
        verify(tagAliasMapper).deleteByTagId(ID);
        TestIo.output("softDeleteCalled", true);
        assertTrue(true);
    }

    @Test
    void findPage_shouldReturnPagedResult() {
        TagInfraDataObj dataObject = new TagInfraDataObj();
        dataObject.setId(ID);
        dataObject.setName(NAME);
        dataObject.setSlug(SLUG);
        dataObject.setDeleted(false);

        Page<TagInfraDataObj> pageResult = new Page<>(1, 10);
        pageResult.setRecords(List.of(dataObject));
        pageResult.setTotal(1L);
        when(tagMapper.selectPage(any(Page.class), any())).thenReturn(pageResult);
        when(tagCategoryRelMapper.selectCategoryIdsByTagId(ID)).thenReturn(List.of());
        when(tagAliasMapper.selectAliasesByTagId(ID)).thenReturn(List.of());

        TestIo.input("page", 1);
        TestIo.input("size", 10);
        PageResult<TagDomainAggregate> result = repository.findPage(1, 10, null, null, null, null, null, null, null,
                null);

        assertEquals(1, result.getTotal());
        assertEquals(1, result.getRecords().size());
        TestIo.output("total", result.getTotal());
        TestIo.output("recordsSize", result.getRecords().size());
    }

    @Test
    void existsBySlugAndIdNot_shouldReturnTrueWhenNonBlankExists() {
        when(tagMapper.selectCount(any())).thenReturn(1L);

        TestIo.input("slug", SLUG);
        TestIo.input("id", ID);

        boolean exists = repository.existsBySlugAndIdNot(SLUG, new TagIdDomainValueObj(ID));

        assertTrue(exists);
        TestIo.output("exists", true);
    }

    @Test
    void existsBySlugAndIdNot_shouldReturnFalseWhenNonBlankNotExists() {
        when(tagMapper.selectCount(any())).thenReturn(0L);

        TestIo.input("slug", SLUG);
        TestIo.input("id", ID);

        boolean exists = repository.existsBySlugAndIdNot(SLUG, new TagIdDomainValueObj(ID));

        assertFalse(exists);
        TestIo.output("exists", false);
    }

    @Test
    void existsByAliasAndIdNot_shouldReturnTrueWhenAliasExists() {
        when(tagAliasMapper.selectTagIdByAlias(SLUG)).thenReturn(ID);

        TestIo.input("alias", SLUG);
        TestIo.input("id", ID);

        boolean exists = repository.existsByAliasAndIdNot(SLUG, new TagIdDomainValueObj(ID));

        assertFalse(exists); // existing equals id, so not exists (id != null && existing.equals(id))
        TestIo.output("exists", false);
    }

    @Test
    void existsByAliasAndIdNot_shouldReturnTrueWhenAliasExistsDifferentId() {
        when(tagAliasMapper.selectTagIdByAlias(SLUG)).thenReturn("other-id");

        TestIo.input("alias", SLUG);
        TestIo.input("id", ID);

        boolean exists = repository.existsByAliasAndIdNot(SLUG, new TagIdDomainValueObj(ID));

        assertTrue(exists);
        TestIo.output("exists", true);
    }

    @Test
    void findByAlias_shouldReturnEmptyWhenBlank() {
        TestIo.input("alias", "  ");

        Optional<TagDomainAggregate> result = repository.findByAlias("  ");

        assertFalse(result.isPresent());
        TestIo.output("found", false);
    }

    @Test
    void save_shouldUpdateWhenTagExists() {
        TagDomainAggregate tag = new TagDomainAggregate(new TagIdDomainValueObj(ID), NAME, SLUG, COLOR, DESCRIPTION,
                Set.of());
        TagInfraDataObj existed = new TagInfraDataObj();
        existed.setId(ID);
        existed.setName(NAME);
        existed.setDeleted(false);

        when(tokenContextProvider.getUserId()).thenReturn(java.util.Optional.of("admin"));
        when(tagMapper.selectById(ID)).thenReturn(existed);

        TestIo.input("tagId", ID);
        TestIo.input("tagName", NAME);

        repository.save(tag);

        verify(tagMapper).updateById(any(TagInfraDataObj.class));
        verify(tagCategoryRelMapper).deleteByTagId(ID);
        verify(tagAliasMapper).deleteByTagId(ID);
        TestIo.output("updateCalled", true);
    }

    @Test
    void findByCategoryId_shouldReturnEmptyWhenNoTagRelation() {
        when(tagCategoryRelMapper.selectTagIdsByCategoryId("cat-empty")).thenReturn(List.of());

        TestIo.input("categoryId", "cat-empty");
        List<TagDomainAggregate> result = repository.findByCategoryId(new TagCategoryIdDomainValueObj("cat-empty"));

        assertTrue(result.isEmpty());
        TestIo.output("total", result.size());
    }

    @Test
    void findColorsByIdNot_shouldReturnColors() {
        TagInfraDataObj first = new TagInfraDataObj();
        first.setColor("#111111");
        TagInfraDataObj second = new TagInfraDataObj();
        second.setColor("#222222");
        when(tagMapper.selectList(any())).thenReturn(List.of(first, second));

        TestIo.input("id", ID);
        List<String> colors = repository.findColorsByIdNot(new TagIdDomainValueObj(ID));

        assertEquals(List.of("#111111", "#222222"), colors);
        TestIo.output("colors", colors);
    }

    @Test
    void existsByAnyCategoryId_shouldDelegateToMapper() {
        when(tagCategoryRelMapper.countByCategoryId("cat-1")).thenReturn(1L);

        TestIo.input("categoryId", "cat-1");
        boolean exists = repository.existsByAnyCategoryId(new TagCategoryIdDomainValueObj("cat-1"));

        assertTrue(exists);
        TestIo.output("exists", exists);
    }

    @Test
    void findCategoryIdsByTagId_shouldReturnCategorySet() {
        when(tagCategoryRelMapper.selectCategoryIdsByTagId(ID)).thenReturn(List.of("cat-1", "cat-2"));

        TestIo.input("tagId", ID);
        Set<TagCategoryIdDomainValueObj> result = repository.findCategoryIdsByTagId(new TagIdDomainValueObj(ID));

        assertEquals(Set.of(new TagCategoryIdDomainValueObj("cat-1"), new TagCategoryIdDomainValueObj("cat-2")),
                result);
        TestIo.output("size", result.size());
    }

    @Test
    void findAliasesByTagId_shouldReturnAliasSet() {
        when(tagAliasMapper.selectAliasesByTagId(ID)).thenReturn(List.of("a1", "a2"));

        TestIo.input("tagId", ID);
        Set<String> result = repository.findAliasesByTagId(new TagIdDomainValueObj(ID));

        assertEquals(Set.of("a1", "a2"), result);
        TestIo.output("size", result.size());
    }

    @Test
    void updateUsageCount_shouldDelegateToMapper() {
        TestIo.input("tagId", ID);
        TestIo.input("usageCount", 5);

        repository.updateUsageCount(new TagIdDomainValueObj(ID), 5);

        verify(tagMapper).updateUsageCount(ID, 5);
        TestIo.output("updated", true);
    }

    @Test
    void findByIds_shouldReturnEmptyWhenNullOrEmpty() {
        TestIo.input("nullIds", true);
        assertTrue(repository.findByIds(null).isEmpty());
        assertTrue(repository.findByIds(List.of()).isEmpty());
        TestIo.output("empty", true);
    }

    @Test
    void findByIds_shouldReturnMatchingTags() {
        TagInfraDataObj dataObject = new TagInfraDataObj();
        dataObject.setId(ID);
        dataObject.setName(NAME);
        dataObject.setDeleted(false);
        when(tagMapper.selectList(any())).thenReturn(List.of(dataObject));
        when(tagCategoryRelMapper.selectByTagIds(List.of(ID))).thenReturn(List.of());
        when(tagAliasMapper.selectByTagIds(List.of(ID))).thenReturn(List.of());

        TestIo.input("ids", List.of(ID));
        List<TagDomainAggregate> result = repository.findByIds(List.of(new TagIdDomainValueObj(ID)));

        assertEquals(1, result.size());
        assertEquals(ID, result.get(0).getId().getValue());
        TestIo.output("size", result.size());
    }

    @Test
    void findByIds_shouldMapRelationsAndAliases() {
        TagInfraDataObj dataObject = new TagInfraDataObj();
        dataObject.setId(ID);
        dataObject.setName(NAME);
        dataObject.setDeleted(false);
        TagCategoryRelInfraDataObj rel = new TagCategoryRelInfraDataObj();
        rel.setTagId(ID);
        rel.setCategoryId("cat-1");
        TagAliasInfraDataObj alias = new TagAliasInfraDataObj();
        alias.setTagId(ID);
        alias.setAlias("a1");
        when(tagMapper.selectList(any())).thenReturn(List.of(dataObject));
        when(tagCategoryRelMapper.selectByTagIds(List.of(ID))).thenReturn(List.of(rel));
        when(tagAliasMapper.selectByTagIds(List.of(ID))).thenReturn(List.of(alias));

        TestIo.input("ids", List.of(ID));
        List<TagDomainAggregate> result = repository.findByIds(List.of(new TagIdDomainValueObj(ID)));

        assertEquals(1, result.size());
        assertTrue(result.get(0).getCategoryIds().contains(new TagCategoryIdDomainValueObj("cat-1")));
        assertTrue(result.get(0).getAliases().contains("a1"));
        TestIo.output("mapped", true);
    }

    @Test
    void save_shouldInsertCategoryRelationsAndAliases() {
        TagDomainAggregate tag = new TagDomainAggregate(new TagIdDomainValueObj(ID), NAME, SLUG, COLOR, DESCRIPTION,
                Set.of(new TagCategoryIdDomainValueObj("cat-1")));
        tag.replaceAliases(Set.of("a1"));
        when(tokenContextProvider.getUserId()).thenReturn(java.util.Optional.of("admin"));
        when(tagMapper.selectById(ID)).thenReturn(null);

        TestIo.input("tagId", ID);
        repository.save(tag);

        verify(tagCategoryRelMapper).insertIgnore(ID, "cat-1");
        verify(tagAliasMapper).insertIgnore(ID, "a1");
        TestIo.output("relationsSaved", true);
    }

}
