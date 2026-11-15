package com.drizzlepal.domains.message.infrastructure.persistence.repository;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.drizzlepal.domains.common.infrastructure.persistence.repository.InfrastructureRepository;
import com.drizzlepal.domains.message.domain.repository.CommentLikeDomainRepository;
import com.drizzlepal.domains.message.infrastructure.persistence.dataobject.CommentLikeInfraDataObj;
import com.drizzlepal.domains.message.infrastructure.persistence.mapper.CommentLikeInfraMapper;

/** 评论点赞记录仓储实现。 */
@Repository
@Transactional
public class CommentLikeInfraRepository implements CommentLikeDomainRepository, InfrastructureRepository {

    /** 评论点赞 Mapper。 */
    private final CommentLikeInfraMapper mapper;

    /**
     * 构造评论点赞记录仓储实现。
     *
     * @param mapper 评论点赞 Mapper
     */
    public CommentLikeInfraRepository(CommentLikeInfraMapper mapper) {
        this.mapper = mapper;
    }

    @Override
    public boolean existsByCommentIdAndUserId(String commentId, String userId) {
        LambdaQueryWrapper<CommentLikeInfraDataObj> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(CommentLikeInfraDataObj::getCommentId, commentId);
        wrapper.eq(CommentLikeInfraDataObj::getUserId, userId);
        wrapper.eq(CommentLikeInfraDataObj::getDeleted, Boolean.FALSE);
        return mapper.selectCount(wrapper) > 0;
    }

    @Override
    public void save(String commentId, String userId) {
        LocalDateTime now = LocalDateTime.now();
        CommentLikeInfraDataObj dataObject = new CommentLikeInfraDataObj();
        dataObject.setId(java.util.UUID.randomUUID().toString());
        dataObject.setCommentId(commentId);
        dataObject.setUserId(userId);
        dataObject.setCreatedAt(now);
        dataObject.setUpdatedAt(now);
        dataObject.setDeleted(Boolean.FALSE);
        mapper.insert(dataObject);
    }

    @Override
    public void deleteByCommentIdAndUserId(String commentId, String userId) {
        LambdaQueryWrapper<CommentLikeInfraDataObj> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(CommentLikeInfraDataObj::getCommentId, commentId);
        wrapper.eq(CommentLikeInfraDataObj::getUserId, userId);
        List<CommentLikeInfraDataObj> list = mapper.selectList(wrapper);
        LocalDateTime now = LocalDateTime.now();
        for (CommentLikeInfraDataObj obj : list) {
            obj.setDeleted(Boolean.TRUE);
            obj.setUpdatedAt(now);
            mapper.updateById(obj);
        }
    }

    @Override
    public long countByCommentId(String commentId) {
        LambdaQueryWrapper<CommentLikeInfraDataObj> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(CommentLikeInfraDataObj::getCommentId, commentId);
        wrapper.eq(CommentLikeInfraDataObj::getDeleted, Boolean.FALSE);
        return mapper.selectCount(wrapper);
    }

}
