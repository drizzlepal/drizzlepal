package com.drizzlepal.domains.resume.infrastructure.persistence.repository;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.stereotype.Repository;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.drizzlepal.commons.security.TokenContextProvider;
import com.drizzlepal.domains.common.infrastructure.persistence.repository.BaseMybatisPlusRepository;
import com.drizzlepal.domains.resume.domain.model.aggregate.SkillDomainAggregate;
import com.drizzlepal.domains.resume.domain.model.valueobject.SkillIdDomainValueObj;
import com.drizzlepal.domains.resume.domain.repository.SkillRepositoryDomainRepository;
import com.drizzlepal.domains.resume.infrastructure.assembler.SkillAssembler;
import com.drizzlepal.domains.resume.infrastructure.persistence.dataobject.SkillDO;
import com.drizzlepal.domains.resume.infrastructure.persistence.dataobject.SkillKnowledgeRelDO;
import com.drizzlepal.domains.resume.infrastructure.persistence.mapper.ResumeSkillRelMapper;
import com.drizzlepal.domains.resume.infrastructure.persistence.mapper.SkillKnowledgeRelMapper;
import com.drizzlepal.domains.resume.infrastructure.persistence.mapper.SkillMapper;

/** 技能仓储实现：技能 CRUD、属主查询与技能-知识关联表读写。 */
@Repository
public class SkillRepositoryImpl extends BaseMybatisPlusRepository<SkillMapper, SkillDO> implements SkillRepositoryDomainRepository {

    private final SkillAssembler skillAssembler;

    private final SkillKnowledgeRelMapper knowledgeRelMapper;

    private final ResumeSkillRelMapper resumeSkillRelMapper;

    private final TokenContextProvider tokenContextProvider;

    /**
     * 构造技能仓储实现。
     *
     * @param skillMapper          技能 Mapper
     * @param skillAssembler       技能装配器
     * @param knowledgeRelMapper   技能-知识条目关联 Mapper
     * @param resumeSkillRelMapper 简历-技能关联 Mapper（技能删除时清理引用）
     * @param tokenContextProvider 令牌上下文提供者
     */
    public SkillRepositoryImpl(SkillMapper skillMapper, SkillAssembler skillAssembler,
            SkillKnowledgeRelMapper knowledgeRelMapper, ResumeSkillRelMapper resumeSkillRelMapper,
            TokenContextProvider tokenContextProvider) {
        super(skillMapper);
        this.skillAssembler = skillAssembler;
        this.knowledgeRelMapper = knowledgeRelMapper;
        this.resumeSkillRelMapper = resumeSkillRelMapper;
        this.tokenContextProvider = tokenContextProvider;
    }

    @Override
    public SkillDomainAggregate save(SkillDomainAggregate skill) {
        SkillDO dataObject = skillAssembler.toDataObject(skill);
        saveOrUpdate(dataObject);
        skill.setCreatedAt(dataObject.getCreatedAt());
        skill.setUpdatedAt(dataObject.getUpdatedAt());
        skill.setCreatedBy(dataObject.getCreatedBy());
        skill.setUpdatedBy(dataObject.getUpdatedBy());
        return skill;
    }

    @Override
    public Optional<SkillDomainAggregate> findById(SkillIdDomainValueObj id) {
        return findActiveById(id.getValue()).map(dataObject -> skillAssembler.toDomain(dataObject,
                knowledgeRelMapper.selectKnowledgeIdsBySkillId(dataObject.getId())));
    }

    @Override
    public List<SkillDomainAggregate> findByIds(List<SkillIdDomainValueObj> ids) {
        if (ids.isEmpty()) {
            return List.of();
        }
        List<String> idValues = ids.stream().map(SkillIdDomainValueObj::getValue).toList();
        QueryWrapper<SkillDO> wrapper = new QueryWrapper<>();
        wrapper.in("id", idValues);
        wrapper.eq("deleted", Boolean.FALSE);
        List<SkillDO> dataObjects = mapper.selectList(wrapper);
        if (dataObjects.isEmpty()) {
            return List.of();
        }
        List<String> skillIds = dataObjects.stream().map(SkillDO::getId).toList();
        Map<String, List<String>> knowledgeIndex = knowledgeIdsBySkillIds(skillIds);
        return dataObjects.stream().map(dataObject -> skillAssembler.toDomain(dataObject,
                knowledgeIndex.getOrDefault(dataObject.getId(), List.of()))).toList();
    }

