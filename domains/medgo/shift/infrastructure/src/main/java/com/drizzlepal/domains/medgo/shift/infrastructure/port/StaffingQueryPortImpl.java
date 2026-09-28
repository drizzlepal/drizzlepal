package com.drizzlepal.domains.medgo.shift.infrastructure.port;

import java.util.Optional;

import org.springframework.stereotype.Component;

import jakarta.annotation.Resource;

import com.drizzlepal.domains.medgo.shared.domain.model.valueobject.StaffingDoctorInfo;
import com.drizzlepal.domains.medgo.shift.domain.port.StaffingQueryPort;
import com.drizzlepal.domains.medgo.staffing.api.result.ApiStaffingDoctorInfoResult;
import com.drizzlepal.domains.medgo.staffing.api.service.StaffingApiService;

/**
 * 科室医生查询端口实现：经 staffing 子域 Dubbo 门面取数（单体注入本地门面实现，微服务经注册中心）。
 */
@Component
public class StaffingQueryPortImpl implements StaffingQueryPort {

    @Resource
    private StaffingApiService staffingApiService;

    @Override
    public Optional<StaffingDoctorInfo> findDoctor(String doctorId) {
        ApiStaffingDoctorInfoResult result = staffingApiService.findDoctor(doctorId);
        if (result == null) {
            return Optional.empty();
        }
        return Optional.of(new StaffingDoctorInfo(result.getId(), result.getDeptId(), result.getDeptName(),
                result.getName(), result.getTitle(), result.getIntro(), result.isAccepting()));
    }

    @Override
    public Optional<String> findDepartmentName(String deptId) {
        return Optional.ofNullable(staffingApiService.findDepartmentName(deptId));
    }

}
