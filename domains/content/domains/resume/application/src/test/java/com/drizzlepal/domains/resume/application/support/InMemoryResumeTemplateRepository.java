package com.drizzlepal.domains.resume.application.support;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.drizzlepal.domains.resume.domain.model.aggregate.ResumeTemplate;
import com.drizzlepal.domains.resume.domain.model.valueobject.ResumeTemplateId;
import com.drizzlepal.domains.resume.domain.repository.ResumeTemplateRepository;

/** 内存替身简历模板仓储：供应用层单测使用（不落库）。 */
public class InMemoryResumeTemplateRepository implements ResumeTemplateRepository {

    private final Map<String, ResumeTemplate> templates = new LinkedHashMap<>();

    @Override
    public ResumeTemplate save(ResumeTemplate template) {
        LocalDateTime now = LocalDateTime.now();
        if (template.getCreatedAt() == null) {
            template.setCreatedAt(now);
        }
        template.setUpdatedAt(now);
        templates.put(template.getId().getValue(), template);
        return template;
    }

    @Override
    public Optional<ResumeTemplate> findById(ResumeTemplateId id) {
        return Optional.ofNullable(templates.get(id.getValue()));
    }

    @Override
    public List<ResumeTemplate> findByIds(List<ResumeTemplateId> ids) {
        List<String> values = ids.stream().map(ResumeTemplateId::getValue).toList();
        return templates.values().stream().filter(template -> values.contains(template.getId().getValue())).toList();
    }

    @Override
    public List<ResumeTemplate> findAll(String ownerId) {
        List<ResumeTemplate> builtin = templates.values().stream().filter(ResumeTemplate::isBuiltin).toList();
        List<ResumeTemplate> owned = templates.values().stream().filter(template -> !template.isBuiltin())
                .filter(template -> ownerId == null || ownerId.equals(template.getOwnerId())).toList();
        List<ResumeTemplate> result = new ArrayList<>(builtin);
        result.addAll(owned);
        return result;
    }

    @Override
    public void deleteById(ResumeTemplateId id) {
        templates.remove(id.getValue());
    }

}