    @Override
    public List<SkillDomainAggregate> findByOwner(String ownerId, String keyword, String category) {
        QueryWrapper<SkillDO> wrapper = new QueryWrapper<>();
        wrapper.eq("deleted", Boolean.FALSE);
        wrapper.eq("owner_id", ownerId);
        if (keyword != null && !keyword.isBlank()) {
            wrapper.like("name", keyword);
        }
        if (category != null && !category.isBlank()) {
            wrapper.eq("category", category);
        }
        wrapper.orderByDesc("updated_at");
        List<SkillDO> dataObjects = mapper.selectList(wrapper);
        if (dataObjects.isEmpty()) {
            return List.of();
        }
        List<String> skillIds = dataObjects.stream().map(SkillDO::getId).toList();
        Map<String, List<String>> knowledgeIndex = knowledgeIdsBySkillIds(skillIds);
        return dataObjects.stream().map(dataObject -> skillAssembler.toDomain(dataObject,
                knowledgeIndex.getOrDefault(dataObject.getId(), List.of()))).toList();
    }

    @Override
    public void deleteById(SkillIdDomainValueObj id) {
        findById(id).ifPresent(skill -> {
            skill.markDeleted(tokenContextProvider.getUserId().orElse(null));
            SkillDO dataObject = new SkillDO();
            dataObject.setId(skill.getId().getValue());
            dataObject.setDeletedBy(skill.getDeletedBy());
            dataObject.setDeletedAt(skill.getDeletedAt());
            softDeleteById(dataObject);
        });
    }

    @Override
    public List<String> skillKnowledgeIds(String skillId) {
        return knowledgeRelMapper.selectKnowledgeIdsBySkillId(skillId);
    }

    @Override
    public Map<String, List<String>> knowledgeIdsBySkillIds(List<String> skillIds) {
        if (skillIds.isEmpty()) {
            return Map.of();
        }
        Map<String, List<String>> index = new HashMap<>();
        for (SkillKnowledgeRelDO relation : knowledgeRelMapper.selectBySkillIds(skillIds)) {
            index.computeIfAbsent(relation.getSkillId(), key -> new ArrayList<>()).add(relation.getKnowledgeId());
        }
        return index;
    }

    @Override
    public void replaceKnowledge(String skillId, List<String> knowledgeIds) {
        knowledgeRelMapper.deleteBySkillId(skillId);
        LocalDateTime now = LocalDateTime.now();
        for (String knowledgeId : knowledgeIds) {
            SkillKnowledgeRelDO relation = new SkillKnowledgeRelDO();
            relation.setSkillId(skillId);
            relation.setKnowledgeId(knowledgeId);
            relation.setCreatedAt(now);
            knowledgeRelMapper.insert(relation);
        }
    }

    @Override
    public void deleteRelationsBySkillId(String skillId) {
        knowledgeRelMapper.deleteBySkillId(skillId);
        resumeSkillRelMapper.deleteBySkillId(skillId);
    }

    @Override
    protected void beforeCreate(SkillDO current, LocalDateTime now) {
        String operatorId = tokenContextProvider.getUserId().orElse(null);
        current.setCreatedBy(operatorId);
        current.setUpdatedBy(operatorId);
    }

    @Override
    protected void beforeUpdate(SkillDO existed, SkillDO current, LocalDateTime now) {
        current.setCreatedBy(existed.getCreatedBy());
        current.setUpdatedBy(tokenContextProvider.getUserId().orElse(null));
        current.setDeletedBy(existed.getDeletedBy());
        current.setDeletedAt(existed.getDeletedAt());
    }

}
