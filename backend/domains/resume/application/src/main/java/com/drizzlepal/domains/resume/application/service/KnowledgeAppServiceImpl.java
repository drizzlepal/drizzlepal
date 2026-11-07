package com.drizzlepal.domains.resume.application.service;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import com.drizzlepal.domains.common.domain.port.DomainLogger;
import com.drizzlepal.domains.resume.application.dto.CreateKnowledgeAppDto;
import com.drizzlepal.domains.resume.application.dto.KnowledgeAppDto;
import com.drizzlepal.domains.resume.application.assembler.ResultMapperAppAssembler;
import com.drizzlepal.domains.resume.application.dto.UpdateKnowledgeAppDto;
import com.drizzlepal.domains.resume.domain.exception.KnowledgeEntryNotFoundExceptionDomainException;
import com.drizzlepal.domains.resume.domain.exception.SkillNotFoundExceptionDomainException;
import com.drizzlepal.domains.resume.domain.model.aggregate.KnowledgeEntryDomainAggregate;
import com.drizzlepal.domains.resume.domain.model.valueobject.KnowledgeEntryIdDomainValueObj;
import com.drizzlepal.domains.resume.domain.model.valueobject.SkillIdDomainValueObj;
import com.drizzlepal.domains.resume.domain.repository.KnowledgeEntryRepositoryDomainRepository;
import com.drizzlepal.domains.resume.domain.repository.SkillRepositoryDomainRepository;
import com.drizzlepal.domains.common.application.service.ApplicationService;

/** 知识条目应用服务实现：知识 CRUD、条件列表与技能关联替换。 */
public class KnowledgeAppServiceImpl implements KnowledgeAppService, ApplicationService {

    /** 知识条目仓储。 */
    private final KnowledgeEntryRepositoryDomainRepository knowledgeEntryRepository;

    /** 技能仓储。 */
    private final SkillRepositoryDomainRepository skillRepository;

    /** 领域日志。 */
    private final DomainLogger domainLogger;

    /**
     * 构造知识条目应用服务。
     *
     * @param knowledgeEntryRepository 知识条目仓储
     * @param skillRepository          技能仓储
     * @param domainLogger             领域日志
     */
    public KnowledgeAppServiceImpl(KnowledgeEntryRepositoryDomainRepository knowledgeEntryRepository,
            SkillRepositoryDomainRepository skillRepository, DomainLogger domainLogger) {
        this.knowledgeEntryRepository = knowledgeEntryRepository;
        this.skillRepository = skillRepository;
        this.domainLogger = domainLogger;
    }

    @Override
    public KnowledgeAppDto create(CreateKnowledgeAppDto command, String ownerId) {
        long start = System.currentTimeMillis();
        KnowledgeEntryDomainAggregate entry = new KnowledgeEntryDomainAggregate(
                new KnowledgeEntryIdDomainValueObj(UUID.randomUUID().toString()), ownerId, command.getTitle(),
                command.getSummary(), command.getBody(), command.getBodyFormat(), command.getSkillIds());
        List<String> skillIds = entry.getSkillIds();
        requireSkillsExist(skillIds);
        entry = knowledgeEntryRepository.save(entry);
        knowledgeEntryRepository.replaceKnowledgeSkills(entry.getId().getValue(), skillIds);
        domainLogger.trace(System.currentTimeMillis() - start, "创建知识条目",
                Map.of("knowledgeId", entry.getId().getValue(), "ownerId", ownerId, "title", entry.getTitle()));
        return ResultMapperAppAssembler.toKnowledgeResult(entry, skillIds);
    }

    @Override
    public KnowledgeAppDto update(UpdateKnowledgeAppDto command, String ownerId) {
        long start = System.currentTimeMillis();
        KnowledgeEntryDomainAggregate entry = requireOwnedKnowledge(command.getId(), ownerId);
        entry.setTitle(command.getTitle());
        entry.setSummary(command.getSummary());
        entry.setBody(command.getBody());
        entry.setBodyFormat(command.getBodyFormat());
        entry.setSkillIds(command.getSkillIds());
        List<String> skillIds = entry.getSkillIds();
        requireSkillsExist(skillIds);
        entry = knowledgeEntryRepository.save(entry);
        knowledgeEntryRepository.replaceKnowledgeSkills(entry.getId().getValue(), skillIds);
        domainLogger.trace(System.currentTimeMillis() - start, "更新知识条目",
                Map.of("knowledgeId", entry.getId().getValue(), "ownerId", ownerId, "title", entry.getTitle()));
        return ResultMapperAppAssembler.toKnowledgeResult(entry, skillIds);
    }

    @Override
    public void delete(String id, String ownerId) {
        long start = System.currentTimeMillis();
        KnowledgeEntryDomainAggregate entry = requireOwnedKnowledge(id, ownerId);
        knowledgeEntryRepository.deleteRelationsByKnowledgeId(entry.getId().getValue());
        knowledgeEntryRepository.deleteById(entry.getId());
        domainLogger.trace(System.currentTimeMillis() - start, "删除知识条目",
                Map.of("knowledgeId", entry.getId().getValue(), "ownerId", ownerId));
    }

    @Override
    public List<KnowledgeAppDto> list(String keyword, String skillId, String ownerId) {
        List<KnowledgeEntryDomainAggregate> entries = knowledgeEntryRepository.findByOwner(ownerId, keyword, skillId);
        List<String> knowledgeIds = entries.stream().map(entry -> entry.getId().getValue()).toList();
        Map<String, List<String>> skillIndex = knowledgeEntryRepository.skillIdsByKnowledgeIds(knowledgeIds);
        return entries.stream().map(entry -> ResultMapperAppAssembler.toKnowledgeResult(entry,
                skillIndex.getOrDefault(entry.getId().getValue(), List.of()))).toList();
    }

    private KnowledgeEntryDomainAggregate requireOwnedKnowledge(String id, String ownerId) {
        KnowledgeEntryDomainAggregate entry = knowledgeEntryRepository.findById(new KnowledgeEntryIdDomainValueObj(id))
                .orElseThrow(() -> new KnowledgeEntryNotFoundExceptionDomainException(id));
        if (!entry.getOwnerId().equals(ownerId)) {
            throw new KnowledgeEntryNotFoundExceptionDomainException(id);
        }
        return entry;
    }

    private void requireSkillsExist(List<String> skillIds) {
        if (skillIds.isEmpty()) {
            return;
        }
        Set<String> found = skillRepository.findByIds(skillIds.stream().map(SkillIdDomainValueObj::new).toList())
                .stream().map(skill -> skill.getId().getValue()).collect(Collectors.toSet());
        for (String skillId : skillIds) {
            if (!found.contains(skillId)) {
                throw new SkillNotFoundExceptionDomainException(skillId);
            }
        }
    }

}
