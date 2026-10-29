package com.drizzlepal.domains.medgo.staffing.application.assembler;

import com.drizzlepal.domains.medgo.staffing.application.dto.DepartmentResult;
import com.drizzlepal.domains.medgo.staffing.domain.model.aggregate.Department;

public class DepartmentAssember {

    public DepartmentResult toResult(Department dataObject) {
        return new DepartmentResult(dataObject.getId().getValue(), dataObject.getName(), dataObject.getAlias(),
                dataObject.getDescription(), dataObject.getSort());
    }

}
