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

    /** 获取号源排班标识。 */
    public String getId() {
        return id;
    }

    /** 获取时段描述。 */
    public String getTimeRange() {
        return timeRange;
    }

    /** 获取挂号费用。 */
    public BigDecimal getFee() {
        return fee;
    }

    /** 获取总号源数。 */
    public int getTotalQuota() {
        return totalQuota;
    }

}