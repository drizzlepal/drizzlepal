package com.drizzlepal.domains.message.infrastructure.persistence.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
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

import com.drizzlepal.commons.security.TokenContextProvider;
import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.message.domain.model.aggregate.CommentDomainAggregate;
import com.drizzlepal.domains.message.infrastructure.persistence.dataobject.CommentInfraDataObj;
import com.drizzlepal.domains.message.infrastructure.persistence.mapper.CommentInfraMapper;

/**
 * {@link CommentInfraRepository} 单元测试（Mockito，不依赖数据库）。
 */
class CommentInfraRepositoryTest {

    private static final String ID = "cmt-1";
    private static final String TARGET_TYPE = "POST";
    private static final String TARGET_ID = "target-1";
    private static final String AUTHOR_ID = "user-1";
    private static final String CONTENT = "great";
    private static final LocalDateTime NOW = LocalDateTime.of(2026, 8, 12, 10, 0, 0);

    private CommentInfraMapper mapper;
    private TokenContextProvider tokenContextProvider;
    private CommentInfraRepository repository;

    @BeforeEach
    void setUp() {
        mapper = mock(CommentInfraMapper.class);
        tokenContextProvider = mock(TokenContextProvider.class);
        when(tokenContextProvider.getUserId()).thenReturn(Optional.of("admin"));
        repository = new CommentInfraRepository(mapper, null, tokenContextProvider);
    }

    @Test
    void save_new_shouldInsert() {
        CommentDomainAggregate comment = comment();
        when(mapper.selectById(ID)).thenReturn(null);

        TestIo.input("commentId", ID);
        repository.save(comment);

        TestIo.output("inserted", true);
        verify(mapper).insert(any(CommentInfraDataObj.class));
    }

    @Test
    void save_existing_shouldUpdate() {
        CommentDomainAggregate comment = comment();
        when(mapper.selectById(ID)).thenReturn(dataObject());

        TestIo.input("commentId", ID);
        repository.save(comment);

        TestIo.output("updated", true);
        verify(mapper).updateById(any(CommentInfraDataObj.class));
    }

    @Test
    void findById_found_shouldReturnComment() {
        when(mapper.selectById(ID)).thenReturn(dataObject());

        TestIo.input("id", ID);
        Optional<CommentDomainAggregate> result = repository.findById(ID);

        TestIo.output("present", result.isPresent());
        assertTrue(result.isPresent());
        assertEquals(ID, result.get().getId());
        assertEquals(CONTENT, result.get().getContent());
    }

    @Test
    void findById_missingOrDeleted_shouldReturnEmpty() {
        when(mapper.selectById(ID)).thenReturn(null);

        TestIo.input("id", "missing");
        assertFalse(repository.findById("missing").isPresent());

        CommentInfraDataObj deleted = dataObject();
        deleted.setDeleted(true);
        when(mapper.selectById(ID)).thenReturn(deleted);

        TestIo.input("id", "deleted");
        assertFalse(repository.findById(ID).isPresent());

        TestIo.output("bothEmpty", true);
    }

    @Test
    void findByTarget_shouldReturnComments() {
        when(mapper.selectList(any())).thenReturn(List.of(dataObject()));

        TestIo.input("targetId", TARGET_ID);
        List<CommentDomainAggregate> result = repository.findByTarget(TARGET_TYPE, TARGET_ID, 0, 10);

        TestIo.output("size", result.size());
        assertEquals(1, result.size());
    }

    @Test
    void countByTarget_shouldReturnCount() {
        when(mapper.selectCount(any())).thenReturn(3L);

        TestIo.input("targetId", TARGET_ID);
        long count = repository.countByTarget(TARGET_TYPE, TARGET_ID);

        TestIo.output("count", count);
        assertEquals(3L, count);
    }

    @Test
    void findTopLevelByTarget_shouldReturnComments() {
        when(mapper.selectList(any())).thenReturn(List.of(dataObject()));

        TestIo.input("targetId", TARGET_ID);
        List<CommentDomainAggregate> result = repository.findTopLevelByTarget(TARGET_TYPE, TARGET_ID, 0, 10);

        TestIo.output("size", result.size());
        assertEquals(1, result.size());
    }

    @Test
    void countTopLevelByTarget_shouldReturnCount() {
        when(mapper.selectCount(any())).thenReturn(2L);

        TestIo.input("targetId", TARGET_ID);
        long count = repository.countTopLevelByTarget(TARGET_TYPE, TARGET_ID);

        TestIo.output("count", count);
        assertEquals(2L, count);
    }

    @Test
    void findChildrenByParentId_shouldReturnChildren() {
        when(mapper.selectList(any())).thenReturn(List.of(dataObject()));

        TestIo.input("parentId", "parent-1");
        List<CommentDomainAggregate> result = repository.findChildrenByParentId("parent-1");

        TestIo.output("size", result.size());
        assertEquals(1, result.size());
    }

    @Test
    void deleteById_found_shouldSoftDelete() {
        when(mapper.selectById(ID)).thenReturn(dataObject());

        TestIo.input("id", ID);
        repository.deleteById(ID);

        TestIo.output("softDeleteCalled", true);
        verify(mapper).updateById(any(CommentInfraDataObj.class));
    }

    @Test
    void deleteById_missing_shouldNotUpdate() {
        when(mapper.selectById(ID)).thenReturn(null);

        TestIo.input("id", "missing");
        repository.deleteById("missing");

        TestIo.output("updated", false);
        verify(mapper, never()).updateById(any(CommentInfraDataObj.class));
    }

    private CommentDomainAggregate comment() {
        return new CommentDomainAggregate(ID, TARGET_TYPE, TARGET_ID, AUTHOR_ID, null, CONTENT);
    }

    private CommentInfraDataObj dataObject() {
        CommentInfraDataObj dataObject = new CommentInfraDataObj();
        dataObject.setId(ID);
        dataObject.setTargetType(TARGET_TYPE);
        dataObject.setTargetId(TARGET_ID);
        dataObject.setAuthorId(AUTHOR_ID);
        dataObject.setContent(CONTENT);
        dataObject.setLikeCount(0);
        dataObject.setStatus("NORMAL");
        dataObject.setDeleted(false);
        dataObject.setCreatedAt(NOW);
        return dataObject;
    }
}
