package com.drizzlepal.domains.resume.application;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import com.drizzlepal.domains.common.application.service.AbstractApplicationService;
import com.drizzlepal.domains.common.domain.port.DomainLogger;
import com.drizzlepal.domains.resume.application.command.CreateKnowledgeCommand;
import com.drizzlepal.domains.resume.application.command.UpdateKnowledgeCommand;
import com.drizzlepal.domains.resume.application.result.KnowledgeResult;
import com.drizzlepal.domains.resume.application.result.ResultMapper;
import com.drizzlepal.domains.resume.domain.exception.KnowledgeEntryNotFoundException;
import com.drizzlepal.domains.resume.domain.exception.SkillNotFoundException;
import com.drizzlepal.domains.resume.domain.model.aggregate.KnowledgeEntry;
import com.drizzlepal.domains.resume.domain.model.valueobject.KnowledgeEntryId;
import com.drizzlepal.domains.resume.domain.model.valueobject.SkillId;
import com.drizzlepal.domains.resume.domain.repository.KnowledgeEntryRepository;
import com.drizzlepal.domains.resume.domain.repository.SkillRepository;

/** 知识条目应用服务实现：知识 CRUD、条件列表与技能关联替换。 */
public class KnowledgeServiceImpl extends AbstractApplicationService implements KnowledgeService {

    private final KnowledgeEntryRepository knowledgeEntryRepository;

    private final SkillRepository skillRepository;

    private final DomainLogger domainLogger;

    /**
     * 构造知识条目应用服务。
     *
     * @param knowledgeEntryRepository
     *        知识条目仓储
     * @param skillRepository
     *        技能仓储
     * @param domainLogger
     *        领域日志
     */
    public KnowledgeServiceImpl(KnowledgeEntryRepository knowledgeEntryRepository, SkillRepository skillRepository,
            DomainLogger domainLogger) {
        this.knowledgeEntryRepository = knowledgeEntryRepository;
        this.skillRepository = skillRepository;
        this.domainLogger = domainLogger;
    }

    @Override
    public KnowledgeResult create(CreateKnowledgeCommand command, String ownerId) {
        KnowledgeEntry entry = new KnowledgeEntry(new KnowledgeEntryId(UUID.randomUUID().toString()), ownerId,
                command.getTitle(), command.getSummary(), command.getBody(), command.getBodyFormat(),
                command.getSkillIds());
        List<String> skillIds = entry.getSkillIds();
        requireSkillsExist(skillIds);
        entry = knowledgeEntryRepository.save(entry);
        knowledgeEntryRepository.replaceKnowledgeSkills(entry.getId().getValue(), skillIds);
        domainLogger.operation("创建知识条目 knowledgeId={} ownerId={} title={}", entry.getId().getValue(), ownerId,
                entry.getTitle());
        return ResultMapper.toKnowledgeResult(entry, skillIds);
    }

    @Override
    public KnowledgeResult update(UpdateKnowledgeCommand command, String ownerId) {
        KnowledgeEntry entry = requireOwnedKnowledge(command.getId(), ownerId);
        entry.setTitle(command.getTitle());
        entry.setSummary(command.getSummary());
        entry.setBody(command.getBody());
        entry.setBodyFormat(command.getBodyFormat());
        entry.setSkillIds(command.getSkillIds());
        List<String> skillIds = entry.getSkillIds();
        requireSkillsExist(skillIds);
        entry = knowledgeEntryRepository.save(entry);
        knowledgeEntryRepository.replaceKnowledgeSkills(entry.getId().getValue(), skillIds);
        domainLogger.operation("更新知识条目 knowledgeId={} ownerId={} title={}", entry.getId().getValue(), ownerId,
                entry.getTitle());
        return ResultMapper.toKnowledgeResult(entry, skillIds);
    }

    @Override
    public void delete(String id, String ownerId) {
        KnowledgeEntry entry = requireOwnedKnowledge(id, ownerId);
        knowledgeEntryRepository.deleteRelationsByKnowledgeId(entry.getId().getValue());
        knowledgeEntryRepository.deleteById(entry.getId());
        domainLogger.operation("删除知识条目 knowledgeId={} ownerId={}", entry.getId().getValue(), ownerId);
    }

    @Override
    public List<KnowledgeResult> list(String keyword, String skillId, String ownerId) {
        List<KnowledgeEntry> entries = knowledgeEntryRepository.findByOwner(ownerId, keyword, skillId);
        List<String> knowledgeIds = entries.stream().map(entry -> entry.getId().getValue()).toList();
        Map<String, List<String>> skillIndex = knowledgeEntryRepository.skillIdsByKnowledgeIds(knowledgeIds);
        return entries.stream()
                .map(entry -> ResultMapper.toKnowledgeResult(entry,
                        skillIndex.getOrDefault(entry.getId().getValue(), List.of())))
                .toList();
    }

    private KnowledgeEntry requireOwnedKnowledge(String id, String ownerId) {
        KnowledgeEntry entry = knowledgeEntryRepository.findById(new KnowledgeEntryId(id))
                .orElseThrow(() -> new KnowledgeEntryNotFoundException(id));
        if (!entry.getOwnerId().equals(ownerId)) {
            throw new KnowledgeEntryNotFoundException(id);
        }
        return entry;
    }

    private void requireSkillsExist(List<String> skillIds) {
        if (skillIds.isEmpty()) {
            return;
        }
        Set<String> found = skillRepository.findByIds(skillIds.stream().map(SkillId::new).toList()).stream()
                .map(skill -> skill.getId().getValue()).collect(Collectors.toSet());
        for (String skillId : skillIds) {
            if (!found.contains(skillId)) {
                throw new SkillNotFoundException(skillId);
            }
        }
    }

}
