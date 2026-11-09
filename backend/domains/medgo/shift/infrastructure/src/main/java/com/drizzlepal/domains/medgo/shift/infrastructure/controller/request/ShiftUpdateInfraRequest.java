package com.drizzlepal.domains.medgo.shift.infrastructure.controller.request;

import java.math.BigDecimal;

import com.drizzlepal.domains.common.infrastructure.controller.request.InfrastructureRequest;

import jakarta.validation.constraints.NotNull;

/** 更新排班请求。 */
public class ShiftUpdateInfraRequest implements InfrastructureRequest {

    /**
     * 时段描述
     */
    private String timeRange;

    /**
     * 挂号费用
     */
    @NotNull(message = "挂号费用不能为空")
    private BigDecimal fee;

    /**
     * 总号源数
     */
    @NotNull(message = "总号源数不能为空")
    private Integer totalQuota;

    /** 获取时段描述。 */
    public String getTimeRange() {
        return timeRange;
    }

    /** 设置时段描述。 */
    public void setTimeRange(String timeRange) {
        this.timeRange = timeRange;
    }

    /** 获取挂号费用。 */
    public BigDecimal getFee() {
        return fee;
    }

    /** 设置挂号费用。 */
    public void setFee(BigDecimal fee) {
        this.fee = fee;
    }

    /** 获取总号源数。 */
    public Integer getTotalQuota() {
        return totalQuota;
    }

    /** 设置总号源数。 */
    public void setTotalQuota(Integer totalQuota) {
        this.totalQuota = totalQuota;
    }

}