package com.drizzlepal.domains.medgo.shift.infrastructure.controller.response;

import com.drizzlepal.domains.common.infrastructure.controller.response.InfrastructureResponse;

/** 生成排班响应。 */
public class ShiftGenerateInfraResult implements InfrastructureResponse {

    /**
     * 本次实际生成数量
     */
    private final int created;

    /**
     * 构造生成排班响应。
     *
     * @param created
     *        本次实际生成数量
     */
    public ShiftGenerateInfraResult(int created) {
        this.created = created;
    }

    /** 获取本次实际生成数量。 */
    public int getCreated() {
        return created;
    }

}