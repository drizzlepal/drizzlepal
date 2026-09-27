package com.drizzlepal.domains.medgo.staffing.domain.port;

import java.util.Optional;

import com.drizzlepal.domains.common.domain.port.DomainPort;
import com.drizzlepal.domains.medgo.shared.domain.model.valueobject.StaffingDoctorInfo;

/**
 * 科室与医生查询端口（供 shift / registration 子域在同进程内复用）。
 */
public interface StaffingQueryPort extends DomainPort {

    /** 按医生标识查询医生信息投影，不存在返回 {@link Optional#empty()}。 */
    Optional<StaffingDoctorInfo> findDoctor(String doctorId);

    /** 按科室标识查询科室名称，不存在返回 {@link Optional#empty()}。 */
    Optional<String> findDepartmentName(String deptId);

}