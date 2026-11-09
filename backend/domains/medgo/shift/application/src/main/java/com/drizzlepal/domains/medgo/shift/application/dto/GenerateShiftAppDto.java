package com.drizzlepal.domains.medgo.shift.application.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import com.drizzlepal.domains.medgo.shared.domain.model.enums.SlotPeriodDomainEnum;
import com.drizzlepal.domains.common.application.dto.ApplicationDto;

/** 生成排班命令。 */
public class GenerateShiftAppDto implements ApplicationDto {

    /**
     * 医生标识
     */
    private final String doctorId;

    /**
     * 起始日期
     */
    private final LocalDate startDate;

    /**
     * 生成天数
     */
    private final int days;

    /**
     * 出诊午别
     */
    private final List<SlotPeriodDomainEnum> periods;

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
     * 构造生成排班命令。
     *
     * @param doctorId
     *        医生标识
     * @param startDate
     *        起始日期
     * @param days
     *        生成天数
     * @param periods
     *        出诊午别
     * @param timeRange
     *        时段描述
     * @param fee
     *        挂号费用
     * @param totalQuota
     *        总号源数
     */
    public GenerateShiftAppDto(String doctorId, LocalDate startDate, int days, List<SlotPeriodDomainEnum> periods,
            String timeRange, BigDecimal fee, int totalQuota) {
        this.doctorId = doctorId;
        this.startDate = startDate;
        this.days = days;
        this.periods = periods;
        this.timeRange = timeRange;
        this.fee = fee;
        this.totalQuota = totalQuota;
    }

    /** 获取医生标识。 */
    public String getDoctorId() {
        return doctorId;
    }

    /** 获取起始日期。 */
    public LocalDate getStartDate() {
        return startDate;
    }

    /** 获取生成天数。 */
    public int getDays() {
        return days;
    }

    /** 获取出诊午别。 */
    public List<SlotPeriodDomainEnum> getPeriods() {
        return periods;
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