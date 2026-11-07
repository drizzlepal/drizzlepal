package com.drizzlepal.domains.content.infrastructure.persistence.repository;

import com.drizzlepal.domains.common.infrastructure.persistence.repository.InfrastructureRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Repository;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.content.domain.model.valueobject.ContentAttachmentDomainValueObj;
import com.drizzlepal.domains.content.domain.repository.ContentAttachmentRepositoryDomainRepository;
import com.drizzlepal.domains.content.infrastructure.assembler.ContentAttachmentInfraAssembler;
import com.drizzlepal.domains.content.infrastructure.persistence.dataobject.ContentAttachmentInfraDataObj;
import com.drizzlepal.domains.content.infrastructure.persistence.mapper.ContentAttachmentInfraMapper;
import com.drizzlepal.domains.common.infrastructure.persistence.repository.BaseMybatisPlusRepository;

@Repository
public class ContentAttachmentInfraRepository
        extends
            BaseMybatisPlusRepository<ContentAttachmentInfraMapper, ContentAttachmentInfraDataObj>
        implements
            ContentAttachmentRepositoryDomainRepository,
            InfrastructureRepository {

    /** 内容附件 Mapper。 */
    private final ContentAttachmentInfraMapper contentAttachmentMapper;

    /** 内容附件装配器。 */
    private final ContentAttachmentInfraAssembler contentAttachmentAssembler;

    /**
     * 构造 ContentAttachmentInfraRepository。
     *
     * @param contentAttachmentMapper
     *        内容附件 Mapper
     * @param contentAttachmentAssembler
     *        内容附件装配器
     */
    public ContentAttachmentInfraRepository(ContentAttachmentInfraMapper contentAttachmentMapper,
            ContentAttachmentInfraAssembler contentAttachmentAssembler) {
        super(contentAttachmentMapper);

        this.contentAttachmentMapper = contentAttachmentMapper;
        this.contentAttachmentAssembler = contentAttachmentAssembler;
    }

    @Override
    public ContentAttachmentDomainValueObj save(ContentAttachmentDomainValueObj attachment) {
        contentAttachmentMapper.insert(contentAttachmentAssembler.toDataObject(attachment));
        return attachment;
    }

    @Override
    public Optional<ContentAttachmentDomainValueObj> findById(String id) {
        return Optional.ofNullable(contentAttachmentMapper.selectById(id)).map(contentAttachmentAssembler::toDomain);
    }

    @Override
    public List<ContentAttachmentDomainValueObj> findByContentId(String contentId) {
        QueryWrapper<ContentAttachmentInfraDataObj> wrapper = new QueryWrapper<>();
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
        ContentAttachmentInfraDataObj dataObject = contentAttachmentMapper.selectById(id);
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
        ContentAttachmentInfraDataObj dataObject = contentAttachmentMapper.selectById(id);
        if (dataObject == null) {
            return;
        }
        dataObject.setArchived(false);
        dataObject.setArchivedAt(null);
        dataObject.setPurgeAt(null);
        contentAttachmentMapper.updateById(dataObject);
    }

    @Override
    public List<ContentAttachmentDomainValueObj> findArchived() {
        QueryWrapper<ContentAttachmentInfraDataObj> wrapper = new QueryWrapper<>();
        wrapper.eq("archived", true);
        wrapper.orderByAsc("archived_at");
        return contentAttachmentMapper.selectList(wrapper).stream().map(contentAttachmentAssembler::toDomain).toList();
    }

    @Override
    public List<ContentAttachmentDomainValueObj> findPurgeDue(LocalDateTime before) {
        QueryWrapper<ContentAttachmentInfraDataObj> wrapper = new QueryWrapper<>();
        wrapper.eq("archived", true);
        wrapper.le("purge_at", before);
        wrapper.orderByAsc("purge_at");
        return contentAttachmentMapper.selectList(wrapper).stream().map(contentAttachmentAssembler::toDomain).toList();
    }

    @Override
    public List<ContentAttachmentDomainValueObj> findAll() {
        QueryWrapper<ContentAttachmentInfraDataObj> wrapper = new QueryWrapper<>();
        wrapper.orderByDesc("created_at");
        return contentAttachmentMapper.selectList(wrapper).stream().map(contentAttachmentAssembler::toDomain).toList();
    }

    @Override
    public PageResult<ContentAttachmentDomainValueObj> findPage(int page, int size, String keyword, String kind,
            Boolean archived, List<String> contentIds, String sortBy, boolean asc) {
        com.baomidou.mybatisplus.extension.plugins.pagination.Page<ContentAttachmentInfraDataObj> mpPage = new com.baomidou.mybatisplus.extension.plugins.pagination.Page<>(
                page, size);
        QueryWrapper<ContentAttachmentInfraDataObj> wrapper = new QueryWrapper<>();
        if (keyword != null && !keyword.isBlank()) {
            wrapper.and(w -> w.like("file_name", keyword));
            if (contentIds != null && !contentIds.isEmpty()) {
                wrapper.or().in("content_id", contentIds);
            }
        } else if (contentIds != null && !contentIds.isEmpty()) {
            wrapper.in("content_id", contentIds);
        }
        if (kind != null && !kind.isBlank()) {
            wrapper.eq("kind", kind);
        }
        if (archived != null) {
            wrapper.eq("archived", archived);
        }
        if (sortBy != null && !sortBy.isBlank()) {
            if ("sizeBytes".equals(sortBy)) {
                wrapper.orderBy(true, asc, "size_bytes");
            } else {
                wrapper.orderBy(true, asc, "created_at");
            }
        } else {
            wrapper.orderByDesc("created_at");
        }
        mpPage = contentAttachmentMapper.selectPage(mpPage, wrapper);
        List<ContentAttachmentDomainValueObj> records = mpPage.getRecords().stream()
                .map(contentAttachmentAssembler::toDomain).toList();
        return new PageResult<>(records, mpPage.getTotal(), page, size);
    }

}
