package com.drizzlepal.domains.medgo.registration.application.exception;

import com.drizzlepal.domains.common.application.exception.ApplicationException;

/**
 * 号源服务不可用/占号失败异常。
 *
 * <p>
 * 微服务形态下 shift 子域 Dubbo 调用失败（超时、无提供者、业务异常跨服务反序列化失败即 RpcException）时，
 * 由 {@code ShiftBookingInfraPort} 统一包装抛出：明确提示用户稍后重试，
 * 而不是把原始 {@code RpcException} 泄漏成无消息的 INTERNAL_ERROR 500。
 * </p>
 */
public class RegistrationShiftUnavailableAppException extends ApplicationException {

    /** 构造号源服务不可用/占号失败异常。 */
    public RegistrationShiftUnavailableAppException(Throwable cause) {
        super("号源服务暂不可用或占号失败,请稍后重试", cause);
    }

}
