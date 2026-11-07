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
import com.drizzlepal.commons.security.TokenContextProvider;
import com.drizzlepal.domains.common.infrastructure.persistence.repository.BaseMybatisPlusRepository;
import com.drizzlepal.domains.resume.domain.model.aggregate.KnowledgeEntryDomainAggregate;
import com.drizzlepal.domains.resume.domain.model.valueobject.KnowledgeEntryIdDomainValueObj;
import com.drizzlepal.domains.resume.domain.repository.KnowledgeEntryRepositoryDomainRepository;
import com.drizzlepal.domains.resume.infrastructure.assembler.KnowledgeEntryInfraAssembler;
import com.drizzlepal.domains.resume.infrastructure.persistence.dataobject.KnowledgeEntryInfraDataObj;
import com.drizzlepal.domains.resume.infrastructure.persistence.dataobject.SkillKnowledgeRelInfraDataObj;
import com.drizzlepal.domains.resume.infrastructure.persistence.mapper.KnowledgeEntryInfraMapper;
import com.drizzlepal.domains.resume.infrastructure.persistence.mapper.SkillKnowledgeRelInfraMapper;

/** 知识条目仓储实现：知识 CRUD、属主查询与技能-知识关联表读写。 */
@Repository
public class KnowledgeEntryInfraRepository
        extends BaseMybatisPlusRepository<KnowledgeEntryInfraMapper, KnowledgeEntryInfraDataObj>
        implements KnowledgeEntryRepositoryDomainRepository, InfrastructureRepository {

    /**
     * 知识条目装配器。
     */
    private final KnowledgeEntryInfraAssembler knowledgeAssembler;

    /**
     * 技能-知识条目关联 Mapper。
     */
    private final SkillKnowledgeRelInfraMapper knowledgeRelMapper;

    /**
     * 令牌上下文提供者。
     */
    private final TokenContextProvider tokenContextProvider;

    /**
     * 构造知识条目仓储实现。
     *
     * @param knowledgeEntryMapper 知识条目 Mapper
     * @param knowledgeAssembler   知识条目装配器
     * @param knowledgeRelMapper   技能-知识条目关联 Mapper
     * @param tokenContextProvider 令牌上下文提供者
     */
    public KnowledgeEntryInfraRepository(KnowledgeEntryInfraMapper knowledgeEntryMapper,
            KnowledgeEntryInfraAssembler knowledgeAssembler, SkillKnowledgeRelInfraMapper knowledgeRelMapper,
            TokenContextProvider tokenContextProvider) {
        super(knowledgeEntryMapper);
        this.knowledgeAssembler = knowledgeAssembler;
        this.knowledgeRelMapper = knowledgeRelMapper;
        this.tokenContextProvider = tokenContextProvider;
    }

    @Override
    public KnowledgeEntryDomainAggregate save(KnowledgeEntryDomainAggregate entry) {
        KnowledgeEntryInfraDataObj dataObject = knowledgeAssembler.toDataObject(entry);
        saveOrUpdate(dataObject);
        entry.setCreatedAt(dataObject.getCreatedAt());
        entry.setUpdatedAt(dataObject.getUpdatedAt());
        entry.setCreatedBy(dataObject.getCreatedBy());
        entry.setUpdatedBy(dataObject.getUpdatedBy());
        return entry;
    }

    @Override
    public Optional<KnowledgeEntryDomainAggregate> findById(KnowledgeEntryIdDomainValueObj id) {
        return findActiveById(id.getValue()).map(dataObject -> knowledgeAssembler.toDomain(dataObject,
                knowledgeRelMapper.selectSkillIdsByKnowledgeId(dataObject.getId())));
    }

    @Override
    public List<KnowledgeEntryDomainAggregate> findByIds(List<KnowledgeEntryIdDomainValueObj> ids) {
        if (ids.isEmpty()) {
            return List.of();
        }
        QueryWrapper<KnowledgeEntryInfraDataObj> wrapper = new QueryWrapper<>();
        wrapper.in("id", ids.stream().map(KnowledgeEntryIdDomainValueObj::getValue).toList());
        wrapper.eq("deleted", Boolean.FALSE);
        wrapper.orderByDesc("updated_at");
        List<KnowledgeEntryInfraDataObj> dataObjects = mapper.selectList(wrapper);
        if (dataObjects.isEmpty()) {
            return List.of();
        }
        Map<String, List<String>> skillIndex = skillIdsByKnowledgeIds(
                dataObjects.stream().map(KnowledgeEntryInfraDataObj::getId).toList());
        return dataObjects.stream().map(dataObject -> knowledgeAssembler.toDomain(dataObject,
                skillIndex.getOrDefault(dataObject.getId(), List.of()))).toList();
    }

    @Override
    public List<KnowledgeEntryDomainAggregate> findByOwner(String ownerId, String keyword, String skillId) {
        QueryWrapper<KnowledgeEntryInfraDataObj> wrapper = new QueryWrapper<>();
        wrapper.eq("deleted", Boolean.FALSE);
        wrapper.eq("owner_id", ownerId);
        if (keyword != null && !keyword.isBlank()) {
            wrapper.like("title", keyword);
        }
        if (skillId != null && !skillId.isBlank()) {
            List<String> allowedIds = knowledgeRelMapper.selectKnowledgeIdsBySkillId(skillId);
            if (allowedIds.isEmpty()) {
                return List.of();
            }
            wrapper.in("id", allowedIds);
        }
        wrapper.orderByDesc("updated_at");
        List<KnowledgeEntryInfraDataObj> dataObjects = mapper.selectList(wrapper);
        if (dataObjects.isEmpty()) {
            return List.of();
        }
        Map<String, List<String>> skillIndex = skillIdsByKnowledgeIds(
                dataObjects.stream().map(KnowledgeEntryInfraDataObj::getId).toList());
        return dataObjects.stream().map(dataObject -> knowledgeAssembler.toDomain(dataObject,
                skillIndex.getOrDefault(dataObject.getId(), List.of()))).toList();
    }

    @Override
    public void deleteById(KnowledgeEntryIdDomainValueObj id) {
        findById(id).ifPresent(entry -> {
            entry.markDeleted(tokenContextProvider.getUserId().orElseGet(() -> null));
            KnowledgeEntryInfraDataObj dataObject = new KnowledgeEntryInfraDataObj();
            dataObject.setId(entry.getId().getValue());
            dataObject.setDeletedBy(entry.getDeletedBy());
            dataObject.setDeletedAt(entry.getDeletedAt());
            softDeleteById(dataObject);
        });
    }

    @Override
    public List<String> knowledgeSkillIds(String knowledgeId) {
        return knowledgeRelMapper.selectSkillIdsByKnowledgeId(knowledgeId);
    }

    @Override
    public Map<String, List<String>> skillIdsByKnowledgeIds(List<String> knowledgeIds) {
        if (knowledgeIds.isEmpty()) {
            return Map.of();
        }
        Map<String, List<String>> index = new HashMap<>();
        for (SkillKnowledgeRelInfraDataObj relation : knowledgeRelMapper.selectByKnowledgeIds(knowledgeIds)) {
            index.computeIfAbsent(relation.getKnowledgeId(), key -> new ArrayList<>()).add(relation.getSkillId());
        }
        return index;
    }

    @Override
    public void replaceKnowledgeSkills(String knowledgeId, List<String> skillIds) {
        knowledgeRelMapper.deleteByKnowledgeId(knowledgeId);
        LocalDateTime now = LocalDateTime.now();
        for (String skillId : skillIds) {
            SkillKnowledgeRelInfraDataObj relation = new SkillKnowledgeRelInfraDataObj();
            relation.setSkillId(skillId);
            relation.setKnowledgeId(knowledgeId);
            relation.setCreatedAt(now);
            knowledgeRelMapper.insert(relation);
        }
    }

    @Override
    public void deleteRelationsByKnowledgeId(String knowledgeId) {
        knowledgeRelMapper.deleteByKnowledgeId(knowledgeId);
    }

    @Override
    protected void beforeCreate(KnowledgeEntryInfraDataObj current, LocalDateTime now) {
        String operatorId = tokenContextProvider.getUserId().orElseGet(() -> null);
        current.setCreatedBy(operatorId);
        current.setUpdatedBy(operatorId);
    }

    @Override
    protected void beforeUpdate(KnowledgeEntryInfraDataObj existed, KnowledgeEntryInfraDataObj current,
            LocalDateTime now) {
        current.setCreatedBy(existed.getCreatedBy());
        current.setUpdatedBy(tokenContextProvider.getUserId().orElseGet(() -> null));
        current.setDeletedBy(existed.getDeletedBy());
        current.setDeletedAt(existed.getDeletedAt());
    }

}
