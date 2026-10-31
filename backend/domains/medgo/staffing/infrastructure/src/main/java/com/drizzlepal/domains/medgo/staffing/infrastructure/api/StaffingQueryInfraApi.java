package com.drizzlepal.domains.medgo.staffing.infrastructure.api;

import com.drizzlepal.domains.common.infrastructure.api.InfrastructureApi;

import org.apache.dubbo.config.annotation.DubboService;
import org.springframework.stereotype.Component;

import com.drizzlepal.commons.logging.LogUtils;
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

    private final StaffingQueryAppService staffingQueryService;

    /**
     * 构造科室医生 Dubbo 门面实现。
     *
     * @param staffingQueryService
     *        科室与医生查询服务
     */
    public StaffingQueryInfraApi(StaffingQueryAppService staffingQueryService) {
        this.staffingQueryService = staffingQueryService;
    }

    @Override
    public StaffingDoctorInfoRpcApiResult findDoctor(String doctorId) {
        LogUtils.interfaceLog("Dubbo 门面调用 StaffingRpcApi.findDoctor doctorId={}", doctorId);
        try {
            return toResult(staffingQueryService.getDoctor(doctorId));
        } catch (DoctorNotFoundDomainException ex) {
            return null;
        }
    }

    @Override
    public String findDepartmentName(String deptId) {
        LogUtils.interfaceLog("Dubbo 门面调用 StaffingRpcApi.findDepartmentName deptId={}", deptId);
        return staffingQueryService.getDepartmentName(deptId).orElse(null);
    }

    private StaffingDoctorInfoRpcApiResult toResult(DoctorAppDto result) {
        return new StaffingDoctorInfoRpcApiResult(result.getId(), result.getDeptId(), result.getDeptName(),
                result.getName(), result.getTitleLabel(), result.getIntro(), result.isAccepting());
    }

}
