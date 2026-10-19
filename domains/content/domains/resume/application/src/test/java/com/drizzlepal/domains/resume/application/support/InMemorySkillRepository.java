package com.drizzlepal.domains.resume.application.support;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.drizzlepal.domains.resume.domain.model.aggregate.Skill;
import com.drizzlepal.domains.resume.domain.model.valueobject.SkillId;
import com.drizzlepal.domains.resume.domain.repository.SkillRepository;

/** 内存替身技能仓储：供应用层单测使用（不落库）。 */
public class InMemorySkillRepository implements SkillRepository {

    private final Map<String, Skill> skills = new LinkedHashMap<>();

    private final Map<String, List<String>> knowledgeIndex = new HashMap<>();

    @Override
    public Skill save(Skill skill) {
        LocalDateTime now = LocalDateTime.now();
        if (skill.getCreatedAt() == null) {
            skill.setCreatedAt(now);
        }
        skill.setUpdatedAt(now);
        skills.put(skill.getId().getValue(), skill);
        knowledgeIndex.putIfAbsent(skill.getId().getValue(), new ArrayList<>(skill.getKnowledgeIds()));
        return skill;
    }

    @Override
    public Optional<Skill> findById(SkillId id) {
        return Optional.ofNullable(skills.get(id.getValue()));
    }

    @Override
    public List<Skill> findByIds(List<SkillId> ids) {
        List<String> values = ids.stream().map(SkillId::getValue).toList();
        return skills.values().stream().filter(skill -> values.contains(skill.getId().getValue())).toList();
    }

    @Override
    public List<Skill> findByOwner(String ownerId, String keyword, String category) {
        return skills.values().stream().filter(skill -> skill.getOwnerId().equals(ownerId))
                .filter(skill -> keyword == null || keyword.isBlank() || skill.getName().contains(keyword))
                .filter(skill -> category == null || category.isBlank() || category.equals(skill.getCategory()))
                .toList();
    }

    @Override
    public void deleteById(SkillId id) {
        skills.remove(id.getValue());
    }

    @Override
    public List<String> skillKnowledgeIds(String skillId) {
        return List.copyOf(knowledgeIndex.getOrDefault(skillId, List.of()));
    }

    @Override
    public Map<String, List<String>> knowledgeIdsBySkillIds(List<String> skillIds) {
        Map<String, List<String>> result = new HashMap<>();
        for (String skillId : skillIds) {
            List<String> knowledgeIds = knowledgeIndex.get(skillId);
            if (knowledgeIds != null) {
                result.put(skillId, List.copyOf(knowledgeIds));
            }
        }
        return result;
    }

    @Override
    public void replaceKnowledge(String skillId, List<String> knowledgeIds) {
        knowledgeIndex.put(skillId, new ArrayList<>(knowledgeIds));
    }

    @Override
    public void deleteRelationsBySkillId(String skillId) {
        knowledgeIndex.remove(skillId);
    }

}
