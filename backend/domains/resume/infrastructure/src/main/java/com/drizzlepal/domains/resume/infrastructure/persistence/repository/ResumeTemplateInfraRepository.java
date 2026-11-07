package com.drizzlepal.domains.resume.infrastructure.persistence.repository;

import com.drizzlepal.domains.common.infrastructure.persistence.repository.InfrastructureRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Repository;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.drizzlepal.commons.security.TokenContextProvider;
import com.drizzlepal.domains.common.infrastructure.persistence.repository.BaseMybatisPlusRepository;
import com.drizzlepal.domains.resume.domain.model.aggregate.ResumeTemplateDomainAggregate;
import com.drizzlepal.domains.resume.domain.model.valueobject.ResumeTemplateIdDomainValueObj;
import com.drizzlepal.domains.resume.domain.repository.ResumeTemplateRepositoryDomainRepository;
import com.drizzlepal.domains.resume.infrastructure.assembler.ResumeTemplateInfraAssembler;
import com.drizzlepal.domains.resume.infrastructure.persistence.dataobject.ResumeTemplateInfraDataObj;
import com.drizzlepal.domains.resume.infrastructure.persistence.mapper.ResumeTemplateInfraMapper;

/** 简历模板仓储实现：模板 CRUD 与「内置 + 自定义」查询。 */
@Repository
public class ResumeTemplateInfraRepository
        extends BaseMybatisPlusRepository<ResumeTemplateInfraMapper, ResumeTemplateInfraDataObj>
        implements ResumeTemplateRepositoryDomainRepository, InfrastructureRepository {

    /**
     * 模板装配器。
     */
    private final ResumeTemplateInfraAssembler templateAssembler;

    /**
     * 令牌上下文提供者。
     */
    private final TokenContextProvider tokenContextProvider;

    /**
     * 构造简历模板仓储实现。
     *
     * @param resumeTemplateMapper 模板 Mapper
     * @param templateAssembler    模板装配器
     * @param tokenContextProvider 令牌上下文提供者
     */
    public ResumeTemplateInfraRepository(ResumeTemplateInfraMapper resumeTemplateMapper,
            ResumeTemplateInfraAssembler templateAssembler, TokenContextProvider tokenContextProvider) {
        super(resumeTemplateMapper);
        this.templateAssembler = templateAssembler;
        this.tokenContextProvider = tokenContextProvider;
    }

    @Override
    public ResumeTemplateDomainAggregate save(ResumeTemplateDomainAggregate template) {
        ResumeTemplateInfraDataObj dataObject = templateAssembler.toDataObject(template);
        saveOrUpdate(dataObject);
        template.setCreatedAt(dataObject.getCreatedAt());
        template.setUpdatedAt(dataObject.getUpdatedAt());
        template.setCreatedBy(dataObject.getCreatedBy());
        template.setUpdatedBy(dataObject.getUpdatedBy());
        return template;
    }

    @Override
    public Optional<ResumeTemplateDomainAggregate> findById(ResumeTemplateIdDomainValueObj id) {
        return findActiveById(id.getValue()).map(templateAssembler::toDomain);
    }

    @Override
    public List<ResumeTemplateDomainAggregate> findByIds(List<ResumeTemplateIdDomainValueObj> ids) {
        if (ids.isEmpty()) {
            return List.of();
        }
        QueryWrapper<ResumeTemplateInfraDataObj> wrapper = new QueryWrapper<>();
        wrapper.in("id", ids.stream().map(ResumeTemplateIdDomainValueObj::getValue).toList());
        wrapper.eq("deleted", Boolean.FALSE);
        return mapper.selectList(wrapper).stream().map(templateAssembler::toDomain).toList();
    }

    @Override
    public List<ResumeTemplateDomainAggregate> findAll(String ownerId) {
        QueryWrapper<ResumeTemplateInfraDataObj> wrapper = new QueryWrapper<>();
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
    public void deleteById(ResumeTemplateIdDomainValueObj id) {
        findById(id).ifPresent(template -> {
            template.markDeleted(tokenContextProvider.getUserId().orElseGet(() -> null));
            ResumeTemplateInfraDataObj dataObject = new ResumeTemplateInfraDataObj();
            dataObject.setId(template.getId().getValue());
            dataObject.setDeletedBy(template.getDeletedBy());
            dataObject.setDeletedAt(template.getDeletedAt());
            softDeleteById(dataObject);
        });
    }

    @Override
    protected void beforeCreate(ResumeTemplateInfraDataObj current, LocalDateTime now) {
        String operatorId = tokenContextProvider.getUserId().orElseGet(() -> null);
        current.setCreatedBy(operatorId);
        current.setUpdatedBy(operatorId);
    }

    @Override
    protected void beforeUpdate(ResumeTemplateInfraDataObj existed, ResumeTemplateInfraDataObj current,
            LocalDateTime now) {
        current.setCreatedBy(existed.getCreatedBy());
        current.setUpdatedBy(tokenContextProvider.getUserId().orElseGet(() -> null));
        current.setDeletedBy(existed.getDeletedBy());
        current.setDeletedAt(existed.getDeletedAt());
    }

}
