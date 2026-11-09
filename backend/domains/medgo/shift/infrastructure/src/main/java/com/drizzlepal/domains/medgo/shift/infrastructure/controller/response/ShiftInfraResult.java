package com.drizzlepal.domains.medgo.shift.infrastructure.controller.response;

import java.math.BigDecimal;
import java.time.LocalDate;

import com.drizzlepal.domains.common.infrastructure.controller.response.InfrastructureResponse;
import com.drizzlepal.domains.medgo.shared.domain.model.enums.SlotPeriodDomainEnum;

/** 号源排班响应。 */
public class ShiftInfraResult implements InfrastructureResponse {

    /**
     * 号源排班标识
     */
    private final String id;

    /**
     * 医生标识
     */
    private final String doctorId;

    /**
     * 医生姓名
     */
    private final String doctorName;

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
     * 可约号源数
     */
    private final int availableQuota;

    /**
     * 排班状态
     */
    private final String status;

    /**
     * 构造号源排班响应。
     *
     * @param id
     *        号源排班标识
     * @param doctorId
     *        医生标识
     * @param doctorName
     *        医生姓名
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
     * @param availableQuota
     *        可约号源数
     * @param status
     *        排班状态
     */
    public ShiftInfraResult(String id, String doctorId, String doctorName, String deptId, String deptName,
            LocalDate date, SlotPeriodDomainEnum period, String timeRange, BigDecimal fee, int totalQuota,
            int bookedQuota, int availableQuota, String status) {
        this.id = id;
        this.doctorId = doctorId;
        this.doctorName = doctorName;
        this.deptId = deptId;
        this.deptName = deptName;
        this.date = date;
        this.period = period;
        this.timeRange = timeRange;
        this.fee = fee;
        this.totalQuota = totalQuota;
        this.bookedQuota = bookedQuota;
        this.availableQuota = availableQuota;
        this.status = status;
    }

    /** 获取号源排班标识。 */
    public String getId() {
        return id;
    }

    /** 获取医生标识。 */
    public String getDoctorId() {
        return doctorId;
    }

    /** 获取医生姓名。 */
    public String getDoctorName() {
        return doctorName;
    }

    /** 获取科室标识。 */
    public String getDeptId() {
        return deptId;
    }

    /** 获取科室名称。 */
    public String getDeptName() {
        return deptName;
    }

    /** 获取出诊日期。 */
    public LocalDate getDate() {
        return date;
    }

    /** 获取出诊午别。 */
    public SlotPeriodDomainEnum getPeriod() {
        return period;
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

    /** 获取已约号源数。 */
    public int getBookedQuota() {
        return bookedQuota;
    }

    /** 获取可约号源数。 */
    public int getAvailableQuota() {
        return availableQuota;
    }

    /** 获取排班状态。 */
    public String getStatus() {
        return status;
    }

}