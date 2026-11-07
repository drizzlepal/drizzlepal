package com.drizzlepal.domains.resume.infrastructure.persistence.repository;

import com.drizzlepal.domains.common.infrastructure.persistence.repository.InfrastructureRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Repository;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.drizzlepal.commons.security.TokenContextProvider;
import com.drizzlepal.domains.common.infrastructure.persistence.repository.BaseMybatisPlusRepository;
import com.drizzlepal.domains.resume.domain.model.aggregate.ProjectExperienceDomainAggregate;
import com.drizzlepal.domains.resume.domain.model.valueobject.ProjectExperienceIdDomainValueObj;
import com.drizzlepal.domains.resume.domain.repository.ProjectExperienceRepositoryDomainRepository;
import com.drizzlepal.domains.resume.infrastructure.assembler.ProjectExperienceInfraAssembler;
import com.drizzlepal.domains.resume.infrastructure.persistence.dataobject.ProjectExperienceInfraDataObj;
import com.drizzlepal.domains.resume.infrastructure.persistence.mapper.ProjectExperienceInfraMapper;

/** 项目经历仓储实现：项目经历 CRUD 与属主查询。 */
@Repository
public class ProjectExperienceInfraRepository
        extends BaseMybatisPlusRepository<ProjectExperienceInfraMapper, ProjectExperienceInfraDataObj>
        implements ProjectExperienceRepositoryDomainRepository, InfrastructureRepository {

    /**
     * 项目经历装配器。
     */
    private final ProjectExperienceInfraAssembler projectAssembler;

    /**
     * 令牌上下文提供者。
     */
    private final TokenContextProvider tokenContextProvider;

    /**
     * 构造项目经历仓储实现。
     *
     * @param projectExperienceMapper 项目经历 Mapper
     * @param projectAssembler        项目经历装配器
     * @param tokenContextProvider    令牌上下文提供者
     */
    public ProjectExperienceInfraRepository(ProjectExperienceInfraMapper projectExperienceMapper,
            ProjectExperienceInfraAssembler projectAssembler, TokenContextProvider tokenContextProvider) {
        super(projectExperienceMapper);
        this.projectAssembler = projectAssembler;
        this.tokenContextProvider = tokenContextProvider;
    }

    @Override
    public ProjectExperienceDomainAggregate save(ProjectExperienceDomainAggregate project) {
        ProjectExperienceInfraDataObj dataObject = projectAssembler.toDataObject(project);
        saveOrUpdate(dataObject);
        project.setCreatedAt(dataObject.getCreatedAt());
        project.setUpdatedAt(dataObject.getUpdatedAt());
        project.setCreatedBy(dataObject.getCreatedBy());
        project.setUpdatedBy(dataObject.getUpdatedBy());
        return project;
    }

    @Override
    public Optional<ProjectExperienceDomainAggregate> findById(ProjectExperienceIdDomainValueObj id) {
        return findActiveById(id.getValue()).map(projectAssembler::toDomain);
    }

    @Override
    public List<ProjectExperienceDomainAggregate> findByIds(List<ProjectExperienceIdDomainValueObj> ids) {
        if (ids.isEmpty()) {
            return List.of();
        }
        QueryWrapper<ProjectExperienceInfraDataObj> wrapper = new QueryWrapper<>();
        wrapper.in("id", ids.stream().map(ProjectExperienceIdDomainValueObj::getValue).toList());
        wrapper.eq("deleted", Boolean.FALSE);
        wrapper.orderByDesc("updated_at");
        return mapper.selectList(wrapper).stream().map(projectAssembler::toDomain).toList();
    }

    @Override
    public List<ProjectExperienceDomainAggregate> findByOwner(String ownerId) {
        QueryWrapper<ProjectExperienceInfraDataObj> wrapper = new QueryWrapper<>();
        wrapper.eq("deleted", Boolean.FALSE);
        wrapper.eq("owner_id", ownerId);
        wrapper.orderByDesc("updated_at");
        return mapper.selectList(wrapper).stream().map(projectAssembler::toDomain).toList();
    }

    @Override
    public void deleteById(ProjectExperienceIdDomainValueObj id) {
        findById(id).ifPresent(project -> {
            project.markDeleted(tokenContextProvider.getUserId().orElseGet(() -> null));
            ProjectExperienceInfraDataObj dataObject = new ProjectExperienceInfraDataObj();
            dataObject.setId(project.getId().getValue());
            dataObject.setDeletedBy(project.getDeletedBy());
            dataObject.setDeletedAt(project.getDeletedAt());
            softDeleteById(dataObject);
        });
    }

    @Override
    protected void beforeCreate(ProjectExperienceInfraDataObj current, LocalDateTime now) {
        String operatorId = tokenContextProvider.getUserId().orElseGet(() -> null);
        current.setCreatedBy(operatorId);
        current.setUpdatedBy(operatorId);
    }

    @Override
    protected void beforeUpdate(ProjectExperienceInfraDataObj existed, ProjectExperienceInfraDataObj current,
            LocalDateTime now) {
        current.setCreatedBy(existed.getCreatedBy());
        current.setUpdatedBy(tokenContextProvider.getUserId().orElseGet(() -> null));
        current.setDeletedBy(existed.getDeletedBy());
        current.setDeletedAt(existed.getDeletedAt());
    }

}
