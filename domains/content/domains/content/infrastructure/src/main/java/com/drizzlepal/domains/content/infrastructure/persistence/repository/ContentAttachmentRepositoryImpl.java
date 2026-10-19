package com.drizzlepal.domains.content.infrastructure.persistence.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Repository;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.drizzlepal.domains.content.domain.model.valueobject.ContentAttachment;
import com.drizzlepal.domains.content.domain.repository.ContentAttachmentRepository;
import com.drizzlepal.domains.content.infrastructure.persistence.assembler.ContentAttachmentAssembler;
import com.drizzlepal.domains.content.infrastructure.persistence.dataobject.ContentAttachmentDO;
import com.drizzlepal.domains.content.infrastructure.persistence.mapper.ContentAttachmentMapper;
import com.drizzlepal.domains.common.infrastructure.persistence.repository.BaseMybatisPlusRepository;

@Repository
public class ContentAttachmentRepositoryImpl
        extends
            BaseMybatisPlusRepository<ContentAttachmentMapper, ContentAttachmentDO>
        implements
            ContentAttachmentRepository {

    private final ContentAttachmentMapper contentAttachmentMapper;

    private final ContentAttachmentAssembler contentAttachmentAssembler;

    /**
     * 构造 ContentAttachmentRepositoryImpl。
     *
     * @param contentAttachmentMapper
     *        内容附件 Mapper
     * @param contentAttachmentAssembler
     *        内容附件装配器
     */
    public ContentAttachmentRepositoryImpl(ContentAttachmentMapper contentAttachmentMapper,
            ContentAttachmentAssembler contentAttachmentAssembler) {
        super(contentAttachmentMapper);

        this.contentAttachmentMapper = contentAttachmentMapper;
        this.contentAttachmentAssembler = contentAttachmentAssembler;
    }

    @Override
    public ContentAttachment save(ContentAttachment attachment) {
        contentAttachmentMapper.insert(contentAttachmentAssembler.toDataObject(attachment));
        return attachment;
    }

    @Override
    public Optional<ContentAttachment> findById(String id) {
        return Optional.ofNullable(contentAttachmentMapper.selectById(id)).map(contentAttachmentAssembler::toDomain);
    }

    @Override
    public List<ContentAttachment> findByContentId(String contentId) {
        QueryWrapper<ContentAttachmentDO> wrapper = new QueryWrapper<>();
        wrapper.eq("content_id", contentId);
        wrapper.orderByAsc("created_at");
        return contentAttachmentMapper.selectList(wrapper).stream().map(contentAttachmentAssembler::toDomain).toList();
    }

    @Override
    public void deleteById(String id) {
        contentAttachmentMapper.deleteById(id);
    }

    @Override
    public void archiveById(String id, LocalDateTime archivedAt, LocalDateTime purgeAt) {
        ContentAttachmentDO dataObject = contentAttachmentMapper.selectById(id);
        if (dataObject == null) {
            return;
        }
        dataObject.setArchived(true);
        dataObject.setArchivedAt(archivedAt);
        dataObject.setPurgeAt(purgeAt);
        contentAttachmentMapper.updateById(dataObject);
    }

    @Override
    public void restoreById(String id) {
        ContentAttachmentDO dataObject = contentAttachmentMapper.selectById(id);
        if (dataObject == null) {
            return;
        }
        dataObject.setArchived(false);
        dataObject.setArchivedAt(null);
        dataObject.setPurgeAt(null);
        contentAttachmentMapper.updateById(dataObject);
    }

    @Override
    public List<ContentAttachment> findArchived() {
        QueryWrapper<ContentAttachmentDO> wrapper = new QueryWrapper<>();
        wrapper.eq("archived", true);
        wrapper.orderByAsc("archived_at");
        return contentAttachmentMapper.selectList(wrapper).stream().map(contentAttachmentAssembler::toDomain).toList();
    }

    @Override
    public List<ContentAttachment> findPurgeDue(LocalDateTime before) {
        QueryWrapper<ContentAttachmentDO> wrapper = new QueryWrapper<>();
        wrapper.eq("archived", true);
        wrapper.le("purge_at", before);
        wrapper.orderByAsc("purge_at");
        return contentAttachmentMapper.selectList(wrapper).stream().map(contentAttachmentAssembler::toDomain).toList();
    }

    @Override
    public List<ContentAttachment> findAll() {
        QueryWrapper<ContentAttachmentDO> wrapper = new QueryWrapper<>();
        wrapper.orderByDesc("created_at");
        return contentAttachmentMapper.selectList(wrapper).stream().map(contentAttachmentAssembler::toDomain).toList();
    }

}
