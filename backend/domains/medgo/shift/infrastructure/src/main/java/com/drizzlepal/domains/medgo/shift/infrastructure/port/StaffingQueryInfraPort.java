package com.drizzlepal.domains.medgo.shift.infrastructure.port;

import com.drizzlepal.domains.common.infrastructure.port.InfrastructurePort;

import java.util.Optional;

import org.springframework.stereotype.Component;

import jakarta.annotation.Resource;

import com.drizzlepal.domains.medgo.shared.domain.model.valueobject.StaffingDoctorInfoDomainValueObj;
import com.drizzlepal.domains.medgo.shift.domain.port.StaffingQueryPortDomainPort;
import com.drizzlepal.domains.medgo.staffing.api.StaffingRpcApi;
import com.drizzlepal.domains.medgo.staffing.api.result.StaffingDoctorInfoRpcApiResult;

/**
 * 科室医生查询端口实现：经 staffing 子域 Dubbo 门面取数（单体注入本地门面实现，微服务经注册中心）。
 */
@Component
public class StaffingQueryInfraPort implements StaffingQueryPortDomainPort, InfrastructurePort {

    /**
     * staffing 子域 Dubbo 门面
     */
    @Resource
    private StaffingRpcApi staffingApiService;

    @Override
    public Optional<StaffingDoctorInfoDomainValueObj> findDoctor(String doctorId) {
        StaffingDoctorInfoRpcApiResult result = staffingApiService.findDoctor(doctorId);
        if (result == null) {
            return Optional.empty();
        }
        return Optional.of(new StaffingDoctorInfoDomainValueObj(result.getId(), result.getDeptId(),
                result.getDeptName(), result.getName(), result.getTitle(), result.getIntro(), result.isAccepting()));
    }

    @Override
    public Optional<String> findDepartmentName(String deptId) {
        return Optional.ofNullable(staffingApiService.findDepartmentName(deptId));
    }

}
