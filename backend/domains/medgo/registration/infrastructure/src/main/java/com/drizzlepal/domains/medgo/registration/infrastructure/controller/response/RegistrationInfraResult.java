package com.drizzlepal.domains.medgo.registration.infrastructure.controller.response;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import com.drizzlepal.domains.common.infrastructure.controller.response.InfrastructureResponse;
import com.drizzlepal.domains.medgo.shared.domain.model.enums.GenderDomainEnum;
import com.drizzlepal.domains.medgo.shared.domain.model.enums.SlotPeriodDomainEnum;

/** 挂号单响应。 */
public class RegistrationInfraResult implements InfrastructureResponse {

    private final String id;

    private final String serialNo;

    private final String sessionId;

    private final String patientName;

    private final String patientPhone;

    private final String patientIdCard;

    private final GenderDomainEnum gender;

    private final String deptId;

    private final String deptName;

    private final String doctorId;

    private final String doctorName;

    private final String doctorTitle;

    private final String shiftId;

    private final LocalDate date;

    private final SlotPeriodDomainEnum period;

    private final BigDecimal fee;

    private final String status;

    private final String payChannel;

    private final String remark;

    private final LocalDateTime createdAt;

    private final LocalDateTime paidAt;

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

    public String getId() {
        return id;
    }

    public String getSerialNo() {
        return serialNo;
    }

    public String getSessionId() {
        return sessionId;
    }

    public String getPatientName() {
        return patientName;
    }

    public String getPatientPhone() {
        return patientPhone;
    }

    public String getPatientIdCard() {
        return patientIdCard;
    }

    public GenderDomainEnum getGender() {
        return gender;
    }

    public String getDeptId() {
        return deptId;
    }

    public String getDeptName() {
        return deptName;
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

    public String getShiftId() {
        return shiftId;
    }

    public LocalDate getDate() {
        return date;
    }

    public SlotPeriodDomainEnum getPeriod() {
        return period;
    }

    public BigDecimal getFee() {
        return fee;
    }

    public String getStatus() {
        return status;
    }

    public String getPayChannel() {
        return payChannel;
    }

    public String getRemark() {
        return remark;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getPaidAt() {
        return paidAt;
    }

    public LocalDateTime getCancelledAt() {
        return cancelledAt;
    }

}