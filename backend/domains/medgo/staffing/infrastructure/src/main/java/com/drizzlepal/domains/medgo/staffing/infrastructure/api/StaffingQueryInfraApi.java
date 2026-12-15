package com.drizzlepal.domains.medgo.staffing.infrastructure.api;

import com.drizzlepal.commons.logging.annotation.TraceLog;
import com.drizzlepal.commons.security.annotation.RequirePermission;
import com.drizzlepal.domains.common.infrastructure.api.InfrastructureApi;

import org.apache.dubbo.config.annotation.DubboService;
import org.springframework.stereotype.Component;

import com.drizzlepal.domains.medgo.shared.domain.exception.DoctorNotFoundDomainException;
import com.drizzlepal.domains.medgo.staffing.api.StaffingRpcApi;
import com.drizzlepal.domains.medgo.staffing.api.result.StaffingDoctorInfoRpcApiResult;
import com.drizzlepal.domains.medgo.staffing.application.dto.DoctorAppDto;
import com.drizzlepal.domains.medgo.staffing.application.service.StaffingQueryAppService;

/**
 * 科室医生 Dubbo 门面实现（委托进程内查询服务，供跨子域/跨服务复用）。
 */
@Component
@DubboService
public class StaffingQueryInfraApi implements StaffingRpcApi, InfrastructureApi {

    /**
     * 科室与医生查询应用服务
     */
    private final StaffingQueryAppService staffingQueryService;

    /**
     * 构造科室医生 Dubbo 门面实现。
     *
     * @param staffingQueryService 科室与医生查询服务
     */
    public StaffingQueryInfraApi(StaffingQueryAppService staffingQueryService) {
        this.staffingQueryService = staffingQueryService;
    }

    @Override
    @TraceLog
    @RequirePermission("api.medgo.staffing.doctor.read")
    public StaffingDoctorInfoRpcApiResult findDoctor(String doctorId) {

        try {
            return toResult(staffingQueryService.getDoctor(doctorId));
        } catch (DoctorNotFoundDomainException ex) {
            return null;
        }
    }

    @Override
    @TraceLog
    @RequirePermission("api.medgo.staffing.dept.read")
    public String findDepartmentName(String deptId) {

        return staffingQueryService.getDepartmentName(deptId).orElseGet(() -> null);
    }

    private StaffingDoctorInfoRpcApiResult toResult(DoctorAppDto result) {
        return new StaffingDoctorInfoRpcApiResult(result.getId(), result.getDeptId(), result.getDeptName(),
                result.getName(), result.getTitleLabel(), result.getIntro(), result.isAccepting());
    }

}
