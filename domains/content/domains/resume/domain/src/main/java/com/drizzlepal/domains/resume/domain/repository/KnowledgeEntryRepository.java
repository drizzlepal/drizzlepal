package com.drizzlepal.domains.resume.domain.repository;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.drizzlepal.domains.common.domain.repository.DomainRepository;
import com.drizzlepal.domains.resume.domain.model.aggregate.KnowledgeEntry;
import com.drizzlepal.domains.resume.domain.model.valueobject.KnowledgeEntryId;

/** 知识条目仓储：知识 CRUD、域内查询与技能-知识关联表读写。 */
public interface KnowledgeEntryRepository extends DomainRepository {

    KnowledgeEntry save(KnowledgeEntry entry);

    Optional<KnowledgeEntry> findById(KnowledgeEntryId id);

    List<KnowledgeEntry> findByIds(List<KnowledgeEntryId> ids);

    List<KnowledgeEntry> findByOwner(String ownerId, String keyword, String skillId);

    void deleteById(KnowledgeEntryId id);

    List<String> knowledgeSkillIds(String knowledgeId);

    Map<String, List<String>> skillIdsByKnowledgeIds(List<String> knowledgeIds);

    void replaceKnowledgeSkills(String knowledgeId, List<String> skillIds);

    void deleteRelationsByKnowledgeId(String knowledgeId);

}
