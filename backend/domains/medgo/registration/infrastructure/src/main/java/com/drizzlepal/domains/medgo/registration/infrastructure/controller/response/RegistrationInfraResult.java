package com.drizzlepal.domains.medgo.registration.infrastructure.controller.response;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import com.drizzlepal.domains.common.infrastructure.controller.response.InfrastructureResponse;
import com.drizzlepal.domains.medgo.shared.domain.model.enums.GenderDomainEnum;
import com.drizzlepal.domains.medgo.shared.domain.model.enums.SlotPeriodDomainEnum;

/** 挂号单响应。 */
public class RegistrationInfraResult implements InfrastructureResponse {

    /**
     * 挂号单标识
     */
    private final String id;

    /**
     * 挂号流水号
     */
    private final String serialNo;

    /**
     * 用户会话标识
     */
    private final String sessionId;

    /**
     * 患者姓名
     */
    private final String patientName;

    /**
     * 患者电话
     */
    private final String patientPhone;

    /**
     * 患者身份证号
     */
    private final String patientIdCard;

    /**
     * 患者性别
     */
    private final GenderDomainEnum gender;

    /**
     * 科室标识
     */
    private final String deptId;

    /**
     * 科室名称
     */
    private final String deptName;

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
     * 号源排班标识
     */
    private final String shiftId;

    /**
     * 出诊日期
     */
    private final LocalDate date;

    /**
     * 出诊午别
     */
    private final SlotPeriodDomainEnum period;

    /**
     * 挂号费用
     */
    private final BigDecimal fee;

    /**
     * 挂号单状态
     */
    private final String status;

    /**
     * 支付渠道
     */
    private final String payChannel;

    /**
     * 备注
     */
    private final String remark;

    /**
     * 创建时间
     */
    private final LocalDateTime createdAt;

    /**
     * 支付时间
     */
    private final LocalDateTime paidAt;

    /**
     * 取消/退号时间
     */
    private final LocalDateTime cancelledAt;

    /**
     * 构造挂号单响应。
     *
     * @param id
     *        挂号单标识
     * @param serialNo
     *        挂号流水号
     * @param sessionId
     *        用户会话标识
     * @param patientName
     *        患者姓名
     * @param patientPhone
     *        患者电话
     * @param patientIdCard
     *        患者身份证号
     * @param gender
     *        患者性别
     * @param deptId
     *        科室标识
     * @param deptName
     *        科室名称
     * @param doctorId
     *        医生标识
     * @param doctorName
     *        医生姓名
     * @param doctorTitle
     *        医生职称
     * @param shiftId
     *        号源排班标识
     * @param date
     *        出诊日期
     * @param period
     *        出诊午别
     * @param fee
     *        挂号费用
     * @param status
     *        挂号单状态
     * @param payChannel
     *        支付渠道
     * @param remark
     *        备注
     * @param createdAt
     *        创建时间
     * @param paidAt
     *        支付时间
     * @param cancelledAt
     *        取消/退号时间
     */
    public RegistrationInfraResult(String id, String serialNo, String sessionId, String patientName,
            String patientPhone, String patientIdCard, GenderDomainEnum gender, String deptId, String deptName,
            String doctorId, String doctorName, String doctorTitle, String shiftId, LocalDate date,
            SlotPeriodDomainEnum period, BigDecimal fee, String status, String payChannel, String remark,
            LocalDateTime createdAt, LocalDateTime paidAt, LocalDateTime cancelledAt) {
        this.id = id;
        this.serialNo = serialNo;
        this.sessionId = sessionId;
        this.patientName = patientName;
        this.patientPhone = patientPhone;
        this.patientIdCard = patientIdCard;
        this.gender = gender;
        this.deptId = deptId;
        this.deptName = deptName;
        this.doctorId = doctorId;
        this.doctorName = doctorName;
        this.doctorTitle = doctorTitle;
        this.shiftId = shiftId;
        this.date = date;
        this.period = period;
        this.fee = fee;
        this.status = status;
        this.payChannel = payChannel;
        this.remark = remark;
        this.createdAt = createdAt;
        this.paidAt = paidAt;
        this.cancelledAt = cancelledAt;
    }

    /** 获取挂号单标识。 */
    public String getId() {
        return id;
    }

    /** 获取挂号流水号。 */
    public String getSerialNo() {
        return serialNo;
    }

    /** 获取用户会话标识。 */
    public String getSessionId() {
        return sessionId;
    }

    /** 获取患者姓名。 */
    public String getPatientName() {
        return patientName;
    }

    /** 获取患者电话。 */
    public String getPatientPhone() {
        return patientPhone;
    }

    /** 获取患者身份证号。 */
    public String getPatientIdCard() {
        return patientIdCard;
    }

    /** 获取患者性别。 */
    public GenderDomainEnum getGender() {
        return gender;
    }

    /** 获取科室标识。 */
    public String getDeptId() {
        return deptId;
    }

    /** 获取科室名称。 */
    public String getDeptName() {
        return deptName;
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

    /** 获取号源排班标识。 */
    public String getShiftId() {
        return shiftId;
    }

    /** 获取出诊日期。 */
    public LocalDate getDate() {
        return date;
    }

    /** 获取出诊午别。 */
    public SlotPeriodDomainEnum getPeriod() {
        return period;
    }

    /** 获取挂号费用。 */
    public BigDecimal getFee() {
        return fee;
    }

    /** 获取挂号单状态。 */
    public String getStatus() {
        return status;
    }

    /** 获取支付渠道。 */
    public String getPayChannel() {
        return payChannel;
    }

    /** 获取备注。 */
    public String getRemark() {
        return remark;
    }

    /** 获取创建时间。 */
    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    /** 获取支付时间。 */
    public LocalDateTime getPaidAt() {
        return paidAt;
    }

    /** 获取取消/退号时间。 */
    public LocalDateTime getCancelledAt() {
        return cancelledAt;
    }

}