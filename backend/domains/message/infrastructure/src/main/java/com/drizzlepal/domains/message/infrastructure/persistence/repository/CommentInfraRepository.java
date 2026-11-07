package com.drizzlepal.domains.message.infrastructure.persistence.repository;

import com.drizzlepal.domains.common.infrastructure.persistence.repository.InfrastructureRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.drizzlepal.commons.security.TokenContextProvider;
import com.drizzlepal.domains.message.domain.model.aggregate.CommentDomainAggregate;
import com.drizzlepal.domains.message.domain.repository.CommentRepositoryDomainRepository;
import com.drizzlepal.domains.message.infrastructure.assembler.CommentInfraAssembler;
import com.drizzlepal.domains.message.infrastructure.persistence.dataobject.CommentInfraDataObj;
import com.drizzlepal.domains.message.infrastructure.persistence.mapper.CommentInfraMapper;
import com.drizzlepal.domains.common.infrastructure.persistence.repository.BaseMybatisPlusRepository;

/** 评论仓储实现。 */
@Repository
public class CommentInfraRepository extends BaseMybatisPlusRepository<CommentInfraMapper, CommentInfraDataObj>
        implements CommentRepositoryDomainRepository, InfrastructureRepository {

    /** 评论 DO 装配器。 */
    private final CommentInfraAssembler commentDOAssembler;

    /** 令牌上下文提供者。 */
    private final TokenContextProvider tokenContextProvider;

    /**
     * 构造评论仓储实现。
     *
     * @param commentMapper        评论 Mapper
     * @param commentDOAssembler   评论 DO 装配器
     * @param tokenContextProvider 令牌上下文提供者
     */
    public CommentInfraRepository(CommentInfraMapper commentMapper, CommentInfraAssembler commentDOAssembler,
            TokenContextProvider tokenContextProvider) {
        super(commentMapper);
        this.commentDOAssembler = commentDOAssembler;
        this.tokenContextProvider = tokenContextProvider;
    }

    @Override
    @Transactional
    public CommentDomainAggregate save(CommentDomainAggregate comment) {
        CommentInfraDataObj dataObject = commentDOAssembler.toDataObject(comment);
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
        return findActiveById(id).map(dataObject -> CommentInfraAssembler.toDomain(dataObject));
    }

    @Override
    public List<CommentDomainAggregate> findByTarget(String targetType, String targetId, int offset, int limit) {
        LambdaQueryWrapper<CommentInfraDataObj> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(CommentInfraDataObj::getTargetType, targetType);
        wrapper.eq(CommentInfraDataObj::getTargetId, targetId);
        wrapper.eq(CommentInfraDataObj::getDeleted, Boolean.FALSE);
        wrapper.orderByDesc(CommentInfraDataObj::getCreatedAt);
        wrapper.last("LIMIT " + limit + " OFFSET " + offset);
        return mapper.selectList(wrapper).stream().map(CommentInfraAssembler::toDomain).toList();
    }

    @Override
    public long countByTarget(String targetType, String targetId) {
        LambdaQueryWrapper<CommentInfraDataObj> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(CommentInfraDataObj::getTargetType, targetType);
        wrapper.eq(CommentInfraDataObj::getTargetId, targetId);
        wrapper.eq(CommentInfraDataObj::getDeleted, Boolean.FALSE);
        return mapper.selectCount(wrapper);
    }

    @Override
    public List<CommentDomainAggregate> findTopLevelByTarget(String targetType, String targetId, int offset,
            int limit) {
        LambdaQueryWrapper<CommentInfraDataObj> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(CommentInfraDataObj::getTargetType, targetType);
        wrapper.eq(CommentInfraDataObj::getTargetId, targetId);
        wrapper.eq(CommentInfraDataObj::getDeleted, Boolean.FALSE);
        wrapper.isNull(CommentInfraDataObj::getParentId);
        wrapper.orderByDesc(CommentInfraDataObj::getCreatedAt);
        wrapper.last("LIMIT " + limit + " OFFSET " + offset);
        return mapper.selectList(wrapper).stream().map(CommentInfraAssembler::toDomain).toList();
    }

    @Override
    public long countTopLevelByTarget(String targetType, String targetId) {
        LambdaQueryWrapper<CommentInfraDataObj> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(CommentInfraDataObj::getTargetType, targetType);
        wrapper.eq(CommentInfraDataObj::getTargetId, targetId);
        wrapper.eq(CommentInfraDataObj::getDeleted, Boolean.FALSE);
        wrapper.isNull(CommentInfraDataObj::getParentId);
        return mapper.selectCount(wrapper);
    }

    @Override
    public List<CommentDomainAggregate> findChildrenByParentId(String parentId) {
        LambdaQueryWrapper<CommentInfraDataObj> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(CommentInfraDataObj::getParentId, parentId);
        wrapper.eq(CommentInfraDataObj::getDeleted, Boolean.FALSE);
        wrapper.orderByAsc(CommentInfraDataObj::getCreatedAt);
        return mapper.selectList(wrapper).stream().map(CommentInfraAssembler::toDomain).toList();
    }

    @Override
    @Transactional
    public void deleteById(String id) {
        findById(id).ifPresent(comment -> {
            comment.markDeleted(tokenContextProvider.getUserId().orElseGet(() -> null));
            CommentInfraDataObj dataObject = new CommentInfraDataObj();
            dataObject.setId(comment.getId());
            dataObject.setDeletedBy(comment.getDeletedBy());
            dataObject.setDeletedAt(comment.getDeletedAt());
            dataObject.setUpdatedAt(LocalDateTime.now());
            softDeleteById(dataObject);
        });
    }

    @Override
    protected void beforeCreate(CommentInfraDataObj current, LocalDateTime now) {
        String operatorId = tokenContextProvider.getUserId().orElseGet(() -> null);
        current.setCreatedBy(operatorId);
        current.setUpdatedBy(operatorId);
    }

    @Override
    protected void beforeUpdate(CommentInfraDataObj existed, CommentInfraDataObj current, LocalDateTime now) {
        current.setCreatedBy(existed.getCreatedBy());
        current.setUpdatedBy(tokenContextProvider.getUserId().orElseGet(() -> null));
        current.setDeletedBy(existed.getDeletedBy());
        current.setDeletedAt(existed.getDeletedAt());
    }

}
