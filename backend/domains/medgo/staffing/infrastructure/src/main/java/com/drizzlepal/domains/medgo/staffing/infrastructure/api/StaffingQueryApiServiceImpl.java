package com.drizzlepal.domains.medgo.staffing.infrastructure.api;

import org.apache.dubbo.config.annotation.DubboService;
import org.springframework.stereotype.Component;

import com.drizzlepal.commons.logging.LogUtils;
import com.drizzlepal.domains.common.api.service.AbstractApiService;
import com.drizzlepal.domains.medgo.staffing.api.result.ApiStaffingDoctorInfoResult;
import com.drizzlepal.domains.medgo.staffing.api.service.StaffingApiService;
import com.drizzlepal.domains.medgo.staffing.application.StaffingQueryService;
import com.drizzlepal.domains.medgo.staffing.application.result.DoctorResult;
import com.drizzlepal.domains.medgo.staffing.domain.exception.DoctorNotFoundException;

/**
 * 科室医生 Dubbo 门面实现（委托进程内查询服务，供跨子域/跨服务复用）。
 */
@Component
@DubboService
public class StaffingQueryApiServiceImpl extends AbstractApiService implements StaffingApiService {

    private final StaffingQueryService staffingQueryService;

    /**
     * 构造科室医生 Dubbo 门面实现。
     *
     * @param staffingQueryService
     *        科室与医生查询服务
     */
    public StaffingQueryApiServiceImpl(StaffingQueryService staffingQueryService) {
        this.staffingQueryService = staffingQueryService;
    }

    @Override
    public ApiStaffingDoctorInfoResult findDoctor(String doctorId) {
        LogUtils.interfaceLog("Dubbo 门面调用 StaffingApiService.findDoctor doctorId={}", doctorId);
        try {
            return toResult(staffingQueryService.getDoctor(doctorId));
        } catch (DoctorNotFoundException ex) {
            return null;
        }
    }

    @Override
    public String findDepartmentName(String deptId) {
        LogUtils.interfaceLog("Dubbo 门面调用 StaffingApiService.findDepartmentName deptId={}", deptId);
        return staffingQueryService.getDepartmentName(deptId).orElse(null);
    }

    private ApiStaffingDoctorInfoResult toResult(DoctorResult result) {
        return new ApiStaffingDoctorInfoResult(result.getId(), result.getDeptId(), result.getDeptName(),
                result.getName(), result.getTitleLabel(), result.getIntro(), result.isAccepting());
    }

}
