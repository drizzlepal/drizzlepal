package com.drizzlepal.domains.medgo.staffing.application.assembler;

import com.drizzlepal.domains.medgo.staffing.application.dto.DepartmentAppDto;
import com.drizzlepal.domains.medgo.staffing.domain.model.aggregate.DepartmentDomainAggregate;
import com.drizzlepal.domains.common.application.assembler.ApplicationAssembler;

public class DepartmentAppAssembler implements ApplicationAssembler {

    /** 转换为应用层DTO。 */
    public DepartmentAppDto toResult(DepartmentDomainAggregate dataObject) {
        return new DepartmentAppDto(dataObject.getId().getValue(), dataObject.getName(), dataObject.getAlias(),
                dataObject.getDescription(), dataObject.getSort());
    }

}
