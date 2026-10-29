package com.drizzlepal.domains.medgo.registration.infrastructure.controller.response;

import com.drizzlepal.domains.common.infrastructure.controller.response.InfrastructureResponse;

/** 退号响应。 */
public class RegistrationRefundResponse implements InfrastructureResponse {

    private final int refunded;

    /**
     * 构造退号响应。
     *
     * @param refunded 退号单数
     */
    public RegistrationRefundResponse(int refunded) {
        this.refunded = refunded;
    }

    public int getRefunded() {
        return refunded;
    }

}