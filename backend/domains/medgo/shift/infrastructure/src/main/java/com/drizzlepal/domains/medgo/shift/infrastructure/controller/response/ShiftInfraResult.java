package com.drizzlepal.domains.medgo.shift.infrastructure.controller.response;

import java.math.BigDecimal;
import java.time.LocalDate;

import com.drizzlepal.domains.common.infrastructure.controller.response.InfrastructureResponse;
import com.drizzlepal.domains.medgo.shared.domain.model.enums.SlotPeriodDomainEnum;

/** 号源排班响应。 */
public class ShiftInfraResult implements InfrastructureResponse {

    private final String id;

    private final String doctorId;

    private final String doctorName;

    private final String deptId;

    private final String deptName;

    private final LocalDate date;

    private final SlotPeriodDomainEnum period;

    private final String timeRange;

    private final BigDecimal fee;

    private final int totalQuota;

    private final int bookedQuota;

    private final int availableQuota;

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

    public String getId() {
        return id;
    }

    public String getDoctorId() {
        return doctorId;
    }

    public String getDoctorName() {
        return doctorName;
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

    public int getAvailableQuota() {
        return availableQuota;
    }

    public String getStatus() {
        return status;
    }

}