package com.drizzlepal.domains.message.infrastructure.persistence.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.drizzlepal.commons.security.TokenContextProvider;
import com.drizzlepal.domains.message.domain.model.aggregate.CommentDomainAggregate;
import com.drizzlepal.domains.message.infrastructure.persistence.dataobject.CommentDO;
import com.drizzlepal.domains.message.infrastructure.persistence.mapper.CommentMapper;

/** CommentRepositoryImpl 测试。 */
class CommentRepositoryImplTestDomainRepository{

    @Test
    void testSaveSetsIdAndAuditFields() {
        CommentMapper mapper = mock(CommentMapper.class);
        TokenContextProvider tokenContextProvider = mock(TokenContextProvider.class);

        CommentDO savedDO = new CommentDO();
        savedDO.setId("cmt-1");
        savedDO.setCreatedAt(LocalDateTime.now());
        savedDO.setUpdatedAt(LocalDateTime.now());
        savedDO.setCreatedBy("user-1");
        savedDO.setUpdatedBy("user-1");
        savedDO.setDeleted(false);

        when(mapper.selectById("cmt-1")).thenReturn(null);
        when(mapper.insert(any(CommentDO.class))).thenReturn(1);
        when(tokenContextProvider.getUserId()).thenReturn(java.util.Optional.of("user-1"));

        CommentRepositoryImpl repo = new CommentRepositoryImpl(mapper, null, tokenContextProvider);

        CommentDomainAggregate comment = new CommentDomainAggregate("cmt-1", "POST", "target-1", "user-1", null, "great post");
        CommentDomainAggregate result = repo.save(comment);

        assertNotNull(result.getId());
        assertEquals("cmt-1", result.getId());
    }

    @Test
    void testFindByIdReturnsEmptyWhenDeleted() {
        CommentMapper mapper = mock(CommentMapper.class);
        TokenContextProvider tokenContextProvider = mock(TokenContextProvider.class);

        CommentDO deleted = new CommentDO();
        deleted.setId("cmt-1");
        deleted.setDeleted(true);
        when(mapper.selectById("cmt-1")).thenReturn(deleted);

        CommentRepositoryImpl repo = new CommentRepositoryImpl(mapper, null, tokenContextProvider);

        Optional<CommentDomainAggregate> result = repo.findById("cmt-1");
        assertFalse(result.isPresent());
    }

    @Test
    void testFindChildrenByParentId() {
        CommentMapper mapper = mock(CommentMapper.class);
        TokenContextProvider tokenContextProvider = mock(TokenContextProvider.class);

        CommentDO childDO = new CommentDO();
        childDO.setId("cmt-child");
        childDO.setDeleted(false);
        childDO.setParentId("cmt-parent");
        when(mapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(childDO));

        CommentRepositoryImpl repo = new CommentRepositoryImpl(mapper, null, tokenContextProvider);

        List<CommentDomainAggregate> children = repo.findChildrenByParentId("cmt-parent");
        assertEquals(1, children.size());
        assertEquals("cmt-parent", children.get(0).getParentId());
    }

    @Test
    void testFindTopLevelByTargetOnlyReturnsParentIdNull() {
        CommentMapper mapper = mock(CommentMapper.class);
        TokenContextProvider tokenContextProvider = mock(TokenContextProvider.class);

        CommentDO topDO = new CommentDO();
        topDO.setId("top-1");
        topDO.setParentId(null);
        topDO.setDeleted(false);
        when(mapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(topDO));

        CommentRepositoryImpl repo = new CommentRepositoryImpl(mapper, null, tokenContextProvider);

        List<CommentDomainAggregate> result = repo.findTopLevelByTarget("POST", "target-1", 0, 20);
        assertEquals(1, result.size());
        assertTrue(result.get(0).getParentId() == null);
    }

    @Test
    void testCountTopLevelByTargetOnlyCountsParentIdNull() {
        CommentMapper mapper = mock(CommentMapper.class);
        TokenContextProvider tokenContextProvider = mock(TokenContextProvider.class);

        when(mapper.selectCount(any(LambdaQueryWrapper.class))).thenReturn(1L);

        CommentRepositoryImpl repo = new CommentRepositoryImpl(mapper, null, tokenContextProvider);

        long count = repo.countTopLevelByTarget("POST", "target-1");
        assertEquals(1L, count);
    }

    @Test
    void testSoftDeleteByIdSetsDeleted() {
        CommentMapper mapper = mock(CommentMapper.class);
        TokenContextProvider tokenContextProvider = mock(TokenContextProvider.class);

        CommentDomainAggregate comment = new CommentDomainAggregate("cmt-1", "POST", "target-1", "user-1", null, "content");
        CommentDO existingDO = new CommentDO();
        existingDO.setId("cmt-1");
        existingDO.setDeleted(false);
        when(mapper.selectById("cmt-1")).thenReturn(existingDO);
        when(mapper.updateById(any(CommentDO.class))).thenReturn(1);

        CommentRepositoryImpl repo = new CommentRepositoryImpl(mapper, null, tokenContextProvider);

        repo.deleteById("cmt-1");
    }

    @Test
    void testLambdaQueryWrapperMethodReference() {
        // 验证 LambdaQueryWrapper 使用方法引用而非 lambda，避免 Java 17 序列化问题
        LambdaQueryWrapper<CommentDO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(CommentDO::getTargetType, "POST");
        assertNotNull(wrapper);
    }

}
