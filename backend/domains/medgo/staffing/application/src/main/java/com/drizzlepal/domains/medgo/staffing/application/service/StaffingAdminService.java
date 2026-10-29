package com.drizzlepal.domains.medgo.staffing.application.service;

import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.medgo.staffing.application.dto.CreateDepartmentCommand;
import com.drizzlepal.domains.medgo.staffing.application.dto.CreateDoctorCommand;
import com.drizzlepal.domains.medgo.staffing.application.dto.UpdateDepartmentCommand;
import com.drizzlepal.domains.medgo.staffing.application.dto.UpdateDoctorCommand;
import com.drizzlepal.domains.medgo.staffing.application.dto.DepartmentResult;
import com.drizzlepal.domains.medgo.staffing.application.dto.DoctorResult;
import com.drizzlepal.domains.medgo.staffing.domain.model.enums.DoctorTitle;

/** 科室与医生管理服务（后台管理端）。 */
public interface StaffingAdminService {

    PageResult<DepartmentResult> listDepartments(int page, int size);

    DepartmentResult createDepartment(CreateDepartmentCommand command);

    DepartmentResult updateDepartment(UpdateDepartmentCommand command);

    void deleteDepartment(String departmentId);

    PageResult<DoctorResult> listDoctors(String deptId, String keyword, DoctorTitle title, int page, int size);

    DoctorResult createDoctor(CreateDoctorCommand command);

    DoctorResult updateDoctor(UpdateDoctorCommand command);

    void deleteDoctor(String doctorId);

    DoctorResult setDoctorAccepting(String doctorId, boolean accepting);

}