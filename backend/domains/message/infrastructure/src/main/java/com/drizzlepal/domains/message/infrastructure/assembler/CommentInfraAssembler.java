package com.drizzlepal.domains.message.infrastructure.assembler;

import org.springframework.stereotype.Component;

import com.drizzlepal.domains.common.infrastructure.assembler.InfrastructureAssembler;
import com.drizzlepal.domains.message.domain.model.aggregate.CommentDomainAggregate;
import com.drizzlepal.domains.message.infrastructure.persistence.dataobject.CommentInfraDataObj;

/** 评论 DO 与领域模型之间的装配器。 */
@Component
public final class CommentInfraAssembler implements InfrastructureAssembler {

    /**
     * 构造评论 DO 装配器。
     */
    public CommentInfraAssembler() {}

    /**
     * 将评论领域模型转换为数据对象。
     *
     * @param comment
     *        评论领域模型
     * @return 评论数据对象
     */
    public static CommentInfraDataObj toDataObject(CommentDomainAggregate comment) {
        CommentInfraDataObj dataObject = new CommentInfraDataObj();
        dataObject.setId(comment.getId());
        dataObject.setTargetType(comment.getTargetType());
        dataObject.setTargetId(comment.getTargetId());
        dataObject.setAuthorId(comment.getAuthorId());
        dataObject.setParentId(comment.getParentId());
        dataObject.setContent(comment.getContent());
        dataObject.setLikeCount(comment.getLikeCount());
        dataObject.setStatus(comment.getStatus());
        return dataObject;
    }

    /**
     * 将评论数据对象转换为领域模型。
     *
     * @param dataObject
     *        评论数据对象
     * @return 评论领域模型
     */
    public static CommentDomainAggregate toDomain(CommentInfraDataObj dataObject) {
        if (dataObject == null) {
            return null;
        }
        CommentDomainAggregate comment = new CommentDomainAggregate(dataObject.getId(), dataObject.getTargetType(),
                dataObject.getTargetId(), dataObject.getAuthorId(), dataObject.getParentId(), dataObject.getContent());
        comment.restoreLikeCount(dataObject.getLikeCount());
        comment.setStatus(dataObject.getStatus());
        comment.setCreatedAt(dataObject.getCreatedAt());
        comment.setUpdatedAt(dataObject.getUpdatedAt());
        comment.setCreatedBy(dataObject.getCreatedBy());
        comment.setUpdatedBy(dataObject.getUpdatedBy());
        comment.setDeleted(Boolean.TRUE.equals(dataObject.getDeleted()));
        comment.setDeletedBy(dataObject.getDeletedBy());
        comment.setDeletedAt(dataObject.getDeletedAt());
        return comment;
    }

}
