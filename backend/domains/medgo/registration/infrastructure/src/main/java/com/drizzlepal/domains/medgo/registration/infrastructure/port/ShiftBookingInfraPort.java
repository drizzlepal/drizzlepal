package com.drizzlepal.domains.medgo.registration.infrastructure.port;

import com.drizzlepal.domains.common.infrastructure.port.InfrastructurePort;

import org.apache.dubbo.rpc.RpcException;
import org.springframework.stereotype.Component;

import jakarta.annotation.Resource;

import com.drizzlepal.domains.medgo.registration.application.exception.RegistrationShiftUnavailableAppException;
import com.drizzlepal.domains.medgo.registration.domain.port.ShiftBookingPortDomainPort;
import com.drizzlepal.domains.medgo.shared.domain.model.enums.SlotPeriodDomainEnum;
import com.drizzlepal.domains.medgo.shared.domain.model.valueobject.ShiftBookingInfoDomainValueObj;
import com.drizzlepal.domains.medgo.shift.api.ShiftRpcApi;
import com.drizzlepal.domains.medgo.shift.api.result.ShiftBookingInfoRpcApiResult;

/**
 * 号源预约端口实现：经 shift 子域 Dubbo 门面占号/释放（单体注入本地门面实现，微服务经注册中心）。
 *
 * <p>
 * 写操作（占号/释放）不配 Mock、不重试：RPC 失败包装为应用层异常明确上抛，由调用方提示重试；
 * 查询失败同样包装（Mock 返回 null 属于降级语义，禁止误导为「排班不存在」）。
 * 注意：微服务形态 shift 子域业务异常（如满号）跨服务反序列化失败同样变成 RpcException，
 * 与不可用无法在消费端区分，统一走「号源服务暂不可用」提示，后续可把占号异常上沉 medgo/shared 解决。
 * </p>
 */
@Component
public class ShiftBookingInfraPort implements ShiftBookingPortDomainPort, InfrastructurePort {

    /**
     * shift 子域 Dubbo 门面
     */
    @Resource
    private ShiftRpcApi shiftApiService;

    @Override
    public ShiftBookingInfoDomainValueObj findByShiftId(String shiftId) {
        ShiftBookingInfoRpcApiResult result;
        try {
            result = shiftApiService.findByShiftId(shiftId);
        } catch (RpcException e) {
            throw new RegistrationShiftUnavailableAppException(e);
        }
        if (result == null) {
            throw new RegistrationShiftUnavailableAppException(null); // 降级空值禁止误判为排班不存在
        }
        return toVO(result);
    }

    @Override
    public void tryOccupy(String shiftId) {
        try {
            shiftApiService.tryOccupy(shiftId);
        } catch (RpcException e) {
            throw new RegistrationShiftUnavailableAppException(e);
        }
    }

    @Override
    public void release(String shiftId) {
        try {
            shiftApiService.release(shiftId);
        } catch (RpcException e) {
            throw new RegistrationShiftUnavailableAppException(e);
        }
    }

    private ShiftBookingInfoDomainValueObj toVO(ShiftBookingInfoRpcApiResult result) {
        return new ShiftBookingInfoDomainValueObj(result.getShiftId(), result.getDoctorId(), result.getDoctorName(),
                result.getDoctorTitle(), result.getDeptId(), result.getDeptName(), result.getDate(),
                SlotPeriodDomainEnum.valueOf(result.getPeriod()), result.getTimeRange(), result.getFee(),
                result.getTotalQuota(), result.getBookedQuota(), result.getStatus());
    }

}
