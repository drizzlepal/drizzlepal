package com.drizzlepal.domains.medgo.shift.application.command;

import java.math.BigDecimal;

/** 更新排班命令。 */
public class UpdateShiftCommand {

    private final String id;

    private final String timeRange;

    private final BigDecimal fee;

    private final int totalQuota;

    /**
     * 构造更新排班命令。
     *
     * @param id
     *        号源排班标识
     * @param timeRange
     *        时段描述
     * @param fee
     *        挂号费用
     * @param totalQuota
     *        总号源数
     */
    public UpdateShiftCommand(String id, String timeRange, BigDecimal fee, int totalQuota) {
        this.id = id;
        this.timeRange = timeRange;
        this.fee = fee;
        this.totalQuota = totalQuota;
    }

    public String getId() {
        return id;
    }

    public String getTimeRange() {
        return timeRange;
    }

    public BigDecimal getFee() {
        return fee;
    }

    public int getTotalQuota() {
        return totalQuota;
    }

}