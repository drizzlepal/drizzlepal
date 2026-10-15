package com.drizzlepal.domains.resume.infrastructure.persistence.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Repository;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.drizzlepal.commons.security.TokenContextProvider;
import com.drizzlepal.domains.common.infrastructure.persistence.repository.BaseMybatisPlusRepository;
import com.drizzlepal.domains.resume.domain.model.aggregate.ResumeTemplate;
import com.drizzlepal.domains.resume.domain.model.valueobject.ResumeTemplateId;
import com.drizzlepal.domains.resume.domain.repository.ResumeTemplateRepository;
import com.drizzlepal.domains.resume.infrastructure.persistence.assembler.ResumeTemplateAssembler;
import com.drizzlepal.domains.resume.infrastructure.persistence.dataobject.ResumeTemplateDO;
import com.drizzlepal.domains.resume.infrastructure.persistence.mapper.ResumeTemplateMapper;

/** 简历模板仓储实现：模板 CRUD 与「内置 + 自定义」查询。 */
@Repository
public class ResumeTemplateRepositoryImpl extends BaseMybatisPlusRepository<ResumeTemplateMapper, ResumeTemplateDO>
        implements
            ResumeTemplateRepository {

    private final ResumeTemplateAssembler templateAssembler;

    private final TokenContextProvider tokenContextProvider;

    /**
     * 构造简历模板仓储实现。
     *
     * @param resumeTemplateMapper
     *        模板 Mapper
     * @param templateAssembler
     *        模板装配器
     * @param tokenContextProvider
     *        令牌上下文提供者
     */
    public ResumeTemplateRepositoryImpl(ResumeTemplateMapper resumeTemplateMapper,
            ResumeTemplateAssembler templateAssembler, TokenContextProvider tokenContextProvider) {
        super(resumeTemplateMapper);
        this.templateAssembler = templateAssembler;
        this.tokenContextProvider = tokenContextProvider;
    }

    @Override
    public ResumeTemplate save(ResumeTemplate template) {
        ResumeTemplateDO dataObject = templateAssembler.toDataObject(template);
        saveOrUpdate(dataObject);
        template.setCreatedAt(dataObject.getCreatedAt());
        template.setUpdatedAt(dataObject.getUpdatedAt());
        template.setCreatedBy(dataObject.getCreatedBy());
        template.setUpdatedBy(dataObject.getUpdatedBy());
        return template;
    }

    @Override
    public Optional<ResumeTemplate> findById(ResumeTemplateId id) {
        return findActiveById(id.getValue()).map(templateAssembler::toDomain);
    }

    @Override
    public List<ResumeTemplate> findByIds(List<ResumeTemplateId> ids) {
        if (ids.isEmpty()) {
            return List.of();
        }
        QueryWrapper<ResumeTemplateDO> wrapper = new QueryWrapper<>();
        wrapper.in("id", ids.stream().map(ResumeTemplateId::getValue).toList());
        wrapper.eq("deleted", Boolean.FALSE);
        return mapper.selectList(wrapper).stream().map(templateAssembler::toDomain).toList();
    }

    @Override
    public List<ResumeTemplate> findAll(String ownerId) {
        QueryWrapper<ResumeTemplateDO> wrapper = new QueryWrapper<>();
        wrapper.eq("deleted", Boolean.FALSE);
        if (ownerId == null || ownerId.isBlank()) {
            wrapper.eq("builtin", Boolean.TRUE);
        } else {
            wrapper.and(w -> w.eq("builtin", Boolean.TRUE).or().eq("owner_id", ownerId));
        }
        wrapper.orderByDesc("builtin");
        wrapper.orderByAsc("created_at");
        return mapper.selectList(wrapper).stream().map(templateAssembler::toDomain).toList();
    }

    @Override
    public void deleteById(ResumeTemplateId id) {
        findById(id).ifPresent(template -> {
            template.markDeleted(tokenContextProvider.getUserId().orElse(null));
            ResumeTemplateDO dataObject = new ResumeTemplateDO();
            dataObject.setId(template.getId().getValue());
            dataObject.setDeletedBy(template.getDeletedBy());
            dataObject.setDeletedAt(template.getDeletedAt());
            softDeleteById(dataObject);
        });
    }

    @Override
    protected void beforeCreate(ResumeTemplateDO current, LocalDateTime now) {
        String operatorId = tokenContextProvider.getUserId().orElse(null);
        current.setCreatedBy(operatorId);
        current.setUpdatedBy(operatorId);
    }

    @Override
    protected void beforeUpdate(ResumeTemplateDO existed, ResumeTemplateDO current, LocalDateTime now) {
        current.setCreatedBy(existed.getCreatedBy());
        current.setUpdatedBy(tokenContextProvider.getUserId().orElse(null));
        current.setDeletedBy(existed.getDeletedBy());
        current.setDeletedAt(existed.getDeletedAt());
    }

}
