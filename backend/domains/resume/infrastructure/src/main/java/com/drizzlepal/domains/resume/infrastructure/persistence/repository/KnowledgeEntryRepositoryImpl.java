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
import com.drizzlepal.domains.resume.domain.model.aggregate.KnowledgeEntryDomainAggregate;
import com.drizzlepal.domains.resume.domain.model.valueobject.KnowledgeEntryIdDomainValueObj;
import com.drizzlepal.domains.resume.domain.repository.KnowledgeEntryRepositoryDomainRepository;
import com.drizzlepal.domains.resume.infrastructure.assembler.KnowledgeEntryAssembler;
import com.drizzlepal.domains.resume.infrastructure.persistence.dataobject.KnowledgeEntryDO;
import com.drizzlepal.domains.resume.infrastructure.persistence.dataobject.SkillKnowledgeRelDO;
import com.drizzlepal.domains.resume.infrastructure.persistence.mapper.KnowledgeEntryMapper;
import com.drizzlepal.domains.resume.infrastructure.persistence.mapper.SkillKnowledgeRelMapper;

/** 知识条目仓储实现：知识 CRUD、属主查询与技能-知识关联表读写。 */
@Repository
public class KnowledgeEntryRepositoryImpl extends BaseMybatisPlusRepository<KnowledgeEntryMapper, KnowledgeEntryDO>
        implements KnowledgeEntryRepositoryDomainRepository {

    private final KnowledgeEntryAssembler knowledgeAssembler;

    private final SkillKnowledgeRelMapper knowledgeRelMapper;

    private final TokenContextProvider tokenContextProvider;

    /**
     * 构造知识条目仓储实现。
     *
     * @param knowledgeEntryMapper 知识条目 Mapper
     * @param knowledgeAssembler   知识条目装配器
     * @param knowledgeRelMapper   技能-知识条目关联 Mapper
     * @param tokenContextProvider 令牌上下文提供者
     */
    public KnowledgeEntryRepositoryImpl(KnowledgeEntryMapper knowledgeEntryMapper,
            KnowledgeEntryAssembler knowledgeAssembler, SkillKnowledgeRelMapper knowledgeRelMapper,
            TokenContextProvider tokenContextProvider) {
        super(knowledgeEntryMapper);
        this.knowledgeAssembler = knowledgeAssembler;
        this.knowledgeRelMapper = knowledgeRelMapper;
        this.tokenContextProvider = tokenContextProvider;
    }

    @Override
    public KnowledgeEntryDomainAggregate save(KnowledgeEntryDomainAggregate entry) {
        KnowledgeEntryDO dataObject = knowledgeAssembler.toDataObject(entry);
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
        QueryWrapper<KnowledgeEntryDO> wrapper = new QueryWrapper<>();
        wrapper.in("id", ids.stream().map(KnowledgeEntryIdDomainValueObj::getValue).toList());
        wrapper.eq("deleted", Boolean.FALSE);
        wrapper.orderByDesc("updated_at");
        List<KnowledgeEntryDO> dataObjects = mapper.selectList(wrapper);
        if (dataObjects.isEmpty()) {
            return List.of();
        }
        Map<String, List<String>> skillIndex = skillIdsByKnowledgeIds(
                dataObjects.stream().map(KnowledgeEntryDO::getId).toList());
        return dataObjects.stream().map(dataObject -> knowledgeAssembler.toDomain(dataObject,
                skillIndex.getOrDefault(dataObject.getId(), List.of()))).toList();
    }

    @Override
    public List<KnowledgeEntryDomainAggregate> findByOwner(String ownerId, String keyword, String skillId) {
        QueryWrapper<KnowledgeEntryDO> wrapper = new QueryWrapper<>();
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
        List<KnowledgeEntryDO> dataObjects = mapper.selectList(wrapper);
        if (dataObjects.isEmpty()) {
            return List.of();
        }
        Map<String, List<String>> skillIndex = skillIdsByKnowledgeIds(
                dataObjects.stream().map(KnowledgeEntryDO::getId).toList());
        return dataObjects.stream().map(dataObject -> knowledgeAssembler.toDomain(dataObject,
                skillIndex.getOrDefault(dataObject.getId(), List.of()))).toList();
    }

    @Override
    public void deleteById(KnowledgeEntryIdDomainValueObj id) {
        findById(id).ifPresent(entry -> {
            entry.markDeleted(tokenContextProvider.getUserId().orElse(null));
            KnowledgeEntryDO dataObject = new KnowledgeEntryDO();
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
        for (SkillKnowledgeRelDO relation : knowledgeRelMapper.selectByKnowledgeIds(knowledgeIds)) {
            index.computeIfAbsent(relation.getKnowledgeId(), key -> new ArrayList<>()).add(relation.getSkillId());
        }
        return index;
    }

    @Override
    public void replaceKnowledgeSkills(String knowledgeId, List<String> skillIds) {
        knowledgeRelMapper.deleteByKnowledgeId(knowledgeId);
        LocalDateTime now = LocalDateTime.now();
        for (String skillId : skillIds) {
            SkillKnowledgeRelDO relation = new SkillKnowledgeRelDO();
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
    protected void beforeCreate(KnowledgeEntryDO current, LocalDateTime now) {
        String operatorId = tokenContextProvider.getUserId().orElse(null);
        current.setCreatedBy(operatorId);
        current.setUpdatedBy(operatorId);
    }

    @Override
    protected void beforeUpdate(KnowledgeEntryDO existed, KnowledgeEntryDO current, LocalDateTime now) {
        current.setCreatedBy(existed.getCreatedBy());
        current.setUpdatedBy(tokenContextProvider.getUserId().orElse(null));
        current.setDeletedBy(existed.getDeletedBy());
        current.setDeletedAt(existed.getDeletedAt());
    }

}
