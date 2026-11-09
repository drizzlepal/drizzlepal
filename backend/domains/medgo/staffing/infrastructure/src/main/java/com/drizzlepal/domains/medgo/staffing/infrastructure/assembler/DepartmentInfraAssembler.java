package com.drizzlepal.domains.medgo.staffing.infrastructure.assembler;

import org.springframework.stereotype.Component;

import com.drizzlepal.domains.common.infrastructure.assembler.InfrastructureAssembler;
import com.drizzlepal.domains.medgo.staffing.application.dto.DepartmentAppDto;
import com.drizzlepal.domains.medgo.staffing.domain.model.aggregate.DepartmentDomainAggregate;
import com.drizzlepal.domains.medgo.staffing.domain.model.valueobject.DepartmentIdDomainValueObj;
import com.drizzlepal.domains.medgo.staffing.infrastructure.controller.response.DepartmentInfraResult;
import com.drizzlepal.domains.medgo.staffing.infrastructure.persistence.dataobject.DepartmentInfraDataObj;

/** 科室装配器。 */
@Component
public class DepartmentInfraAssembler implements InfrastructureAssembler {

    /**
     * 数据对象转领域聚合。
     *
     * @param dataObject
     *        科室数据对象
     * @return 科室领域聚合，入参为空时返回 null
     */
    public DepartmentDomainAggregate toDomain(DepartmentInfraDataObj dataObject) {
        if (dataObject == null) {
            return null;
        }
        DepartmentDomainAggregate department = new DepartmentDomainAggregate(
                new DepartmentIdDomainValueObj(dataObject.getId()), dataObject.getName(), dataObject.getAlias(),
                dataObject.getDescription(), dataObject.getSort() == null ? 0 : dataObject.getSort());
        department.setCreatedBy(dataObject.getCreatedBy());
        department.setUpdatedBy(dataObject.getUpdatedBy());
        department.setDeleted(Boolean.TRUE.equals(dataObject.getDeleted()));
        department.setDeletedBy(dataObject.getDeletedBy());
        department.setCreatedAt(dataObject.getCreatedAt());
        department.setUpdatedAt(dataObject.getUpdatedAt());
        department.setDeletedAt(dataObject.getDeletedAt());
        return department;
    }

    /**
     * 领域聚合转数据对象。
     *
     * @param department
     *        科室领域聚合
     * @return 科室数据对象
     */
    public DepartmentInfraDataObj toDataObject(DepartmentDomainAggregate department) {
        DepartmentInfraDataObj dataObject = new DepartmentInfraDataObj();
        dataObject.setId(department.getId().getValue());
        dataObject.setName(department.getName());
        dataObject.setAlias(department.getAlias());
        dataObject.setDescription(department.getDescription());
        dataObject.setSort(department.getSort());
        return dataObject;
    }

    /**
     * 领域聚合转查询结果。
     *
     * @param department
     *        科室领域聚合
     * @return 科室查询结果
     */
    public DepartmentAppDto toResult(DepartmentDomainAggregate department) {
        return new DepartmentAppDto(department.getId().getValue(), department.getName(), department.getAlias(),
                department.getDescription(), department.getSort());
    }

    /**
     * 数据对象转查询结果。
     *
     * @param dataObject
     *        科室数据对象
     * @return 科室查询结果
     */
    public DepartmentAppDto toResult(DepartmentInfraDataObj dataObject) {
        return new DepartmentAppDto(dataObject.getId(), dataObject.getName(), dataObject.getAlias(),
                dataObject.getDescription(), dataObject.getSort() == null ? 0 : dataObject.getSort());
    }

    /** 转换为响应。 */
    public DepartmentInfraResult toResponse(DepartmentAppDto result) {
        return new DepartmentInfraResult(result.getId(), result.getName(), result.getAlias(), result.getDescription(),
                result.getSort());
    }

}