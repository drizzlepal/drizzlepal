package com.drizzlepal.domains.medgo.registration.infrastructure.controller.response;

import com.drizzlepal.domains.common.infrastructure.controller.response.InfrastructureResponse;

/** 退号响应。 */
public class RegistrationRefundInfraResult implements InfrastructureResponse {

    /**
     * 退号单数
     */
    private final int refunded;

    /**
     * 构造退号响应。
     *
     * @param refunded
     *        退号单数
     */
    public RegistrationRefundInfraResult(int refunded) {
        this.refunded = refunded;
    }

    /** 获取退号单数。 */
    public int getRefunded() {
        return refunded;
    }

}