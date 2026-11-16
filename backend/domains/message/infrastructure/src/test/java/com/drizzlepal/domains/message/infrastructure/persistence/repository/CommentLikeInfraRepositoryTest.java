package com.drizzlepal.domains.message.infrastructure.persistence.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.message.infrastructure.persistence.dataobject.CommentLikeInfraDataObj;
import com.drizzlepal.domains.message.infrastructure.persistence.mapper.CommentLikeInfraMapper;

/**
 * {@link CommentLikeInfraRepository} 单元测试：点赞存在性、新增、取消点赞、计数及数据对象存取。
 */
class CommentLikeInfraRepositoryTest {

    private static final String COMMENT_ID = "comment-1";
    private static final String USER_ID = "user-1";

    private CommentLikeInfraMapper mapper;
    private CommentLikeInfraRepository repository;

    @BeforeEach
    void setUp() {
        mapper = mock(CommentLikeInfraMapper.class);
        repository = new CommentLikeInfraRepository(mapper);
    }

    @Test
    void existsByCommentIdAndUserId_hit_shouldReturnTrue() {
        when(mapper.selectCount(any())).thenReturn(1L);

        TestIo.input("commentId", COMMENT_ID);
        boolean exists = repository.existsByCommentIdAndUserId(COMMENT_ID, USER_ID);

        TestIo.output("exists", exists);
        assertTrue(exists);
    }

    @Test
    void existsByCommentIdAndUserId_miss_shouldReturnFalse() {
        when(mapper.selectCount(any())).thenReturn(0L);

        TestIo.input("commentId", COMMENT_ID);
        boolean exists = repository.existsByCommentIdAndUserId(COMMENT_ID, USER_ID);

        TestIo.output("exists", exists);
        assertFalse(exists);
    }

    @Test
    void save_shouldInsert() {
        TestIo.input("commentId", COMMENT_ID);
        repository.save(COMMENT_ID, USER_ID);

        TestIo.output("saved", true);
        verify(mapper).insert(any(CommentLikeInfraDataObj.class));
    }

    @Test
    void deleteByCommentIdAndUserId_withRows_shouldSoftDelete() {
        CommentLikeInfraDataObj like = dataObject("like-1");
        when(mapper.selectList(any())).thenReturn(List.of(like));

        TestIo.input("commentId", COMMENT_ID);
        repository.deleteByCommentIdAndUserId(COMMENT_ID, USER_ID);

        TestIo.output("deleted", true);
        verify(mapper, times(1)).updateById(any(CommentLikeInfraDataObj.class));
        assertTrue(like.getDeleted());
    }

    @Test
    void deleteByCommentIdAndUserId_empty_shouldNotUpdate() {
        when(mapper.selectList(any())).thenReturn(List.of());

        TestIo.input("commentId", COMMENT_ID);
        repository.deleteByCommentIdAndUserId(COMMENT_ID, USER_ID);

        TestIo.output("deleted", false);
        verify(mapper, times(0)).updateById(any(CommentLikeInfraDataObj.class));
    }

    @Test
    void countByCommentId_shouldReturnCount() {
        when(mapper.selectCount(any())).thenReturn(3L);

        TestIo.input("commentId", COMMENT_ID);
        long count = repository.countByCommentId(COMMENT_ID);

        TestIo.output("count", count);
        assertEquals(3L, count);
    }

    @Test
    void dataObject_roundTrip_shouldPersistFields() {
        CommentLikeInfraDataObj dataObject = new CommentLikeInfraDataObj();
        dataObject.setCommentId(COMMENT_ID);
        dataObject.setUserId(USER_ID);

        TestIo.input("commentId", dataObject.getCommentId());
        assertEquals(COMMENT_ID, dataObject.getCommentId());
        assertEquals(USER_ID, dataObject.getUserId());
    }

    private CommentLikeInfraDataObj dataObject(String id) {
        CommentLikeInfraDataObj dataObject = new CommentLikeInfraDataObj();
        dataObject.setId(id);
        dataObject.setCommentId(COMMENT_ID);
        dataObject.setUserId(USER_ID);
        dataObject.setDeleted(false);
        return dataObject;
    }
}