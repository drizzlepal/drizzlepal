package com.drizzlepal.domains.medgo.shift.api.result;

import java.math.BigDecimal;
import java.time.LocalDate;

import com.drizzlepal.domains.common.api.result.AbstractApiResult;
import com.drizzlepal.domains.medgo.shared.domain.model.enums.SlotPeriod;

/**
 * 号源排班信息查询结果（Dubbo 门面跨服务传输，可序列化）。
 */
public class ApiShiftBookingInfoResult extends AbstractApiResult {

    private static final long serialVersionUID = 1L;

    private String shiftId;

    private String doctorId;

    private String doctorName;

    private String doctorTitle;

    private String deptId;

    private String deptName;

    private LocalDate date;

    private SlotPeriod period;

    private String timeRange;

    private BigDecimal fee;

    private int totalQuota;

    private int bookedQuota;

    private String status;

    /**
     * 构造号源排班信息查询结果。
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
    public ApiShiftBookingInfoResult(String shiftId, String doctorId, String doctorName, String doctorTitle,
            String deptId, String deptName, LocalDate date, SlotPeriod period, String timeRange, BigDecimal fee,
            int totalQuota, int bookedQuota, String status) {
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

    public SlotPeriod getPeriod() {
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
