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

    /** 分页查询科室列表。 */
    PageResult<DepartmentAppDto> listDepartments(int page, int size);

    /** 创建科室。 */
    DepartmentAppDto createDepartment(CreateDepartmentAppDto command);

    /** 更新科室。 */
    DepartmentAppDto updateDepartment(UpdateDepartmentAppDto command);

    /** 按 ID 删除科室。 */
    void deleteDepartment(String departmentId);

    /** 分页查询医生列表。 */
    PageResult<DoctorAppDto> listDoctors(String deptId, String keyword, DoctorTitleDomainEnum title, int page,
            int size);

    /** 创建医生。 */
    DoctorAppDto createDoctor(CreateDoctorAppDto command);

    /** 更新医生。 */
    DoctorAppDto updateDoctor(UpdateDoctorAppDto command);

    /** 按 ID 删除医生。 */
    void deleteDoctor(String doctorId);

    /** 设置医生是否接诊。 */
    DoctorAppDto setDoctorAccepting(String doctorId, boolean accepting);

}