package com.drizzlepal.domains.medgo.staffing.infrastructure.assembler;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.medgo.staffing.domain.model.aggregate.DepartmentDomainAggregate;
import com.drizzlepal.domains.medgo.staffing.domain.model.valueobject.DepartmentIdDomainValueObj;
import com.drizzlepal.domains.medgo.staffing.infrastructure.controller.response.DepartmentInfraResult;
import com.drizzlepal.domains.medgo.staffing.infrastructure.persistence.dataobject.DepartmentInfraDataObj;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class DepartmentInfraAssemblerTest {

    @Test
    void shouldReturnNullWhenToDomainDataObjectIsNull() {
        DepartmentInfraAssembler assembler = new DepartmentInfraAssembler();
        TestIo.input("dataObject", null);
        TestIo.output("domain", assembler.toDomain(null));
        assertNull(assembler.toDomain(null));
    }

    @Test
    void shouldToDomain() {
        DepartmentInfraAssembler assembler = new DepartmentInfraAssembler();
        DepartmentInfraDataObj dataObject = new DepartmentInfraDataObj();
        dataObject.setId("dept-1");
        dataObject.setName("心内科");
        dataObject.setAlias("心内");
        dataObject.setDescription("心血管内科");
        dataObject.setSort(null);
        TestIo.input("id", "dept-1");
        TestIo.input("name", "心内科");
        DepartmentDomainAggregate domain = assembler.toDomain(dataObject);
        TestIo.output("sort", domain.getSort());
        assertEquals("dept-1", domain.getId().getValue());
        assertEquals("心内科", domain.getName());
        assertEquals("心内", domain.getAlias());
        assertEquals("心血管内科", domain.getDescription());
        assertEquals(0, domain.getSort());
        assertNull(domain.getDeletedBy());
    }

    @Test
    void shouldToDataObject() {
        DepartmentInfraAssembler assembler = new DepartmentInfraAssembler();
        DepartmentDomainAggregate department = new DepartmentDomainAggregate(
                new DepartmentIdDomainValueObj("dept-1"), "心内科", "心内", "心血管内科", 3);
        TestIo.input("id", "dept-1");
        TestIo.input("sort", 3);
        DepartmentInfraDataObj dataObject = assembler.toDataObject(department);
        TestIo.output("name", dataObject.getName());
        assertEquals("dept-1", dataObject.getId());
        assertEquals("心内科", dataObject.getName());
        assertEquals(3, dataObject.getSort());
    }

    @Test
    void shouldToResult() {
        DepartmentInfraAssembler assembler = new DepartmentInfraAssembler();
        DepartmentDomainAggregate department = new DepartmentDomainAggregate(
                new DepartmentIdDomainValueObj("dept-1"), "心内科", "心内", "心血管内科", 3);
        TestIo.input("id", "dept-1");
        com.drizzlepal.domains.medgo.staffing.application.dto.DepartmentAppDto result = assembler.toResult(department);
        TestIo.output("name", result.getName());
        assertEquals("dept-1", result.getId());
        assertEquals("心内科", result.getName());
        assertEquals(3, result.getSort());
    }

    @Test
    void shouldToResultFromDataObjectWithNullAndNonNullSort() {
        DepartmentInfraAssembler assembler = new DepartmentInfraAssembler();
        DepartmentInfraDataObj nullSort = new DepartmentInfraDataObj();
        nullSort.setId("dept-1");
        nullSort.setName("心内科");
        nullSort.setSort(null);
        com.drizzlepal.domains.medgo.staffing.application.dto.DepartmentAppDto r1 = assembler.toResult(nullSort);
        TestIo.input("sort", null);
        TestIo.output("sort", r1.getSort());
        assertEquals(0, r1.getSort());
        DepartmentInfraDataObj nonNullSort = new DepartmentInfraDataObj();
        nonNullSort.setId("dept-2");
        nonNullSort.setName("外科");
        nonNullSort.setSort(7);
        com.drizzlepal.domains.medgo.staffing.application.dto.DepartmentAppDto r2 = assembler.toResult(nonNullSort);
        TestIo.input("sort", 7);
        TestIo.output("sort", r2.getSort());
        assertEquals(7, r2.getSort());
    }

    @Test
    void shouldToResponse() {
        DepartmentInfraAssembler assembler = new DepartmentInfraAssembler();
        com.drizzlepal.domains.medgo.staffing.application.dto.DepartmentAppDto result =
                new com.drizzlepal.domains.medgo.staffing.application.dto.DepartmentAppDto("dept-1", "心内科",
                        "心内", "心血管内科", 3);
        TestIo.input("id", "dept-1");
        DepartmentInfraResult response = assembler.toResponse(result);
        TestIo.output("name", response.getName());
        assertEquals("dept-1", response.getId());
        assertEquals("心内科", response.getName());
        assertEquals(3, response.getSort());
    }

}
