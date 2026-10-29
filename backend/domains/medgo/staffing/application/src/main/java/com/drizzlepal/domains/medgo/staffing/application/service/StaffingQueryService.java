package com.drizzlepal.domains.medgo.staffing.application.service;

import java.util.Optional;

import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.medgo.staffing.application.dto.DepartmentResult;
import com.drizzlepal.domains.medgo.staffing.application.dto.DoctorResult;
import com.drizzlepal.domains.medgo.staffing.domain.model.enums.DoctorTitle;

public interface StaffingQueryService {

    PageResult<DepartmentResult> listDepartments(int page, int size);

    PageResult<DoctorResult> listDoctors(String deptId, String keyword, DoctorTitle title, int page, int size);

    DoctorResult getDoctor(String id);

    Optional<String> getDepartmentName(String deptId);

}
