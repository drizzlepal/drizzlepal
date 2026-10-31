package com.drizzlepal.domains.medgo.staffing.application.service;

import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.medgo.staffing.application.dto.CreateDepartmentAppDto;
import com.drizzlepal.domains.medgo.staffing.application.dto.CreateDoctorAppDto;
import com.drizzlepal.domains.medgo.staffing.application.dto.UpdateDepartmentAppDto;
import com.drizzlepal.domains.medgo.staffing.application.dto.UpdateDoctorAppDto;
import com.drizzlepal.domains.medgo.staffing.application.dto.DepartmentAppDto;
import com.drizzlepal.domains.medgo.staffing.application.dto.DoctorAppDto;
import com.drizzlepal.domains.medgo.staffing.domain.model.enums.DoctorTitleDomainEnum;
import com.drizzlepal.domains.common.application.service.ApplicationService;

/** 科室与医生管理服务（后台管理端）。 */
public interface StaffingAdminAppService extends ApplicationService {

    PageResult<DepartmentAppDto> listDepartments(int page, int size);

    DepartmentAppDto createDepartment(CreateDepartmentAppDto command);

    DepartmentAppDto updateDepartment(UpdateDepartmentAppDto command);

    void deleteDepartment(String departmentId);

    PageResult<DoctorAppDto> listDoctors(String deptId, String keyword, DoctorTitleDomainEnum title, int page,
            int size);

    DoctorAppDto createDoctor(CreateDoctorAppDto command);

    DoctorAppDto updateDoctor(UpdateDoctorAppDto command);

    void deleteDoctor(String doctorId);

    DoctorAppDto setDoctorAccepting(String doctorId, boolean accepting);

}