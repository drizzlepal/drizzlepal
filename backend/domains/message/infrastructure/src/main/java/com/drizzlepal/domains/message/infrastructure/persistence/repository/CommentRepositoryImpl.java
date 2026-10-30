package com.drizzlepal.domains.message.infrastructure.persistence.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.drizzlepal.commons.security.TokenContextProvider;
import com.drizzlepal.domains.message.domain.model.aggregate.CommentDomainAggregate;
import com.drizzlepal.domains.message.domain.repository.CommentRepositoryDomainRepository;
import com.drizzlepal.domains.message.infrastructure.assembler.CommentDOAssembler;
import com.drizzlepal.domains.message.infrastructure.persistence.dataobject.CommentDO;
import com.drizzlepal.domains.message.infrastructure.persistence.mapper.CommentMapper;
import com.drizzlepal.domains.common.infrastructure.persistence.repository.BaseMybatisPlusRepository;

/** 评论仓储实现。 */
@Repository
public class CommentRepositoryImpl extends BaseMybatisPlusRepository<CommentMapper, CommentDO>
        implements CommentRepositoryDomainRepository {

    private final CommentDOAssembler commentDOAssembler;

    private final TokenContextProvider tokenContextProvider;

    /**
     * 构造评论仓储实现。
     *
     * @param commentMapper        评论 Mapper
     * @param commentDOAssembler   评论 DO 装配器
     * @param tokenContextProvider 令牌上下文提供者
     */
    public CommentRepositoryImpl(CommentMapper commentMapper, CommentDOAssembler commentDOAssembler,
            TokenContextProvider tokenContextProvider) {
        super(commentMapper);
        this.commentDOAssembler = commentDOAssembler;
        this.tokenContextProvider = tokenContextProvider;
    }

    @Override
    @Transactional
    public CommentDomainAggregate save(CommentDomainAggregate comment) {
        CommentDO dataObject = commentDOAssembler.toDataObject(comment);
        saveOrUpdate(dataObject);
        comment.setCreatedAt(dataObject.getCreatedAt());
        comment.setUpdatedAt(dataObject.getUpdatedAt());
        comment.setCreatedBy(dataObject.getCreatedBy());
        comment.setUpdatedBy(dataObject.getUpdatedBy());
        comment.setDeleted(Boolean.TRUE.equals(dataObject.getDeleted()));
        return comment;
    }

    @Override
    public Optional<CommentDomainAggregate> findById(String id) {
        return findActiveById(id).map(dataObject -> CommentDOAssembler.toDomain(dataObject));
    }

    @Override
    public List<CommentDomainAggregate> findByTarget(String targetType, String targetId, int offset, int limit) {
        LambdaQueryWrapper<CommentDO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(CommentDO::getTargetType, targetType);
        wrapper.eq(CommentDO::getTargetId, targetId);
        wrapper.eq(CommentDO::getDeleted, Boolean.FALSE);
        wrapper.orderByDesc(CommentDO::getCreatedAt);
        wrapper.last("LIMIT " + limit + " OFFSET " + offset);
        return mapper.selectList(wrapper).stream().map(CommentDOAssembler::toDomain).toList();
    }

    @Override
    public long countByTarget(String targetType, String targetId) {
        LambdaQueryWrapper<CommentDO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(CommentDO::getTargetType, targetType);
        wrapper.eq(CommentDO::getTargetId, targetId);
        wrapper.eq(CommentDO::getDeleted, Boolean.FALSE);
        return mapper.selectCount(wrapper);
    }

    @Override
    public List<CommentDomainAggregate> findTopLevelByTarget(String targetType, String targetId, int offset, int limit) {
        LambdaQueryWrapper<CommentDO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(CommentDO::getTargetType, targetType);
        wrapper.eq(CommentDO::getTargetId, targetId);
        wrapper.eq(CommentDO::getDeleted, Boolean.FALSE);
        wrapper.isNull(CommentDO::getParentId);
        wrapper.orderByDesc(CommentDO::getCreatedAt);
        wrapper.last("LIMIT " + limit + " OFFSET " + offset);
        return mapper.selectList(wrapper).stream().map(CommentDOAssembler::toDomain).toList();
    }

    @Override
    public long countTopLevelByTarget(String targetType, String targetId) {
        LambdaQueryWrapper<CommentDO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(CommentDO::getTargetType, targetType);
        wrapper.eq(CommentDO::getTargetId, targetId);
        wrapper.eq(CommentDO::getDeleted, Boolean.FALSE);
        wrapper.isNull(CommentDO::getParentId);
        return mapper.selectCount(wrapper);
    }

    @Override
    public List<CommentDomainAggregate> findChildrenByParentId(String parentId) {
        LambdaQueryWrapper<CommentDO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(CommentDO::getParentId, parentId);
        wrapper.eq(CommentDO::getDeleted, Boolean.FALSE);
        wrapper.orderByAsc(CommentDO::getCreatedAt);
        return mapper.selectList(wrapper).stream().map(CommentDOAssembler::toDomain).toList();
    }

    @Override
    @Transactional
    public void deleteById(String id) {
        findById(id).ifPresent(comment -> {
            comment.markDeleted(tokenContextProvider.getUserId().orElse(null));
            CommentDO dataObject = new CommentDO();
            dataObject.setId(comment.getId());
            dataObject.setDeletedBy(comment.getDeletedBy());
            dataObject.setDeletedAt(comment.getDeletedAt());
            dataObject.setUpdatedAt(LocalDateTime.now());
            softDeleteById(dataObject);
        });
    }

    @Override
    protected void beforeCreate(CommentDO current, LocalDateTime now) {
        String operatorId = tokenContextProvider.getUserId().orElse(null);
        current.setCreatedBy(operatorId);
        current.setUpdatedBy(operatorId);
    }

    @Override
    protected void beforeUpdate(CommentDO existed, CommentDO current, LocalDateTime now) {
        current.setCreatedBy(existed.getCreatedBy());
        current.setUpdatedBy(tokenContextProvider.getUserId().orElse(null));
        current.setDeletedBy(existed.getDeletedBy());
        current.setDeletedAt(existed.getDeletedAt());
    }

}
