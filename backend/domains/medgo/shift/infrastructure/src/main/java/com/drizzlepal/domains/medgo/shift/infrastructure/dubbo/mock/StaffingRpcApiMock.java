package com.drizzlepal.domains.medgo.shift.infrastructure.dubbo.mock;

import com.drizzlepal.commons.logging.LogUtils;
import com.drizzlepal.domains.common.infrastructure.dubbo.RpcApiMock;
import com.drizzlepal.domains.medgo.staffing.api.StaffingRpcApi;
import com.drizzlepal.domains.medgo.staffing.api.result.StaffingDoctorInfoRpcApiResult;

/**
 * shift 域消费 staffing 服务的降级 Mock：staffing 域不可用时返回空数据，不阻塞排班主流程。
 *
 * <p>
 * {@code findDoctor} 返回 null 与「医生不存在」的正常领域语义一致，调用方走 DoctorNotFound
 * 流程拒绝号源操作（fail-closed），不会静默放行；{@code findDepartmentName} 返回 null 仅展示空科室名。
 * 由 Dubbo 反射创建（非 Spring Bean），仅在 RPC 层失败时被调用；每个方法必须打 warn 日志。
 * </p>
 */
public class StaffingRpcApiMock implements StaffingRpcApi, RpcApiMock {

    @Override
    public StaffingDoctorInfoRpcApiResult findDoctor(String doctorId) {
        LogUtils.warn("staffing 服务不可用,降级返回 null: findDoctor({})", doctorId);
        return null;
    }

    @Override
    public String findDepartmentName(String deptId) {
        LogUtils.warn("staffing 服务不可用,降级返回 null: findDepartmentName({})", deptId);
        return null;
    }

}
