package com.drizzlepal.domains.resume.application.support;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.drizzlepal.domains.resume.domain.model.aggregate.ResumeTemplateDomainAggregate;
import com.drizzlepal.domains.resume.domain.model.valueobject.ResumeTemplateIdDomainValueObj;
import com.drizzlepal.domains.resume.domain.repository.ResumeTemplateRepositoryDomainRepository;

/** 内存替身简历模板仓储：供应用层单测使用（不落库）。 */
public class InMemoryResumeTemplateRepository implements ResumeTemplateRepositoryDomainRepository {

    private final Map<String, ResumeTemplateDomainAggregate> templates = new LinkedHashMap<>();

    @Override
    public ResumeTemplateDomainAggregate save(ResumeTemplateDomainAggregate template) {
        LocalDateTime now = LocalDateTime.now();
        if (template.getCreatedAt() == null) {
            template.setCreatedAt(now);
        }
        template.setUpdatedAt(now);
        templates.put(template.getId().getValue(), template);
        return template;
    }

    @Override
    public Optional<ResumeTemplateDomainAggregate> findById(ResumeTemplateIdDomainValueObj id) {
        return Optional.ofNullable(templates.get(id.getValue()));
    }

    @Override
    public List<ResumeTemplateDomainAggregate> findByIds(List<ResumeTemplateIdDomainValueObj> ids) {
        List<String> values = ids.stream().map(ResumeTemplateIdDomainValueObj::getValue).toList();
        return templates.values().stream().filter(template -> values.contains(template.getId().getValue())).toList();
    }

    @Override
    public List<ResumeTemplateDomainAggregate> findAll(String ownerId) {
        List<ResumeTemplateDomainAggregate> builtin = templates.values().stream()
                .filter(ResumeTemplateDomainAggregate::isBuiltin).toList();
        List<ResumeTemplateDomainAggregate> owned = templates.values().stream()
                .filter(template -> !template.isBuiltin())
                .filter(template -> ownerId == null || ownerId.equals(template.getOwnerId())).toList();
        List<ResumeTemplateDomainAggregate> result = new ArrayList<>(builtin);
        result.addAll(owned);
        return result;
    }

    @Override
    public void deleteById(ResumeTemplateIdDomainValueObj id) {
        templates.remove(id.getValue());
    }

}
