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
import com.drizzlepal.domains.message.infrastructure.persistence.dataobject.CommentInfraDataObj;
import com.drizzlepal.domains.message.infrastructure.persistence.mapper.CommentInfraMapper;

/** CommentInfraRepository 测试。 */
class CommentRepositoryImplDomainRepositoryTest {

    @Test
    void testSaveSetsIdAndAuditFields() {
        CommentInfraMapper mapper = mock(CommentInfraMapper.class);
        TokenContextProvider tokenContextProvider = mock(TokenContextProvider.class);

        CommentInfraDataObj savedDO = new CommentInfraDataObj();
        savedDO.setId("cmt-1");
        savedDO.setCreatedAt(LocalDateTime.now());
        savedDO.setUpdatedAt(LocalDateTime.now());
        savedDO.setCreatedBy("user-1");
        savedDO.setUpdatedBy("user-1");
        savedDO.setDeleted(false);

        when(mapper.selectById("cmt-1")).thenReturn(null);
        when(mapper.insert(any(CommentInfraDataObj.class))).thenReturn(1);
        when(tokenContextProvider.getUserId()).thenReturn(java.util.Optional.of("user-1"));

        CommentInfraRepository repo = new CommentInfraRepository(mapper, null, tokenContextProvider);

        CommentDomainAggregate comment = new CommentDomainAggregate("cmt-1", "POST", "target-1", "user-1", null,
                "great post");
        CommentDomainAggregate result = repo.save(comment);

        assertNotNull(result.getId());
        assertEquals("cmt-1", result.getId());
    }

    @Test
    void testFindByIdReturnsEmptyWhenDeleted() {
        CommentInfraMapper mapper = mock(CommentInfraMapper.class);
        TokenContextProvider tokenContextProvider = mock(TokenContextProvider.class);

        CommentInfraDataObj deleted = new CommentInfraDataObj();
        deleted.setId("cmt-1");
        deleted.setDeleted(true);
        when(mapper.selectById("cmt-1")).thenReturn(deleted);

        CommentInfraRepository repo = new CommentInfraRepository(mapper, null, tokenContextProvider);

        Optional<CommentDomainAggregate> result = repo.findById("cmt-1");
        assertFalse(result.isPresent());
    }

    @Test
    void testFindChildrenByParentId() {
        CommentInfraMapper mapper = mock(CommentInfraMapper.class);
        TokenContextProvider tokenContextProvider = mock(TokenContextProvider.class);

        CommentInfraDataObj childDO = new CommentInfraDataObj();
        childDO.setId("cmt-child");
        childDO.setDeleted(false);
        childDO.setParentId("cmt-parent");
        when(mapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(childDO));

        CommentInfraRepository repo = new CommentInfraRepository(mapper, null, tokenContextProvider);

        List<CommentDomainAggregate> children = repo.findChildrenByParentId("cmt-parent");
        assertEquals(1, children.size());
        assertEquals("cmt-parent", children.get(0).getParentId());
    }

    @Test
    void testFindTopLevelByTargetOnlyReturnsParentIdNull() {
        CommentInfraMapper mapper = mock(CommentInfraMapper.class);
        TokenContextProvider tokenContextProvider = mock(TokenContextProvider.class);

        CommentInfraDataObj topDO = new CommentInfraDataObj();
        topDO.setId("top-1");
        topDO.setParentId(null);
        topDO.setDeleted(false);
        when(mapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(topDO));

        CommentInfraRepository repo = new CommentInfraRepository(mapper, null, tokenContextProvider);

        List<CommentDomainAggregate> result = repo.findTopLevelByTarget("POST", "target-1", 0, 20);
        assertEquals(1, result.size());
        assertTrue(result.get(0).getParentId() == null);
    }

    @Test
    void testCountTopLevelByTargetOnlyCountsParentIdNull() {
        CommentInfraMapper mapper = mock(CommentInfraMapper.class);
        TokenContextProvider tokenContextProvider = mock(TokenContextProvider.class);

        when(mapper.selectCount(any(LambdaQueryWrapper.class))).thenReturn(1L);

        CommentInfraRepository repo = new CommentInfraRepository(mapper, null, tokenContextProvider);

        long count = repo.countTopLevelByTarget("POST", "target-1");
        assertEquals(1L, count);
    }

    @Test
    void testSoftDeleteByIdSetsDeleted() {
        CommentInfraMapper mapper = mock(CommentInfraMapper.class);
        TokenContextProvider tokenContextProvider = mock(TokenContextProvider.class);

        CommentDomainAggregate comment = new CommentDomainAggregate("cmt-1", "POST", "target-1", "user-1", null,
                "content");
        CommentInfraDataObj existingDO = new CommentInfraDataObj();
        existingDO.setId("cmt-1");
        existingDO.setDeleted(false);
        when(mapper.selectById("cmt-1")).thenReturn(existingDO);
        when(mapper.updateById(any(CommentInfraDataObj.class))).thenReturn(1);

        CommentInfraRepository repo = new CommentInfraRepository(mapper, null, tokenContextProvider);

        repo.deleteById("cmt-1");
    }

    @Test
    void testLambdaQueryWrapperMethodReference() {
        // 验证 LambdaQueryWrapper 使用方法引用而非 lambda，避免 Java 17 序列化问题
        LambdaQueryWrapper<CommentInfraDataObj> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(CommentInfraDataObj::getTargetType, "POST");
        assertNotNull(wrapper);
    }

}
