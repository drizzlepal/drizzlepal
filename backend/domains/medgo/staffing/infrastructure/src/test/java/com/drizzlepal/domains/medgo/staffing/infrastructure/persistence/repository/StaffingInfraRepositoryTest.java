package com.drizzlepal.domains.medgo.staffing.infrastructure.persistence.repository;

import java.util.List;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.drizzlepal.commons.test.TestIo;

import java.util.Optional;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.medgo.shared.domain.exception.DoctorNotFoundDomainException;
import com.drizzlepal.domains.medgo.staffing.domain.model.aggregate.DepartmentDomainAggregate;
import com.drizzlepal.domains.medgo.staffing.domain.model.aggregate.DoctorDomainAggregate;
import com.drizzlepal.domains.medgo.staffing.domain.model.enums.DoctorTitleDomainEnum;
import com.drizzlepal.domains.medgo.staffing.domain.model.valueobject.DepartmentIdDomainValueObj;
import com.drizzlepal.domains.medgo.staffing.domain.model.valueobject.DoctorIdDomainValueObj;
import com.drizzlepal.domains.medgo.staffing.infrastructure.assembler.DepartmentInfraAssembler;
import com.drizzlepal.domains.medgo.staffing.infrastructure.assembler.DoctorInfraAssembler;
import com.drizzlepal.domains.medgo.staffing.infrastructure.persistence.dataobject.DepartmentInfraDataObj;
import com.drizzlepal.domains.medgo.staffing.infrastructure.persistence.dataobject.DoctorInfraDataObj;
import com.drizzlepal.domains.medgo.staffing.infrastructure.persistence.mapper.DepartmentInfraMapper;
import com.drizzlepal.domains.medgo.staffing.infrastructure.persistence.mapper.DoctorInfraMapper;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class StaffingInfraRepositoryTest {

    @Test
    void shouldListDepartments() {
        DepartmentInfraMapper departmentMapper = mock(DepartmentInfraMapper.class);
        DoctorInfraMapper doctorMapper = mock(DoctorInfraMapper.class);
        DepartmentInfraAssembler departmentAssembler = new DepartmentInfraAssembler();
        DoctorInfraAssembler doctorAssembler = new DoctorInfraAssembler();
        StaffingInfraRepository repository = new StaffingInfraRepository(departmentMapper, doctorMapper,
                departmentAssembler, doctorAssembler);
        DepartmentInfraDataObj dataObject = new DepartmentInfraDataObj();
        dataObject.setId("dept-1");
        dataObject.setName("心内科");
        dataObject.setAlias("心内");
        dataObject.setDescription("心血管内科");
        dataObject.setSort(1);
        Page<DepartmentInfraDataObj> page = new Page<>(1, 10);
        page.setRecords(List.of(dataObject));
        page.setTotal(1);
        when(departmentMapper.selectPage(any(), any())).thenReturn(page);
        TestIo.input("page", 1);
        TestIo.input("size", 10);
        PageResult<DepartmentDomainAggregate> result = repository.listDepartments(1, 10);
        TestIo.output("total", result.getTotal());
        assertEquals(1, result.getTotal());
        assertEquals(1, result.getRecords().size());
        assertEquals("dept-1", result.getRecords().get(0).getId().getValue());
        assertEquals("心内科", result.getRecords().get(0).getName());
    }

    @Test
    void shouldListDoctorsWithoutFilters() {
        DepartmentInfraMapper departmentMapper = mock(DepartmentInfraMapper.class);
        DoctorInfraMapper doctorMapper = mock(DoctorInfraMapper.class);
        DepartmentInfraAssembler departmentAssembler = new DepartmentInfraAssembler();
        DoctorInfraAssembler doctorAssembler = new DoctorInfraAssembler();
        StaffingInfraRepository repository = new StaffingInfraRepository(departmentMapper, doctorMapper,
                departmentAssembler, doctorAssembler);
        DoctorInfraDataObj dataObject = new DoctorInfraDataObj();
        dataObject.setId("doctor-1");
        dataObject.setDeptId("dept-1");
        dataObject.setName("张三");
        dataObject.setTitle("CHIEF");
        dataObject.setSkills("心内科");
        dataObject.setAccepting(Boolean.TRUE);
        Page<DoctorInfraDataObj> page = new Page<>(1, 10);
        page.setRecords(List.of(dataObject));
        page.setTotal(1);
        when(doctorMapper.selectPage(any(), any())).thenReturn(page);
        TestIo.input("deptId", null);
        TestIo.input("keyword", null);
        TestIo.input("title", null);
        PageResult<DoctorDomainAggregate> result = repository.listDoctors(null, null, null, 1, 10);
        TestIo.output("total", result.getTotal());
        assertEquals(1, result.getTotal());
        assertEquals(1, result.getRecords().size());
        assertEquals("张三", result.getRecords().get(0).getName());
    }

    @Test
    void shouldListDoctorsWithDeptIdAndKeywordAndTitle() {
        DepartmentInfraMapper departmentMapper = mock(DepartmentInfraMapper.class);
        DoctorInfraMapper doctorMapper = mock(DoctorInfraMapper.class);
        DepartmentInfraAssembler departmentAssembler = new DepartmentInfraAssembler();
        DoctorInfraAssembler doctorAssembler = new DoctorInfraAssembler();
        StaffingInfraRepository repository = new StaffingInfraRepository(departmentMapper, doctorMapper,
                departmentAssembler, doctorAssembler);
        DoctorInfraDataObj dataObject = new DoctorInfraDataObj();
        dataObject.setId("doctor-1");
        dataObject.setDeptId("dept-1");
        dataObject.setName("张三");
        dataObject.setTitle("RESIDENT");
        dataObject.setSkills("心内科");
        dataObject.setAccepting(Boolean.FALSE);
        Page<DoctorInfraDataObj> page = new Page<>(2, 20);
        page.setRecords(List.of(dataObject));
        page.setTotal(5);
        when(doctorMapper.selectPage(any(), any())).thenReturn(page);
        TestIo.input("deptId", "dept-1");
        TestIo.input("keyword", "张");
        TestIo.input("title", DoctorTitleDomainEnum.RESIDENT);
        PageResult<DoctorDomainAggregate> result = repository.listDoctors("dept-1", "张",
                DoctorTitleDomainEnum.RESIDENT, 2, 20);
        TestIo.output("total", result.getTotal());
        assertEquals(5, result.getTotal());
        assertEquals(DoctorTitleDomainEnum.RESIDENT, result.getRecords().get(0).getTitle());
    }

    @Test
    void shouldListDoctorsWithBlankFiltersTreatedAsEmpty() {
        DepartmentInfraMapper departmentMapper = mock(DepartmentInfraMapper.class);
        DoctorInfraMapper doctorMapper = mock(DoctorInfraMapper.class);
        DepartmentInfraAssembler departmentAssembler = new DepartmentInfraAssembler();
        DoctorInfraAssembler doctorAssembler = new DoctorInfraAssembler();
        StaffingInfraRepository repository = new StaffingInfraRepository(departmentMapper, doctorMapper,
                departmentAssembler, doctorAssembler);
        DoctorInfraDataObj dataObject = new DoctorInfraDataObj();
        dataObject.setId("doctor-1");
        dataObject.setDeptId("dept-1");
        dataObject.setName("张三");
        dataObject.setTitle("ATTENDING");
        dataObject.setSkills("心内科");
        dataObject.setAccepting(Boolean.TRUE);
        Page<DoctorInfraDataObj> page = new Page<>(1, 10);
        page.setRecords(List.of(dataObject));
        page.setTotal(1);
        when(doctorMapper.selectPage(any(), any())).thenReturn(page);
        TestIo.input("deptId", "");
        TestIo.input("keyword", "  ");
        PageResult<DoctorDomainAggregate> result = repository.listDoctors("", "  ", null, 1, 10);
        TestIo.output("total", result.getTotal());
        assertEquals(1, result.getTotal());
    }

    @Test
    void shouldGetDoctorWhenFound() {
        DepartmentInfraMapper departmentMapper = mock(DepartmentInfraMapper.class);
        DoctorInfraMapper doctorMapper = mock(DoctorInfraMapper.class);
        DepartmentInfraAssembler departmentAssembler = new DepartmentInfraAssembler();
        DoctorInfraAssembler doctorAssembler = new DoctorInfraAssembler();
        StaffingInfraRepository repository = new StaffingInfraRepository(departmentMapper, doctorMapper,
                departmentAssembler, doctorAssembler);
        DoctorInfraDataObj dataObject = new DoctorInfraDataObj();
        dataObject.setId("doctor-1");
        dataObject.setDeptId("dept-1");
        dataObject.setName("张三");
        dataObject.setTitle("CHIEF");
        dataObject.setSkills("心内科");
        dataObject.setAccepting(Boolean.TRUE);
        when(doctorMapper.selectOne(any())).thenReturn(dataObject);
        TestIo.input("doctorId", "doctor-1");
        DoctorDomainAggregate doctor = repository.getDoctor("doctor-1");
        TestIo.output("name", doctor.getName());
        assertEquals("doctor-1", doctor.getId().getValue());
        assertEquals("张三", doctor.getName());
        assertEquals(DoctorTitleDomainEnum.CHIEF, doctor.getTitle());
        assertTrue(doctor.isAccepting());
    }

    @Test
    void shouldThrowWhenGetDoctorNotFound() {
        DepartmentInfraMapper departmentMapper = mock(DepartmentInfraMapper.class);
        DoctorInfraMapper doctorMapper = mock(DoctorInfraMapper.class);
        DepartmentInfraAssembler departmentAssembler = new DepartmentInfraAssembler();
        DoctorInfraAssembler doctorAssembler = new DoctorInfraAssembler();
        StaffingInfraRepository repository = new StaffingInfraRepository(departmentMapper, doctorMapper,
                departmentAssembler, doctorAssembler);
        when(doctorMapper.selectOne(any())).thenReturn(null);
        TestIo.input("doctorId", "unknown");
        DoctorNotFoundDomainException ex = assertThrows(DoctorNotFoundDomainException.class,
                () -> repository.getDoctor("unknown"));
        TestIo.output("message", ex.getMessage());
        assertTrue(ex.getMessage().contains("unknown"));
    }

    @Test
    void shouldGetDepartmentName() {
        DepartmentInfraMapper departmentMapper = mock(DepartmentInfraMapper.class);
        DoctorInfraMapper doctorMapper = mock(DoctorInfraMapper.class);
        DepartmentInfraAssembler departmentAssembler = new DepartmentInfraAssembler();
        DoctorInfraAssembler doctorAssembler = new DoctorInfraAssembler();
        StaffingInfraRepository repository = new StaffingInfraRepository(departmentMapper, doctorMapper,
                departmentAssembler, doctorAssembler);
        DepartmentInfraDataObj dataObject = new DepartmentInfraDataObj();
        dataObject.setId("dept-1");
        dataObject.setName("心内科");
        when(departmentMapper.selectOne(any())).thenReturn(dataObject);
        TestIo.input("deptId", "dept-1");
        Optional<String> name = repository.getDepartmentName("dept-1");
        TestIo.output("departmentName", name);
        assertEquals("心内科", name.orElse(null));
    }

    @Test
    void shouldGetEmptyDepartmentNameWhenNullOrBlankOrNotFound() {
        DepartmentInfraMapper departmentMapper = mock(DepartmentInfraMapper.class);
        DoctorInfraMapper doctorMapper = mock(DoctorInfraMapper.class);
        DepartmentInfraAssembler departmentAssembler = new DepartmentInfraAssembler();
        DoctorInfraAssembler doctorAssembler = new DoctorInfraAssembler();
        StaffingInfraRepository repository = new StaffingInfraRepository(departmentMapper, doctorMapper,
                departmentAssembler, doctorAssembler);
        when(departmentMapper.selectOne(any())).thenReturn(null);
        TestIo.input("deptId", null);
        TestIo.output("departmentName", repository.getDepartmentName(null));
        assertTrue(repository.getDepartmentName(null).isEmpty());
        assertTrue(repository.getDepartmentName("").isEmpty());
        assertTrue(repository.getDepartmentName("   ").isEmpty());
        assertTrue(repository.getDepartmentName("unknown").isEmpty());
    }

}
