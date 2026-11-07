package com.drizzlepal.domains.medgo.shift.application.dto;

import java.math.BigDecimal;
import com.drizzlepal.domains.common.application.dto.ApplicationDto;

/** 更新排班命令。 */
public class UpdateShiftAppDto implements ApplicationDto {

    /**
     * 号源排班标识
     */
    private final String id;

    /**
     * 时段描述
     */
    private final String timeRange;

    /**
     * 挂号费用
     */
    private final BigDecimal fee;

    /**
     * 总号源数
     */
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
    public UpdateShiftAppDto(String id, String timeRange, BigDecimal fee, int totalQuota) {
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