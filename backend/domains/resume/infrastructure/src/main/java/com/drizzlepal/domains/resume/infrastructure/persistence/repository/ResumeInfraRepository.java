package com.drizzlepal.domains.resume.infrastructure.persistence.repository;

import com.drizzlepal.domains.common.infrastructure.persistence.repository.InfrastructureRepository;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.stereotype.Repository;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.drizzlepal.commons.security.TokenContextProvider;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.common.infrastructure.persistence.repository.BaseMybatisPlusRepository;
import com.drizzlepal.domains.resume.domain.model.aggregate.ResumeDomainAggregate;
import com.drizzlepal.domains.resume.domain.model.valueobject.ResumeIdDomainValueObj;
import com.drizzlepal.domains.resume.domain.repository.ResumeRepositoryDomainRepository;
import com.drizzlepal.domains.resume.infrastructure.assembler.ResumeInfraAssembler;
import com.drizzlepal.domains.resume.infrastructure.persistence.dataobject.ResumeInfraDataObj;
import com.drizzlepal.domains.resume.infrastructure.persistence.dataobject.ResumeProjectRelInfraDataObj;
import com.drizzlepal.domains.resume.infrastructure.persistence.dataobject.ResumeSkillRelInfraDataObj;
import com.drizzlepal.domains.resume.infrastructure.persistence.mapper.ResumeInfraMapper;
import com.drizzlepal.domains.resume.infrastructure.persistence.mapper.ResumeProjectRelInfraMapper;
import com.drizzlepal.domains.resume.infrastructure.persistence.mapper.ResumeSkillRelInfraMapper;

