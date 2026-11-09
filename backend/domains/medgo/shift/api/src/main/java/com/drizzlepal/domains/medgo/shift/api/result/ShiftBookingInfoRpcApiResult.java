package com.drizzlepal.domains.medgo.shift.api.result;

import java.math.BigDecimal;
import java.time.LocalDate;

import com.drizzlepal.domains.common.api.result.RpcApiResult;

/**
 * 号源排班信息查询结果（Dubbo 门面跨服务传输，可序列化）。
 */
public class ShiftBookingInfoRpcApiResult implements RpcApiResult {

    private static final long serialVersionUID = 1L;

    /**
     * 号源排班标识
     */
    private String shiftId;

    /**
     * 医生标识
     */
    private String doctorId;

    /**
     * 医生姓名
     */
    private String doctorName;

    /**
     * 医生职称
     */
    private String doctorTitle;

    /**
     * 科室标识
     */
    private String deptId;

    /**
     * 科室名称
     */
    private String deptName;

    /**
     * 出诊日期
     */
    private LocalDate date;

    /**
     * 出诊午别
     */
    private String period;

    /**
     * 时段描述
     */
    private String timeRange;

    /**
     * 挂号费用
     */
    private BigDecimal fee;

    /**
     * 总号源数
     */
    private int totalQuota;

    /**
     * 已约号源数
     */
    private int bookedQuota;

    /**
     * 排班状态
     */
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
    public ShiftBookingInfoRpcApiResult(String shiftId, String doctorId, String doctorName, String doctorTitle,
            String deptId, String deptName, LocalDate date, String period, String timeRange, BigDecimal fee,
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

    /** 获取号源排班标识。 */
    public String getShiftId() {
        return shiftId;
    }

    /** 获取医生标识。 */
    public String getDoctorId() {
        return doctorId;
    }

    /** 获取医生姓名。 */
    public String getDoctorName() {
        return doctorName;
    }

    /** 获取医生职称。 */
    public String getDoctorTitle() {
        return doctorTitle;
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
    public String getPeriod() {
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

    /** 获取排班状态。 */
    public String getStatus() {
        return status;
    }

}
