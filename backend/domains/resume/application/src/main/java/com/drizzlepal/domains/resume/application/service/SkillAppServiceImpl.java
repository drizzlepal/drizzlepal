package com.drizzlepal.domains.resume.application.service;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import com.drizzlepal.domains.common.domain.port.DomainLogger;
import com.drizzlepal.domains.resume.application.dto.CreateSkillAppDto;
import com.drizzlepal.domains.resume.application.assembler.ResultMapperAppAssembler;
import com.drizzlepal.domains.resume.application.dto.SkillAppDto;
import com.drizzlepal.domains.resume.application.dto.UpdateSkillAppDto;
import com.drizzlepal.domains.resume.domain.exception.KnowledgeEntryNotFoundExceptionDomainException;
import com.drizzlepal.domains.resume.domain.exception.SkillNotFoundExceptionDomainException;
import com.drizzlepal.domains.resume.domain.model.aggregate.SkillDomainAggregate;
import com.drizzlepal.domains.resume.domain.model.valueobject.KnowledgeEntryIdDomainValueObj;
import com.drizzlepal.domains.resume.domain.model.valueobject.SkillIdDomainValueObj;
import com.drizzlepal.domains.resume.domain.repository.KnowledgeEntryRepositoryDomainRepository;
import com.drizzlepal.domains.resume.domain.repository.SkillRepositoryDomainRepository;
import com.drizzlepal.domains.common.application.service.ApplicationService;

/** 技能应用服务实现：技能 CRUD、列表/详情与知识关联替换。 */
public class SkillAppServiceImpl implements SkillAppService, ApplicationService {

    /** 技能仓储。 */
    private final SkillRepositoryDomainRepository skillRepository;

    /** 知识条目仓储。 */
    private final KnowledgeEntryRepositoryDomainRepository knowledgeEntryRepository;

    /** 领域日志。 */
    private final DomainLogger domainLogger;

    /**
     * 构造技能应用服务。
     *
     * @param skillRepository          技能仓储
     * @param knowledgeEntryRepository 知识条目仓储
     * @param domainLogger             领域日志
     */
    public SkillAppServiceImpl(SkillRepositoryDomainRepository skillRepository,
            KnowledgeEntryRepositoryDomainRepository knowledgeEntryRepository, DomainLogger domainLogger) {
        this.skillRepository = skillRepository;
        this.knowledgeEntryRepository = knowledgeEntryRepository;
        this.domainLogger = domainLogger;
    }

    @Override
    public SkillAppDto create(CreateSkillAppDto command, String ownerId) {
        long start = System.currentTimeMillis();
        SkillDomainAggregate skill = new SkillDomainAggregate(new SkillIdDomainValueObj(UUID.randomUUID().toString()),
                ownerId, command.getName(), command.getCategory(), command.getProficiency(), command.getYears(),
                command.getDescription(), List.of());
        skill = skillRepository.save(skill);
        domainLogger.trace(System.currentTimeMillis() - start, "创建技能",
                Map.of("skillId", skill.getId().getValue(), "ownerId", ownerId, "name", skill.getName()));
        return ResultMapperAppAssembler.toSkillResult(skill, List.of());
    }

    @Override
    public SkillAppDto update(UpdateSkillAppDto command, String ownerId) {
        long start = System.currentTimeMillis();
        SkillDomainAggregate skill = requireOwnedSkill(command.getId(), ownerId);
        skill.setName(command.getName());
        skill.setCategory(command.getCategory());
        skill.setProficiency(command.getProficiency());
        skill.setYears(command.getYears());
        skill.setDescription(command.getDescription());
        skill = skillRepository.save(skill);
        domainLogger.trace(System.currentTimeMillis() - start, "更新技能",
                Map.of("skillId", skill.getId().getValue(), "ownerId", ownerId, "name", skill.getName()));
        return ResultMapperAppAssembler.toSkillResult(skill,
                skillRepository.skillKnowledgeIds(skill.getId().getValue()));
    }

    @Override
    public void delete(String id, String ownerId) {
        long start = System.currentTimeMillis();
        SkillDomainAggregate skill = requireOwnedSkill(id, ownerId);
        skillRepository.deleteRelationsBySkillId(skill.getId().getValue());
        skillRepository.deleteById(skill.getId());
        domainLogger.trace(System.currentTimeMillis() - start, "删除技能",
                Map.of("skillId", skill.getId().getValue(), "ownerId", ownerId));
    }

    @Override
    public List<SkillAppDto> list(String keyword, String category, String ownerId) {
        List<SkillDomainAggregate> skills = skillRepository.findByOwner(ownerId, keyword, category);
        List<String> skillIds = skills.stream().map(skill -> skill.getId().getValue()).toList();
        Map<String, List<String>> knowledgeIndex = skillRepository.knowledgeIdsBySkillIds(skillIds);
        return skills.stream().map(skill -> ResultMapperAppAssembler.toSkillResult(skill,
                knowledgeIndex.getOrDefault(skill.getId().getValue(), List.of()))).toList();
    }

    @Override
    public SkillAppDto findById(String id, String ownerId) {
        SkillDomainAggregate skill = requireOwnedSkill(id, ownerId);
        return ResultMapperAppAssembler.toSkillResult(skill, skillRepository.skillKnowledgeIds(id));
    }

    @Override
    public void replaceKnowledge(String skillId, List<String> knowledgeIds, String ownerId) {
        long start = System.currentTimeMillis();
        SkillDomainAggregate skill = requireOwnedSkill(skillId, ownerId);
        skill.setKnowledgeIds(knowledgeIds);
        List<String> normalized = skill.getKnowledgeIds();
        requireKnowledgeExist(normalized);
        skillRepository.replaceKnowledge(skillId, normalized);
        domainLogger.trace(System.currentTimeMillis() - start, "替换技能知识关联",
                Map.of("skillId", skillId, "knowledgeCount", normalized.size()));
    }

    private SkillDomainAggregate requireOwnedSkill(String id, String ownerId) {
        SkillDomainAggregate skill = skillRepository.findById(new SkillIdDomainValueObj(id))
                .orElseThrow(() -> new SkillNotFoundExceptionDomainException(id));
        if (!skill.getOwnerId().equals(ownerId)) {
            throw new SkillNotFoundExceptionDomainException(id);
        }
        return skill;
    }

    private void requireKnowledgeExist(List<String> knowledgeIds) {
        if (knowledgeIds.isEmpty()) {
            return;
        }
        Set<String> found = knowledgeEntryRepository
                .findByIds(knowledgeIds.stream().map(KnowledgeEntryIdDomainValueObj::new).toList()).stream()
                .map(entry -> entry.getId().getValue()).collect(Collectors.toSet());
        for (String knowledgeId : knowledgeIds) {
            if (!found.contains(knowledgeId)) {
                throw new KnowledgeEntryNotFoundExceptionDomainException(knowledgeId);
            }
        }
    }

}
