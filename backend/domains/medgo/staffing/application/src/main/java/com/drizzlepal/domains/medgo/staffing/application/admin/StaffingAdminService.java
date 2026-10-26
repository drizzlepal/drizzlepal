package com.drizzlepal.domains.medgo.staffing.application.admin;

import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.medgo.staffing.application.command.CreateDepartmentCommand;
import com.drizzlepal.domains.medgo.staffing.application.command.CreateDoctorCommand;
import com.drizzlepal.domains.medgo.staffing.application.command.UpdateDepartmentCommand;
import com.drizzlepal.domains.medgo.staffing.application.command.UpdateDoctorCommand;
import com.drizzlepal.domains.medgo.staffing.application.result.DepartmentResult;
import com.drizzlepal.domains.medgo.staffing.application.result.DoctorResult;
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