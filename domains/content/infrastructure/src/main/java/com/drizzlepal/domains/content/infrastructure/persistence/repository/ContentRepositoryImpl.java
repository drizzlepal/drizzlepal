package com.drizzlepal.domains.content.infrastructure.persistence.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Repository;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.drizzlepal.commons.security.TokenContextProvider;
import com.drizzlepal.domains.common.infrastructure.persistence.repository.BaseMybatisPlusRepository;
import com.drizzlepal.domains.content.domain.model.aggregate.Content;
import com.drizzlepal.domains.content.domain.model.valueobject.ContentId;
import com.drizzlepal.domains.content.domain.repository.ContentRepository;
import com.drizzlepal.domains.content.infrastructure.persistence.assembler.ContentAssembler;
import com.drizzlepal.domains.content.infrastructure.persistence.dataobject.ContentDO;
import com.drizzlepal.domains.content.infrastructure.persistence.dataobject.ContentTagRelationDO;
import com.drizzlepal.domains.content.infrastructure.persistence.mapper.ContentMapper;
import com.drizzlepal.domains.content.infrastructure.persistence.mapper.ContentTagMapper;

@Repository
public class ContentRepositoryImpl extends BaseMybatisPlusRepository<ContentMapper, ContentDO>
        implements
            ContentRepository {

    private final ContentAssembler contentAssembler;

    private final ContentTagMapper contentTagMapper;

    private final TokenContextProvider tokenContextProvider;

    /**
     * 构造 ContentRepositoryImpl。
     *
     * @param contentMapper
     *        内容 Mapper
     * @param contentAssembler
     *        内容装配器
     * @param contentTagMapper
     *        内容标签关联 Mapper
     * @param tokenContextProvider
     *        令牌上下文提供者
     */
    public ContentRepositoryImpl(ContentMapper contentMapper, ContentAssembler contentAssembler,
            ContentTagMapper contentTagMapper, TokenContextProvider tokenContextProvider) {
        super(contentMapper);
        this.contentAssembler = contentAssembler;
        this.contentTagMapper = contentTagMapper;
        this.tokenContextProvider = tokenContextProvider;
    }

    @Override
    public Content save(Content content) {
        ContentDO contentDO = contentAssembler.toDataObject(content);
        saveOrUpdate(contentDO);
        replaceTags(content.getId().getValue(), content.getTagIds());
        content.setCreatedAt(contentDO.getCreatedAt());
        content.setUpdatedAt(contentDO.getUpdatedAt());
        content.setCreatedBy(contentDO.getCreatedBy());
        content.setUpdatedBy(contentDO.getUpdatedBy());
        return content;
    }

    @Override
    public Optional<Content> findById(ContentId id) {
        return findActiveById(id.getValue()).map(dataObject -> contentAssembler.toDomain(dataObject,
                contentTagMapper.selectTagIdsByContentId(dataObject.getId())));
    }

    @Override
    public void deleteById(ContentId id) {
        findById(id).ifPresent(content -> {
            content.markDeleted(tokenContextProvider.getUserId().orElse(null));
            ContentDO dataObject = new ContentDO();
            dataObject.setId(content.getId().getValue());
            dataObject.setDeletedBy(content.getDeletedBy());
            dataObject.setDeletedAt(content.getDeletedAt());
            softDeleteById(dataObject);
        });
    }

    /** 内容所属：按属主与关键字查询活跃记录。 */
    public List<Content> findByOwnerAndKeyword(String ownerId, String keyword) {
        QueryWrapper<ContentDO> wrapper = new QueryWrapper<>();
        wrapper.eq("owner_id", ownerId);
        wrapper.eq("deleted", Boolean.FALSE);
        if (keyword != null && !keyword.isBlank()) {
            wrapper.and(w -> w.like("title", keyword).or().like("summary", keyword));
        }
        wrapper.orderByDesc("updated_at");
        return mapper.selectList(wrapper).stream().map(dataObject -> contentAssembler.toDomain(dataObject,
                contentTagMapper.selectTagIdsByContentId(dataObject.getId()))).toList();
    }

    private void replaceTags(String contentId, List<String> tagIds) {
        contentTagMapper.deleteByContentId(contentId);
        LocalDateTime now = LocalDateTime.now();
        for (String tagId : tagIds) {
            ContentTagRelationDO relation = new ContentTagRelationDO();
            relation.setContentId(contentId);
            relation.setTagId(tagId);
            relation.setCreatedAt(now);
            contentTagMapper.insert(relation);
        }
    }

    @Override
    protected void beforeCreate(ContentDO current, LocalDateTime now) {
        String operatorId = tokenContextProvider.getUserId().orElse(null);
        current.setCreatedBy(operatorId);
        current.setUpdatedBy(operatorId);
    }

    @Override
    protected void beforeUpdate(ContentDO existed, ContentDO current, LocalDateTime now) {
        current.setCreatedBy(existed.getCreatedBy());
        current.setUpdatedBy(tokenContextProvider.getUserId().orElse(null));
        current.setDeletedBy(existed.getDeletedBy());
        current.setDeletedAt(existed.getDeletedAt());
    }

}
