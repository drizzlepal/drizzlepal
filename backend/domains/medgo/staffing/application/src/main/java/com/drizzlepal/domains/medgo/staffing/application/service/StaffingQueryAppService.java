package com.drizzlepal.domains.medgo.staffing.application.service;

import java.util.Optional;

import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.medgo.staffing.application.dto.DepartmentAppDto;
import com.drizzlepal.domains.medgo.staffing.application.dto.DoctorAppDto;
import com.drizzlepal.domains.medgo.staffing.domain.model.enums.DoctorTitleDomainEnum;
import com.drizzlepal.domains.common.application.service.ApplicationService;

public interface StaffingQueryAppService extends ApplicationService {

    /** 分页查询科室列表。 */
    PageResult<DepartmentAppDto> listDepartments(int page, int size);

    /** 分页查询医生列表。 */
    PageResult<DoctorAppDto> listDoctors(String deptId, String keyword, DoctorTitleDomainEnum title, int page,
            int size);

    /** 按 ID 查找医生。 */
    DoctorAppDto getDoctor(String id);

    /** 按 ID 查找科室名称。 */
    Optional<String> getDepartmentName(String deptId);

}
