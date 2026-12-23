package com.drizzlepal.domains.resume.infrastructure.persistence.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.drizzlepal.commons.utils.CollectionUtils;
import com.drizzlepal.domains.resume.domain.model.valueobject.ResumeAttachmentDomainValueObj;
import com.drizzlepal.domains.resume.domain.repository.ResumeAttachmentRepositoryDomainRepository;
import com.drizzlepal.domains.resume.infrastructure.assembler.ResumeAttachmentInfraAssembler;
import com.drizzlepal.domains.resume.infrastructure.persistence.dataobject.ResumeAttachmentInfraDataObj;
import com.drizzlepal.domains.resume.infrastructure.persistence.mapper.ResumeAttachmentInfraMapper;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.common.domain.repository.Pageable;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import com.baomidou.mybatisplus.core.metadata.IPage;

@Repository
public class ResumeAttachmentInfraRepository implements ResumeAttachmentRepositoryDomainRepository {

    private final ResumeAttachmentInfraMapper attachmentMapper;
    private final ResumeAttachmentInfraAssembler assembler;

    public ResumeAttachmentInfraRepository(ResumeAttachmentInfraMapper attachmentMapper,
            ResumeAttachmentInfraAssembler assembler) {
        this.attachmentMapper = attachmentMapper;
        this.assembler = assembler;
    }

    @Override
    public ResumeAttachmentDomainValueObj save(ResumeAttachmentDomainValueObj attachment) {
        ResumeAttachmentInfraDataObj dataObj = assembler.toDataObj(attachment);
        if (attachment.getId() == null) {
            attachmentMapper.insert(dataObj);
        } else {
            attachmentMapper.updateById(dataObj);
        }
        return assembler.toDomain(dataObj);
    }

    @Override
    public Optional<ResumeAttachmentDomainValueObj> findById(String id) {
        return Optional.ofNullable(attachmentMapper.selectById(id))
                .map(assembler::toDomain);
    }

    @Override
    public List<ResumeAttachmentDomainValueObj> findByResumeId(String resumeId) {
        return attachmentMapper.selectByResumeId(resumeId).stream()
                .map(assembler::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public List<ResumeAttachmentDomainValueObj> findByResumeIdAndMimeTypes(String resumeId, Set<String> mimeTypes) {
        return attachmentMapper.selectByResumeIdAndMimeTypes(resumeId, mimeTypes).stream()
                .map(assembler::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public List<ResumeAttachmentDomainValueObj> findByPdfAttachmentId(String pdfAttachmentId) {
        return attachmentMapper.selectByPdfAttachmentId(pdfAttachmentId).stream()
                .map(assembler::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public void updateArchivedStatus(String id, Boolean archived, LocalDateTime archivedAt, LocalDateTime purgeAt) {
        attachmentMapper.updateArchivedStatus(id, archived, archivedAt, purgeAt);
    }

    @Override
    public void updatePdfAttachmentId(String id, String pdfAttachmentId) {
        attachmentMapper.updatePdfAttachmentId(id, pdfAttachmentId);
    }

    @Override
    public void deleteById(String id) {
        attachmentMapper.deleteById(id);
    }

    @Override
    public PageResult<ResumeAttachmentDomainValueObj> findPage(int page, int size, String keyword, String kind,
            Boolean archived, Set<String> resumeIds, Pageable pageable) {
        int offset = pageable.getOffset();
        String keywordLike = keyword == null ? null : "%" + keyword + "%";
        List<ResumeAttachmentInfraDataObj> records = attachmentMapper.selectPage(offset, size, keyword, keywordLike, kind,
                archived, resumeIds);
        long total = attachmentMapper.countPage(keyword, keyword == null ? null : "%" + keyword + "%", kind,
                archived, resumeIds);
        List<ResumeAttachmentDomainValueObj> recordsDomain = records.stream()
                .map(assembler::toDomain)
                .collect(Collectors.toList());
        return new PageResult<>(recordsDomain, total, pageable.getPage(), pageable.getSize());
    }

}