package com.drizzlepal.domains.medgo.shift.domain.port;

import java.util.Optional;

import com.drizzlepal.domains.common.domain.port.DomainPort;
import com.drizzlepal.domains.medgo.shared.domain.model.valueobject.StaffingDoctorInfoDomainValueObj;

/**
 * 科室医生查询端口（shift 子域消费 staffing 子域数据，经 Dubbo 门面适配）。
 */
public interface StaffingQueryPortDomainPort extends DomainPort {

    /** 按医生标识查询医生信息投影，不存在返回 {@link Optional#empty()}。 */
    Optional<StaffingDoctorInfoDomainValueObj> findDoctor(String doctorId);

    /** 按科室标识查询科室名称，不存在返回 {@link Optional#empty()}。 */
    Optional<String> findDepartmentName(String deptId);

}
