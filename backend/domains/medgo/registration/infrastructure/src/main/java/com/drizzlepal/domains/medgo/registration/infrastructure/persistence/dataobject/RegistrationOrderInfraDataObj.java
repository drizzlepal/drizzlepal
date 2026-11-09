package com.drizzlepal.domains.medgo.registration.infrastructure.persistence.dataobject;

import com.drizzlepal.domains.common.infrastructure.persistence.dataobject.InfrastructureDataObject;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import com.baomidou.mybatisplus.annotation.TableName;
import com.drizzlepal.domains.common.infrastructure.persistence.dataobject.BaseAuditDO;

/** 挂号单表数据对象。 */
@TableName("medgo_registration_order")
public class RegistrationOrderInfraDataObj extends BaseAuditDO implements InfrastructureDataObject {

    /**
     * 挂号流水号
     */
    private String serialNo;

    /**
     * 用户会话标识
     */
    private String sessionId;

    /**
     * 患者姓名
     */
    private String patientName;

    /**
     * 患者电话
     */
    private String patientPhone;

    /**
     * 患者身份证号
     */
    private String patientIdCard;

    /**
     * 患者性别
     */
    private String gender;

    /**
     * 科室标识
     */
    private String deptId;

    /**
     * 科室名称
     */
    private String deptName;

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
     * 号源排班标识
     */
    private String shiftId;

    /**
     * 出诊日期
     */
    private LocalDate shiftDate;

    /**
     * 出诊午别
     */
    private String period;

    /**
     * 挂号费用
     */
    private BigDecimal fee;

    /**
     * 挂号单状态
     */
    private String status;

    /**
     * 支付渠道
     */
    private String payChannel;

    /**
     * 备注
     */
    private String remark;

    /**
     * 支付时间
     */
    private LocalDateTime paidAt;

    /**
     * 取消/退号时间
     */
    private LocalDateTime cancelledAt;

    /** 获取挂号流水号。 */
    public String getSerialNo() {
        return serialNo;
    }

    /** 设置挂号流水号。 */
    public void setSerialNo(String serialNo) {
        this.serialNo = serialNo;
    }

    /** 获取用户会话标识。 */
    public String getSessionId() {
        return sessionId;
    }

    /** 设置用户会话标识。 */
    public void setSessionId(String sessionId) {
        this.sessionId = sessionId;
    }

    /** 获取患者姓名。 */
    public String getPatientName() {
        return patientName;
    }

    /** 设置患者姓名。 */
    public void setPatientName(String patientName) {
        this.patientName = patientName;
    }

    /** 获取患者电话。 */
    public String getPatientPhone() {
        return patientPhone;
    }

    /** 设置患者电话。 */
    public void setPatientPhone(String patientPhone) {
        this.patientPhone = patientPhone;
    }

    /** 获取患者身份证号。 */
    public String getPatientIdCard() {
        return patientIdCard;
    }

    /** 设置患者身份证号。 */
    public void setPatientIdCard(String patientIdCard) {
        this.patientIdCard = patientIdCard;
    }

    /** 获取患者性别。 */
    public String getGender() {
        return gender;
    }

    /** 设置患者性别。 */
    public void setGender(String gender) {
        this.gender = gender;
    }

    /** 获取科室标识。 */
    public String getDeptId() {
        return deptId;
    }

    /** 设置科室标识。 */
    public void setDeptId(String deptId) {
        this.deptId = deptId;
    }

    /** 获取科室名称。 */
    public String getDeptName() {
        return deptName;
    }

    /** 设置科室名称。 */
    public void setDeptName(String deptName) {
        this.deptName = deptName;
    }

    /** 获取医生标识。 */
    public String getDoctorId() {
        return doctorId;
    }

    /** 设置医生标识。 */
    public void setDoctorId(String doctorId) {
        this.doctorId = doctorId;
    }

    /** 获取医生姓名。 */
    public String getDoctorName() {
        return doctorName;
    }

    /** 设置医生姓名。 */
    public void setDoctorName(String doctorName) {
        this.doctorName = doctorName;
    }

    /** 获取医生职称。 */
    public String getDoctorTitle() {
        return doctorTitle;
    }

    /** 设置医生职称。 */
    public void setDoctorTitle(String doctorTitle) {
        this.doctorTitle = doctorTitle;
    }

    /** 获取号源排班标识。 */
    public String getShiftId() {
        return shiftId;
    }

    /** 设置号源排班标识。 */
    public void setShiftId(String shiftId) {
        this.shiftId = shiftId;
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

    /** 获取挂号费用。 */
    public BigDecimal getFee() {
        return fee;
    }

    /** 设置挂号费用。 */
    public void setFee(BigDecimal fee) {
        this.fee = fee;
    }

    /** 获取挂号单状态。 */
    public String getStatus() {
        return status;
    }

    /** 设置挂号单状态。 */
    public void setStatus(String status) {
        this.status = status;
    }

    /** 获取支付渠道。 */
    public String getPayChannel() {
        return payChannel;
    }

    /** 设置支付渠道。 */
    public void setPayChannel(String payChannel) {
        this.payChannel = payChannel;
    }

    /** 获取备注。 */
    public String getRemark() {
        return remark;
    }

    /** 设置备注。 */
    public void setRemark(String remark) {
        this.remark = remark;
    }

    /** 获取支付时间。 */
    public LocalDateTime getPaidAt() {
        return paidAt;
    }

    /** 设置支付时间。 */
    public void setPaidAt(LocalDateTime paidAt) {
        this.paidAt = paidAt;
    }

    /** 获取取消/退号时间。 */
    public LocalDateTime getCancelledAt() {
        return cancelledAt;
    }

    /** 设置取消/退号时间。 */
    public void setCancelledAt(LocalDateTime cancelledAt) {
        this.cancelledAt = cancelledAt;
    }

}