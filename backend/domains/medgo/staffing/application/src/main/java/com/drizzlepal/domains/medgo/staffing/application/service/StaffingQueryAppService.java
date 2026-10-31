package com.drizzlepal.domains.medgo.staffing.application.service;

import java.util.Optional;

import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.medgo.staffing.application.dto.DepartmentAppDto;
import com.drizzlepal.domains.medgo.staffing.application.dto.DoctorAppDto;
import com.drizzlepal.domains.medgo.staffing.domain.model.enums.DoctorTitleDomainEnum;
import com.drizzlepal.domains.common.application.service.ApplicationService;

public interface StaffingQueryAppService extends ApplicationService {

    PageResult<DepartmentAppDto> listDepartments(int page, int size);

    PageResult<DoctorAppDto> listDoctors(String deptId, String keyword, DoctorTitleDomainEnum title, int page,
            int size);

    DoctorAppDto getDoctor(String id);

    Optional<String> getDepartmentName(String deptId);

}
