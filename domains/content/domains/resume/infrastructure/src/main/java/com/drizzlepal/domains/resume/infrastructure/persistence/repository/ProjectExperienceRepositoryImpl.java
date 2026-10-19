package com.drizzlepal.domains.resume.infrastructure.persistence.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Repository;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.drizzlepal.commons.security.TokenContextProvider;
import com.drizzlepal.domains.common.infrastructure.persistence.repository.BaseMybatisPlusRepository;
import com.drizzlepal.domains.resume.domain.model.aggregate.ProjectExperience;
import com.drizzlepal.domains.resume.domain.model.valueobject.ProjectExperienceId;
import com.drizzlepal.domains.resume.domain.repository.ProjectExperienceRepository;
import com.drizzlepal.domains.resume.infrastructure.persistence.assembler.ProjectExperienceAssembler;
import com.drizzlepal.domains.resume.infrastructure.persistence.dataobject.ProjectExperienceDO;
import com.drizzlepal.domains.resume.infrastructure.persistence.mapper.ProjectExperienceMapper;

/** 项目经历仓储实现：项目经历 CRUD 与属主查询。 */
@Repository
public class ProjectExperienceRepositoryImpl
        extends
            BaseMybatisPlusRepository<ProjectExperienceMapper, ProjectExperienceDO>
        implements
            ProjectExperienceRepository {

    private final ProjectExperienceAssembler projectAssembler;

    private final TokenContextProvider tokenContextProvider;

    /**
     * 构造项目经历仓储实现。
     *
     * @param projectExperienceMapper
     *        项目经历 Mapper
     * @param projectAssembler
     *        项目经历装配器
     * @param tokenContextProvider
     *        令牌上下文提供者
     */
    public ProjectExperienceRepositoryImpl(ProjectExperienceMapper projectExperienceMapper,
            ProjectExperienceAssembler projectAssembler, TokenContextProvider tokenContextProvider) {
        super(projectExperienceMapper);
        this.projectAssembler = projectAssembler;
        this.tokenContextProvider = tokenContextProvider;
    }

    @Override
    public ProjectExperience save(ProjectExperience project) {
        ProjectExperienceDO dataObject = projectAssembler.toDataObject(project);
        saveOrUpdate(dataObject);
        project.setCreatedAt(dataObject.getCreatedAt());
        project.setUpdatedAt(dataObject.getUpdatedAt());
        project.setCreatedBy(dataObject.getCreatedBy());
        project.setUpdatedBy(dataObject.getUpdatedBy());
        return project;
    }

    @Override
    public Optional<ProjectExperience> findById(ProjectExperienceId id) {
        return findActiveById(id.getValue()).map(projectAssembler::toDomain);
    }

    @Override
    public List<ProjectExperience> findByIds(List<ProjectExperienceId> ids) {
        if (ids.isEmpty()) {
            return List.of();
        }
        QueryWrapper<ProjectExperienceDO> wrapper = new QueryWrapper<>();
        wrapper.in("id", ids.stream().map(ProjectExperienceId::getValue).toList());
        wrapper.eq("deleted", Boolean.FALSE);
        wrapper.orderByDesc("updated_at");
        return mapper.selectList(wrapper).stream().map(projectAssembler::toDomain).toList();
    }

    @Override
    public List<ProjectExperience> findByOwner(String ownerId) {
        QueryWrapper<ProjectExperienceDO> wrapper = new QueryWrapper<>();
        wrapper.eq("deleted", Boolean.FALSE);
        wrapper.eq("owner_id", ownerId);
        wrapper.orderByDesc("updated_at");
        return mapper.selectList(wrapper).stream().map(projectAssembler::toDomain).toList();
    }

    @Override
    public void deleteById(ProjectExperienceId id) {
        findById(id).ifPresent(project -> {
            project.markDeleted(tokenContextProvider.getUserId().orElse(null));
            ProjectExperienceDO dataObject = new ProjectExperienceDO();
            dataObject.setId(project.getId().getValue());
            dataObject.setDeletedBy(project.getDeletedBy());
            dataObject.setDeletedAt(project.getDeletedAt());
            softDeleteById(dataObject);
        });
    }

    @Override
    protected void beforeCreate(ProjectExperienceDO current, LocalDateTime now) {
        String operatorId = tokenContextProvider.getUserId().orElse(null);
        current.setCreatedBy(operatorId);
        current.setUpdatedBy(operatorId);
    }

    @Override
    protected void beforeUpdate(ProjectExperienceDO existed, ProjectExperienceDO current, LocalDateTime now) {
        current.setCreatedBy(existed.getCreatedBy());
        current.setUpdatedBy(tokenContextProvider.getUserId().orElse(null));
        current.setDeletedBy(existed.getDeletedBy());
        current.setDeletedAt(existed.getDeletedAt());
    }

}
