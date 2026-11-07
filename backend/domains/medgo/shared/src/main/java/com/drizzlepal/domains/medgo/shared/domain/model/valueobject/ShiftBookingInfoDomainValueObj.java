package com.drizzlepal.domains.medgo.shared.domain.model.valueobject;

import java.math.BigDecimal;
import java.time.LocalDate;

import com.drizzlepal.domains.common.domain.model.valueobject.AbstractDomainValueObject;
import com.drizzlepal.domains.medgo.shared.domain.model.enums.SlotPeriodDomainEnum;

/**
 * 跨子域共享的号源排班信息投影（由 shift 子域端口提供，bookedQuota 为下单时序号）。
 */
public final class ShiftBookingInfoDomainValueObj extends AbstractDomainValueObject {

    /**
     * 号源排班标识
     */
    private final String shiftId;

    /**
     * 医生标识
     */
    private final String doctorId;

    /**
     * 医生姓名
     */
    private final String doctorName;

    /**
     * 医生职称
     */
    private final String doctorTitle;

    /**
     * 科室标识
     */
    private final String deptId;

    /**
     * 科室名称
     */
    private final String deptName;

    /**
     * 出诊日期
     */
    private final LocalDate date;

    /**
     * 出诊午别
     */
    private final SlotPeriodDomainEnum period;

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
     * 已约号源数
     */
    private final int bookedQuota;

    /**
     * 排班状态
     */
    private final String status;

    /**
     * 构造号源排班信息投影。
     *
     * @param shiftId
     *        号源排班标识
     * @param doctorId
     *        医生标识
     * @param doctorName
     *        医生姓名
     * @param doctorTitle
     *        医生职称
     * @param deptId
     *        科室标识
     * @param deptName
     *        科室名称
     * @param date
     *        出诊日期
     * @param period
     *        出诊午别
     * @param timeRange
     *        时段描述
     * @param fee
     *        挂号费用
     * @param totalQuota
     *        总号源数
     * @param bookedQuota
     *        已约号源数
     * @param status
     *        排班状态
     */
    public ShiftBookingInfoDomainValueObj(String shiftId, String doctorId, String doctorName, String doctorTitle,
            String deptId, String deptName, LocalDate date, SlotPeriodDomainEnum period, String timeRange,
            BigDecimal fee, int totalQuota, int bookedQuota, String status) {
        this.shiftId = shiftId;
        this.doctorId = doctorId;
        this.doctorName = doctorName;
        this.doctorTitle = doctorTitle;
        this.deptId = deptId;
        this.deptName = deptName;
        this.date = date;
        this.period = period;
        this.timeRange = timeRange;
        this.fee = fee;
        this.totalQuota = totalQuota;
        this.bookedQuota = bookedQuota;
        this.status = status;
    }

    public String getShiftId() {
        return shiftId;
    }

    public String getDoctorId() {
        return doctorId;
    }

    public String getDoctorName() {
        return doctorName;
    }

    public String getDoctorTitle() {
        return doctorTitle;
    }

    public String getDeptId() {
        return deptId;
    }

    public String getDeptName() {
        return deptName;
    }

    public LocalDate getDate() {
        return date;
    }

    public SlotPeriodDomainEnum getPeriod() {
        return period;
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

    public int getBookedQuota() {
        return bookedQuota;
    }

    public String getStatus() {
        return status;
    }

}