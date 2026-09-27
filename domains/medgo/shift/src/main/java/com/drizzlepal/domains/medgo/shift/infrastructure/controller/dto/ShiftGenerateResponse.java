package com.drizzlepal.domains.medgo.shift.infrastructure.controller.dto;

import com.drizzlepal.domains.common.infrastructure.controller.dto.InfrastructureResponse;

/** 生成排班响应。 */
public class ShiftGenerateResponse implements InfrastructureResponse {

    private final int created;

    /**
     * 构造生成排班响应。
     *
     * @param created
     *        本次实际生成数量
     */
    public ShiftGenerateResponse(int created) {
        this.created = created;
    }

    public int getCreated() {
        return created;
    }

}