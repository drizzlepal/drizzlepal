package com.drizzlepal.domains.medgo.staffing.api;

import com.drizzlepal.domains.common.api.RpcApi;
import com.drizzlepal.domains.medgo.staffing.api.result.StaffingDoctorInfoRpcApiResult;

/**
 * 科室医生 Dubbo 门面（供其他子域/服务跨进程复用科室医生数据）。
 */
public interface StaffingRpcApi extends RpcApi {

    /**
     * 按医生标识查询医生信息。
     *
     * @param doctorId
     *        医生标识
     * @return 医生信息，不存在返回 null
     */
    StaffingDoctorInfoRpcApiResult findDoctor(String doctorId);

    /**
     * 按科室标识查询科室名称。
     *
     * @param deptId
     *        科室标识
     * @return 科室名称，不存在返回 null
     */
    String findDepartmentName(String deptId);

}