/** 简历仓储实现：主档 CRUD、属主分页与技能/项目关联表读写。 */
@Repository
public class ResumeInfraRepository extends BaseMybatisPlusRepository<ResumeInfraMapper, ResumeInfraDataObj>
        implements ResumeRepositoryDomainRepository, InfrastructureRepository {

    /**
     * 简历装配器。
     */
    private final ResumeInfraAssembler resumeAssembler;

    /**
     * 简历-技能关联 Mapper。
     */
    private final ResumeSkillRelInfraMapper skillRelMapper;

    /**
     * 简历-项目经历关联 Mapper。
     */
    private final ResumeProjectRelInfraMapper projectRelMapper;

    /**
     * 令牌上下文提供者。
     */
    private final TokenContextProvider tokenContextProvider;

    /**
     * 构造简历仓储实现。
     *
     * @param resumeMapper         简历 Mapper
     * @param resumeAssembler      简历装配器
     * @param skillRelMapper       简历-技能关联 Mapper
     * @param projectRelMapper     简历-项目经历关联 Mapper
     * @param tokenContextProvider 令牌上下文提供者
     */
    public ResumeInfraRepository(ResumeInfraMapper resumeMapper, ResumeInfraAssembler resumeAssembler,
            ResumeSkillRelInfraMapper skillRelMapper, ResumeProjectRelInfraMapper projectRelMapper,
            TokenContextProvider tokenContextProvider) {
        super(resumeMapper);
        this.resumeAssembler = resumeAssembler;
        this.skillRelMapper = skillRelMapper;
        this.projectRelMapper = projectRelMapper;
        this.tokenContextProvider = tokenContextProvider;
    }

    @Override
    public ResumeDomainAggregate save(ResumeDomainAggregate resume) {
        ResumeInfraDataObj dataObject = resumeAssembler.toDataObject(resume);
        saveOrUpdate(dataObject);
        resume.setCreatedAt(dataObject.getCreatedAt());
        resume.setUpdatedAt(dataObject.getUpdatedAt());
        resume.setCreatedBy(dataObject.getCreatedBy());
        resume.setUpdatedBy(dataObject.getUpdatedBy());
        return resume;
    }

    @Override
    public Optional<ResumeDomainAggregate> findById(ResumeIdDomainValueObj id) {
        return findActiveById(id.getValue()).map(dataObject -> resumeAssembler.toDomain(dataObject,
                skillRelMapper.selectSkillIdsByResumeId(dataObject.getId()),
                projectRelMapper.selectProjectIdsByResumeId(dataObject.getId())));
    }

    @Override
    public void deleteById(ResumeIdDomainValueObj id) {
        findById(id).ifPresent(resume -> {
            resume.markDeleted(tokenContextProvider.getUserId().orElseGet(() -> null));
            ResumeInfraDataObj dataObject = new ResumeInfraDataObj();
            dataObject.setId(resume.getId().getValue());
            dataObject.setDeletedBy(resume.getDeletedBy());
            dataObject.setDeletedAt(resume.getDeletedAt());
            softDeleteById(dataObject);
        });
    }

    @Override
    public PageResult<ResumeDomainAggregate> findPage(String ownerId, String keyword, String status, int page,
            int size) {
        QueryWrapper<ResumeInfraDataObj> wrapper = new QueryWrapper<>();
        wrapper.eq("deleted", Boolean.FALSE);
        wrapper.eq("owner_id", ownerId);
        if (keyword != null && !keyword.isBlank()) {
            wrapper.and(w -> w.like("name", keyword).or().like("target_position", keyword));
        }
        if (status != null && !status.isBlank()) {
            wrapper.eq("status", status);
        }
        wrapper.orderByDesc("updated_at");
        IPage<ResumeInfraDataObj> result = mapper.selectPage(new Page<>(page, size), wrapper);
        List<ResumeDomainAggregate> records = result.getRecords().stream().map(resumeAssembler::toDomain).toList();
        return new PageResult<>(records, result.getTotal(), page, size);
    }

    @Override
    public List<String> resumeSkillIds(String resumeId) {
        return skillRelMapper.selectSkillIdsByResumeId(resumeId);
    }

    @Override
    public List<String> resumeProjectIds(String resumeId) {
        return projectRelMapper.selectProjectIdsByResumeId(resumeId);
    }

    @Override
    public Map<String, List<String>> skillIdsByResumeIds(List<String> resumeIds) {
        if (resumeIds.isEmpty()) {
            return Map.of();
        }
        Map<String, List<String>> index = new HashMap<>();
        for (ResumeSkillRelInfraDataObj relation : skillRelMapper.selectByResumeIds(resumeIds)) {
            index.computeIfAbsent(relation.getResumeId(), key -> new ArrayList<>()).add(relation.getSkillId());
        }
        return index;
    }

    @Override
    public Map<String, List<String>> projectIdsByResumeIds(List<String> resumeIds) {
        if (resumeIds.isEmpty()) {
            return Map.of();
        }
        Map<String, List<String>> index = new HashMap<>();
        for (ResumeProjectRelInfraDataObj relation : projectRelMapper.selectByResumeIds(resumeIds)) {
            index.computeIfAbsent(relation.getResumeId(), key -> new ArrayList<>()).add(relation.getProjectId());
        }
        return index;
    }

    @Override
    public void replaceSkills(String resumeId, List<String> skillIds) {
        skillRelMapper.deleteByResumeId(resumeId);
        LocalDateTime now = LocalDateTime.now();
        int sort = 0;
        for (String skillId : skillIds) {
            ResumeSkillRelInfraDataObj relation = new ResumeSkillRelInfraDataObj();
            relation.setResumeId(resumeId);
            relation.setSkillId(skillId);
            relation.setSort(sort);
            relation.setCreatedAt(now);
            skillRelMapper.insert(relation);
            sort++;
        }
    }

    @Override
    public void replaceProjects(String resumeId, List<String> projectIds) {
        projectRelMapper.deleteByResumeId(resumeId);
        LocalDateTime now = LocalDateTime.now();
        int sort = 0;
        for (String projectId : projectIds) {
            ResumeProjectRelInfraDataObj relation = new ResumeProjectRelInfraDataObj();
            relation.setResumeId(resumeId);
            relation.setProjectId(projectId);
            relation.setSort(sort);
            relation.setCreatedAt(now);
            projectRelMapper.insert(relation);
            sort++;
        }
    }

    @Override
    public void deleteRelationsByResumeId(String resumeId) {
        skillRelMapper.deleteByResumeId(resumeId);
        projectRelMapper.deleteByResumeId(resumeId);
    }

    @Override
    protected void beforeCreate(ResumeInfraDataObj current, LocalDateTime now) {
        String operatorId = tokenContextProvider.getUserId().orElseGet(() -> null);
        current.setCreatedBy(operatorId);
        current.setUpdatedBy(operatorId);
    }

    @Override
    protected void beforeUpdate(ResumeInfraDataObj existed, ResumeInfraDataObj current, LocalDateTime now) {
        current.setCreatedBy(existed.getCreatedBy());
        current.setUpdatedBy(tokenContextProvider.getUserId().orElseGet(() -> null));
        current.setDeletedBy(existed.getDeletedBy());
        current.setDeletedAt(existed.getDeletedAt());
    }

}
