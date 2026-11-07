package com.drizzlepal.domains.medgo.shift.infrastructure.persistence.dataobject;

import com.drizzlepal.domains.common.infrastructure.persistence.dataobject.InfrastructureDataObject;

import java.math.BigDecimal;
import java.time.LocalDate;

import com.baomidou.mybatisplus.annotation.TableName;
import com.drizzlepal.domains.common.infrastructure.persistence.dataobject.BaseAuditDO;

/** 号源排班表数据对象。 */
@TableName("medgo_doctor_shift")
public class DoctorShiftInfraDataObj extends BaseAuditDO implements InfrastructureDataObject {

    /**
     * 医生标识
     */
    private String doctorId;

    /**
     * 科室标识
     */
    private String deptId;

    /**
     * 出诊日期
     */
    private LocalDate shiftDate;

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
    private Integer totalQuota;

    /**
     * 已约号源数
     */
    private Integer bookedQuota;

    /**
     * 排班状态
     */
    private String status;

    public String getDoctorId() {
        return doctorId;
    }

    public void setDoctorId(String doctorId) {
        this.doctorId = doctorId;
    }

    public String getDeptId() {
        return deptId;
    }

    public void setDeptId(String deptId) {
        this.deptId = deptId;
    }

    public LocalDate getShiftDate() {
        return shiftDate;
    }

    public void setShiftDate(LocalDate shiftDate) {
        this.shiftDate = shiftDate;
    }

    public String getPeriod() {
        return period;
    }

    public void setPeriod(String period) {
        this.period = period;
    }

    public String getTimeRange() {
        return timeRange;
    }

    public void setTimeRange(String timeRange) {
        this.timeRange = timeRange;
    }

    public BigDecimal getFee() {
        return fee;
    }

    public void setFee(BigDecimal fee) {
        this.fee = fee;
    }

    public Integer getTotalQuota() {
        return totalQuota;
    }

    public void setTotalQuota(Integer totalQuota) {
        this.totalQuota = totalQuota;
    }

    public Integer getBookedQuota() {
        return bookedQuota;
    }

    public void setBookedQuota(Integer bookedQuota) {
        this.bookedQuota = bookedQuota;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

}