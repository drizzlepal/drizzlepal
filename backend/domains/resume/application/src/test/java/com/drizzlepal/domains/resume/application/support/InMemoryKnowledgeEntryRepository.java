package com.drizzlepal.domains.resume.application.support;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.drizzlepal.domains.resume.domain.model.aggregate.KnowledgeEntryDomainAggregate;
import com.drizzlepal.domains.resume.domain.model.valueobject.KnowledgeEntryIdDomainValueObj;
import com.drizzlepal.domains.resume.domain.repository.KnowledgeEntryRepositoryDomainRepository;

/** 内存替身知识条目仓储：供应用层单测使用（不落库）。 */
public class InMemoryKnowledgeEntryRepository implements KnowledgeEntryRepositoryDomainRepository {

    private final Map<String, KnowledgeEntryDomainAggregate> entries = new LinkedHashMap<>();

    private final Map<String, List<String>> skillIndex = new HashMap<>();

    @Override
    public KnowledgeEntryDomainAggregate save(KnowledgeEntryDomainAggregate entry) {
        LocalDateTime now = LocalDateTime.now();
        if (entry.getCreatedAt() == null) {
            entry.setCreatedAt(now);
        }
        entry.setUpdatedAt(now);
        entries.put(entry.getId().getValue(), entry);
        skillIndex.putIfAbsent(entry.getId().getValue(), new ArrayList<>(entry.getSkillIds()));
        return entry;
    }

    @Override
    public Optional<KnowledgeEntryDomainAggregate> findById(KnowledgeEntryIdDomainValueObj id) {
        return Optional.ofNullable(entries.get(id.getValue()));
    }

    @Override
    public List<KnowledgeEntryDomainAggregate> findByIds(List<KnowledgeEntryIdDomainValueObj> ids) {
        List<String> values = ids.stream().map(KnowledgeEntryIdDomainValueObj::getValue).toList();
        return entries.values().stream().filter(entry -> values.contains(entry.getId().getValue())).toList();
    }

    @Override
    public List<KnowledgeEntryDomainAggregate> findByOwner(String ownerId, String keyword, String skillId) {
        return entries.values().stream().filter(entry -> entry.getOwnerId().equals(ownerId))
                .filter(entry -> keyword == null || keyword.isBlank() || entry.getTitle().contains(keyword))
                .filter(entry -> skillId == null || skillId.isBlank()
                        || skillIndex.getOrDefault(entry.getId().getValue(), List.of()).contains(skillId))
                .toList();
    }

    @Override
    public void deleteById(KnowledgeEntryIdDomainValueObj id) {
        entries.remove(id.getValue());
    }

    @Override
    public List<String> knowledgeSkillIds(String knowledgeId) {
        return List.copyOf(skillIndex.getOrDefault(knowledgeId, List.of()));
    }

    @Override
    public Map<String, List<String>> skillIdsByKnowledgeIds(List<String> knowledgeIds) {
        Map<String, List<String>> result = new HashMap<>();
        for (String knowledgeId : knowledgeIds) {
            List<String> skillIds = skillIndex.get(knowledgeId);
            if (skillIds != null) {
                result.put(knowledgeId, List.copyOf(skillIds));
            }
        }
        return result;
    }

    @Override
    public void replaceKnowledgeSkills(String knowledgeId, List<String> skillIds) {
        skillIndex.put(knowledgeId, new ArrayList<>(skillIds));
    }

    @Override
    public void deleteRelationsByKnowledgeId(String knowledgeId) {
        skillIndex.remove(knowledgeId);
    }

}
