package com.drizzlepal.domains.resume.application.support;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.resume.domain.model.aggregate.ResumeDomainAggregate;
import com.drizzlepal.domains.resume.domain.model.valueobject.ResumeIdDomainValueObj;
import com.drizzlepal.domains.resume.domain.repository.ResumeRepositoryDomainRepository;

/** 内存替身简历仓储：供应用层单测使用（不落库）。 */
public class InMemoryResumeRepository implements ResumeRepositoryDomainRepository {

    private final Map<String, ResumeDomainAggregate> resumes = new LinkedHashMap<>();

    private final Map<String, List<String>> skillIndex = new HashMap<>();

    private final Map<String, List<String>> projectIndex = new HashMap<>();

    @Override
    public ResumeDomainAggregate save(ResumeDomainAggregate resume) {
        LocalDateTime now = LocalDateTime.now();
        if (resume.getCreatedAt() == null) {
            resume.setCreatedAt(now);
        }
        resume.setUpdatedAt(now);
        resumes.put(resume.getId().getValue(), resume);
        skillIndex.putIfAbsent(resume.getId().getValue(), new ArrayList<>(resume.getSkillIds()));
        projectIndex.putIfAbsent(resume.getId().getValue(), new ArrayList<>(resume.getProjectIds()));
        return resume;
    }

    @Override
    public Optional<ResumeDomainAggregate> findById(ResumeIdDomainValueObj id) {
        return Optional.ofNullable(resumes.get(id.getValue()));
    }

    @Override
    public void deleteById(ResumeIdDomainValueObj id) {
        resumes.remove(id.getValue());
    }

    @Override
    public PageResult<ResumeDomainAggregate> findPage(String ownerId, String keyword, String status, int page,
            int size) {
        List<ResumeDomainAggregate> matched = resumes.values().stream()
                .filter(resume -> resume.getOwnerId().equals(ownerId))
                .filter(resume -> keyword == null || keyword.isBlank() || resume.getName().contains(keyword)
                        || (resume.getTargetPosition() != null && resume.getTargetPosition().contains(keyword)))
                .filter(resume -> status == null || status.isBlank() || resume.getStatus().name().equals(status))
                .toList();
        int from = Math.max(0, (page - 1) * size);
        int to = Math.min(matched.size(), from + size);
        List<ResumeDomainAggregate> records = from >= matched.size() ? List.of() : matched.subList(from, to);
        return new PageResult<>(records, matched.size(), page, size);
    }

    @Override
    public List<String> resumeSkillIds(String resumeId) {
        return List.copyOf(skillIndex.getOrDefault(resumeId, List.of()));
    }

    @Override
    public List<String> resumeProjectIds(String resumeId) {
        return List.copyOf(projectIndex.getOrDefault(resumeId, List.of()));
    }

    @Override
    public Map<String, List<String>> skillIdsByResumeIds(List<String> resumeIds) {
        Map<String, List<String>> result = new HashMap<>();
        for (String resumeId : resumeIds) {
            List<String> skillIds = skillIndex.get(resumeId);
            if (skillIds != null) {
                result.put(resumeId, List.copyOf(skillIds));
            }
        }
        return result;
    }

    @Override
    public Map<String, List<String>> projectIdsByResumeIds(List<String> resumeIds) {
        Map<String, List<String>> result = new HashMap<>();
        for (String resumeId : resumeIds) {
            List<String> projectIds = projectIndex.get(resumeId);
            if (projectIds != null) {
                result.put(resumeId, List.copyOf(projectIds));
            }
        }
        return result;
    }

    @Override
    public void replaceSkills(String resumeId, List<String> skillIds) {
        skillIndex.put(resumeId, new ArrayList<>(skillIds));
    }

    @Override
    public void replaceProjects(String resumeId, List<String> projectIds) {
        projectIndex.put(resumeId, new ArrayList<>(projectIds));
    }

    @Override
    public void deleteRelationsByResumeId(String resumeId) {
        skillIndex.remove(resumeId);
        projectIndex.remove(resumeId);
    }

    /** 当前存储的全部简历（测试断言用）。 */
    public List<ResumeDomainAggregate> all() {
        return new ArrayList<>(resumes.values());
    }

}
