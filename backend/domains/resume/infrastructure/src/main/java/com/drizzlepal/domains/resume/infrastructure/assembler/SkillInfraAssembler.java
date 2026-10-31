package com.drizzlepal.domains.resume.infrastructure.assembler;

import java.util.List;

import org.springframework.stereotype.Component;

import com.drizzlepal.domains.common.infrastructure.assembler.InfrastructureAssembler;
import com.drizzlepal.domains.resume.domain.model.aggregate.SkillDomainAggregate;
import com.drizzlepal.domains.resume.domain.model.valueobject.SkillIdDomainValueObj;
import com.drizzlepal.domains.resume.infrastructure.persistence.dataobject.SkillInfraDataObj;

/** 技能装配器：技能数据对象与领域对象互转。 */
@Component
public class SkillInfraAssembler implements InfrastructureAssembler {

    /**
     * 将技能数据对象转换为领域对象（不带知识关联）。
     *
     * @param dataObject
     *        技能数据对象
     * @return 技能领域对象
     */
    public SkillDomainAggregate toDomain(SkillInfraDataObj dataObject) {
        return toDomain(dataObject, List.of());
    }

    /**
     * 将技能数据对象转换为领域对象并绑定知识条目。
     *
     * @param dataObject
     *        技能数据对象
     * @param knowledgeIds
     *        知识条目标识列表
     * @return 技能领域对象
     */
    public SkillDomainAggregate toDomain(SkillInfraDataObj dataObject, List<String> knowledgeIds) {
        if (dataObject == null) {
            return null;
        }
        SkillDomainAggregate skill = new SkillDomainAggregate(new SkillIdDomainValueObj(dataObject.getId()),
                dataObject.getOwnerId(), dataObject.getName(), dataObject.getCategory(), dataObject.getProficiency(),
                dataObject.getYears(), dataObject.getDescription(), knowledgeIds);
        skill.setCreatedAt(dataObject.getCreatedAt());
        skill.setUpdatedAt(dataObject.getUpdatedAt());
        skill.setCreatedBy(dataObject.getCreatedBy());
        skill.setUpdatedBy(dataObject.getUpdatedBy());
        skill.setDeleted(Boolean.TRUE.equals(dataObject.getDeleted()));
        skill.setDeletedBy(dataObject.getDeletedBy());
        skill.setDeletedAt(dataObject.getDeletedAt());
        return skill;
    }

    /**
     * 将技能领域对象转换为数据对象。
     *
     * @param skill
     *        技能领域对象
     * @return 技能数据对象
     */
    public SkillInfraDataObj toDataObject(SkillDomainAggregate skill) {
        SkillInfraDataObj dataObject = new SkillInfraDataObj();
        dataObject.setId(skill.getId().getValue());
        dataObject.setOwnerId(skill.getOwnerId());
        dataObject.setName(skill.getName());
        dataObject.setCategory(skill.getCategory());
        dataObject.setProficiency(skill.getProficiency());
        dataObject.setYears(skill.getYears());
        dataObject.setDescription(skill.getDescription());
        return dataObject;
    }

}
