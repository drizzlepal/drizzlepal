package com.drizzlepal.domains.resume.application;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import com.drizzlepal.domains.common.application.service.AbstractApplicationService;
import com.drizzlepal.domains.common.domain.port.DomainLogger;
import com.drizzlepal.domains.resume.application.command.CreateSkillCommand;
import com.drizzlepal.domains.resume.application.command.UpdateSkillCommand;
import com.drizzlepal.domains.resume.application.result.ResultMapper;
import com.drizzlepal.domains.resume.application.result.SkillResult;
import com.drizzlepal.domains.resume.domain.exception.KnowledgeEntryNotFoundException;
import com.drizzlepal.domains.resume.domain.exception.SkillNotFoundException;
import com.drizzlepal.domains.resume.domain.model.aggregate.Skill;
import com.drizzlepal.domains.resume.domain.model.valueobject.KnowledgeEntryId;
import com.drizzlepal.domains.resume.domain.model.valueobject.SkillId;
import com.drizzlepal.domains.resume.domain.repository.KnowledgeEntryRepository;
import com.drizzlepal.domains.resume.domain.repository.SkillRepository;

/** 技能应用服务实现：技能 CRUD、列表/详情与知识关联替换。 */
public class SkillServiceImpl extends AbstractApplicationService implements SkillService {

    private final SkillRepository skillRepository;

    private final KnowledgeEntryRepository knowledgeEntryRepository;

    private final DomainLogger domainLogger;

    /**
     * 构造技能应用服务。
     *
     * @param skillRepository
     *        技能仓储
     * @param knowledgeEntryRepository
     *        知识条目仓储
     * @param domainLogger
     *        领域日志
     */
    public SkillServiceImpl(SkillRepository skillRepository, KnowledgeEntryRepository knowledgeEntryRepository,
            DomainLogger domainLogger) {
        this.skillRepository = skillRepository;
        this.knowledgeEntryRepository = knowledgeEntryRepository;
        this.domainLogger = domainLogger;
    }

    @Override
    public SkillResult create(CreateSkillCommand command, String ownerId) {
        Skill skill = new Skill(new SkillId(UUID.randomUUID().toString()), ownerId, command.getName(),
                command.getCategory(), command.getProficiency(), command.getYears(), command.getDescription(),
                List.of());
        skill = skillRepository.save(skill);
        domainLogger.operation("创建技能 skillId={} ownerId={} name={}", skill.getId().getValue(), ownerId,
                skill.getName());
        return ResultMapper.toSkillResult(skill, List.of());
    }

    @Override
    public SkillResult update(UpdateSkillCommand command, String ownerId) {
        Skill skill = requireOwnedSkill(command.getId(), ownerId);
        skill.setName(command.getName());
        skill.setCategory(command.getCategory());
        skill.setProficiency(command.getProficiency());
        skill.setYears(command.getYears());
        skill.setDescription(command.getDescription());
        skill = skillRepository.save(skill);
        domainLogger.operation("更新技能 skillId={} ownerId={} name={}", skill.getId().getValue(), ownerId,
                skill.getName());
        return ResultMapper.toSkillResult(skill, skillRepository.skillKnowledgeIds(skill.getId().getValue()));
    }

    @Override
    public void delete(String id, String ownerId) {
        Skill skill = requireOwnedSkill(id, ownerId);
        skillRepository.deleteRelationsBySkillId(skill.getId().getValue());
        skillRepository.deleteById(skill.getId());
        domainLogger.operation("删除技能 skillId={} ownerId={}", skill.getId().getValue(), ownerId);
    }

    @Override
    public List<SkillResult> list(String keyword, String category, String ownerId) {
        List<Skill> skills = skillRepository.findByOwner(ownerId, keyword, category);
        List<String> skillIds = skills.stream().map(skill -> skill.getId().getValue()).toList();
        Map<String, List<String>> knowledgeIndex = skillRepository.knowledgeIdsBySkillIds(skillIds);
        return skills.stream()
                .map(skill -> ResultMapper.toSkillResult(skill,
                        knowledgeIndex.getOrDefault(skill.getId().getValue(), List.of())))
                .toList();
    }

    @Override
    public SkillResult findById(String id, String ownerId) {
        Skill skill = requireOwnedSkill(id, ownerId);
        return ResultMapper.toSkillResult(skill, skillRepository.skillKnowledgeIds(id));
    }

    @Override
    public void replaceKnowledge(String skillId, List<String> knowledgeIds, String ownerId) {
        Skill skill = requireOwnedSkill(skillId, ownerId);
        skill.setKnowledgeIds(knowledgeIds);
        List<String> normalized = skill.getKnowledgeIds();
        requireKnowledgeExist(normalized);
        skillRepository.replaceKnowledge(skillId, normalized);
        domainLogger.operation("替换技能知识关联 skillId={} knowledgeCount={}", skillId, normalized.size());
    }

    private Skill requireOwnedSkill(String id, String ownerId) {
        Skill skill = skillRepository.findById(new SkillId(id))
                .orElseThrow(() -> new SkillNotFoundException(id));
        if (!skill.getOwnerId().equals(ownerId)) {
            throw new SkillNotFoundException(id);
        }
        return skill;
    }

    private void requireKnowledgeExist(List<String> knowledgeIds) {
        if (knowledgeIds.isEmpty()) {
            return;
        }
        Set<String> found = knowledgeEntryRepository
                .findByIds(knowledgeIds.stream().map(KnowledgeEntryId::new).toList()).stream()
                .map(entry -> entry.getId().getValue()).collect(Collectors.toSet());
        for (String knowledgeId : knowledgeIds) {
            if (!found.contains(knowledgeId)) {
                throw new KnowledgeEntryNotFoundException(knowledgeId);
            }
        }
    }

}
