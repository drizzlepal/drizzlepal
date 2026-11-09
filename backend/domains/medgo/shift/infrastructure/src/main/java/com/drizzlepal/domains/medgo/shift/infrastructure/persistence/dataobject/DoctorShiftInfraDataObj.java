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

    /** 获取医生标识。 */
    public String getDoctorId() {
        return doctorId;
    }

    /** 设置医生标识。 */
    public void setDoctorId(String doctorId) {
        this.doctorId = doctorId;
    }

    /** 获取科室标识。 */
    public String getDeptId() {
        return deptId;
    }

    /** 设置科室标识。 */
    public void setDeptId(String deptId) {
        this.deptId = deptId;
    }

    /** 获取出诊日期。 */
    public LocalDate getShiftDate() {
        return shiftDate;
    }

    /** 设置出诊日期。 */
    public void setShiftDate(LocalDate shiftDate) {
        this.shiftDate = shiftDate;
    }

    /** 获取出诊午别。 */
    public String getPeriod() {
        return period;
    }

    /** 设置出诊午别。 */
    public void setPeriod(String period) {
        this.period = period;
    }

    /** 获取时段描述。 */
    public String getTimeRange() {
        return timeRange;
    }

    /** 设置时段描述。 */
    public void setTimeRange(String timeRange) {
        this.timeRange = timeRange;
    }

    /** 获取挂号费用。 */
    public BigDecimal getFee() {
        return fee;
    }

    /** 设置挂号费用。 */
    public void setFee(BigDecimal fee) {
        this.fee = fee;
    }

    /** 获取总号源数。 */
    public Integer getTotalQuota() {
        return totalQuota;
    }

    /** 设置总号源数。 */
    public void setTotalQuota(Integer totalQuota) {
        this.totalQuota = totalQuota;
    }

    /** 获取已约号源数。 */
    public Integer getBookedQuota() {
        return bookedQuota;
    }

    /** 设置已约号源数。 */
    public void setBookedQuota(Integer bookedQuota) {
        this.bookedQuota = bookedQuota;
    }

    /** 获取排班状态。 */
    public String getStatus() {
        return status;
    }

    /** 设置排班状态。 */
    public void setStatus(String status) {
        this.status = status;
    }

}