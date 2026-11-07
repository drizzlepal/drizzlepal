package com.drizzlepal.domains.medgo.registration.domain.model.aggregate;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import com.drizzlepal.domains.common.domain.model.aggregate.AbstractAuditableAggregate;
import com.drizzlepal.domains.medgo.registration.domain.exception.RegistrationOrderStateExceptionDomainException;
import com.drizzlepal.domains.medgo.registration.domain.model.enums.RegistrationStatusDomainEnum;
import com.drizzlepal.domains.medgo.registration.domain.model.valueobject.RegistrationOrderIdDomainValueObj;
import com.drizzlepal.domains.medgo.shared.domain.model.enums.GenderDomainEnum;
import com.drizzlepal.domains.medgo.shared.domain.model.enums.SlotPeriodDomainEnum;

/** 挂号单聚合。 */
public class RegistrationOrderDomainAggregate extends AbstractAuditableAggregate {

    /** 挂号单标识。 */
    private final RegistrationOrderIdDomainValueObj id;

    /** 挂号流水号。 */
    private final String serialNo;

    /** 用户会话标识。 */
    private final String sessionId;

    /** 患者姓名。 */
    private final String patientName;

    /** 患者电话。 */
    private final String patientPhone;

    /** 患者身份证号。 */
    private final String patientIdCard;

    /** 患者性别。 */
    private final GenderDomainEnum gender;

    /** 科室标识。 */
    private final String deptId;

    /** 科室名称。 */
    private final String deptName;

    /** 医生标识。 */
    private final String doctorId;

    /** 医生姓名。 */
    private final String doctorName;

    /** 医生职称。 */
    private final String doctorTitle;

    /** 号源排班标识。 */
    private final String shiftId;

    /** 出诊日期。 */
    private final LocalDate shiftDate;

    /** 出诊午别。 */
    private final SlotPeriodDomainEnum period;

    /** 挂号费用。 */
    private final BigDecimal fee;

    /** 挂号单状态。 */
    private RegistrationStatusDomainEnum status;

    /** 支付渠道。 */
    private String payChannel;

    /** 备注。 */
    private String remark;

    /** 支付时间。 */
    private LocalDateTime paidAt;

    /** 取消时间。 */
    private LocalDateTime cancelledAt;

    /**
     * 构造挂号单聚合（初始态为待支付）。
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
     * @param shiftDate
     *        出诊日期
     * @param period
     *        出诊午别
     * @param fee
     *        挂号费用
     * @param remark
     *        备注
     */
    public RegistrationOrderDomainAggregate(RegistrationOrderIdDomainValueObj id, String serialNo, String sessionId,
            String patientName, String patientPhone, String patientIdCard, GenderDomainEnum gender, String deptId,
            String deptName, String doctorId, String doctorName, String doctorTitle, String shiftId,
            LocalDate shiftDate, SlotPeriodDomainEnum period, BigDecimal fee, String remark) {
        if (sessionId == null || sessionId.isBlank()) {
            throw new IllegalArgumentException("会话标识不能为空");
        }
        if (patientName == null || patientName.isBlank()) {
            throw new IllegalArgumentException("患者姓名不能为空");
        }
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
        this.shiftDate = shiftDate;
        this.period = period;
        this.fee = fee;
        this.remark = remark;
        this.status = RegistrationStatusDomainEnum.PENDING;
    }

    public RegistrationOrderIdDomainValueObj getId() {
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

    public LocalDate getShiftDate() {
        return shiftDate;
    }

    public SlotPeriodDomainEnum getPeriod() {
        return period;
    }

    public BigDecimal getFee() {
        return fee;
    }

    public RegistrationStatusDomainEnum getStatus() {
        return status;
    }

    public String getPayChannel() {
        return payChannel;
    }

    public String getRemark() {
        return remark;
    }

    public LocalDateTime getPaidAt() {
        return paidAt;
    }

    public LocalDateTime getCancelledAt() {
        return cancelledAt;
    }

    /** 支付（模拟）：仅待支付状态可支付。 */
    public void pay(String channel) {
        requireState(RegistrationStatusDomainEnum.PENDING, "支付");
        this.status = RegistrationStatusDomainEnum.PAID;
        this.payChannel = channel;
        this.paidAt = LocalDateTime.now();
    }

    /** 取消挂号：待支付或已支付均可取消，调用方负责释放号源。 */
    public void cancel() {
        if (status != RegistrationStatusDomainEnum.PENDING && status != RegistrationStatusDomainEnum.PAID) {
            throw new RegistrationOrderStateExceptionDomainException(id.getValue(), "PENDING/PAID", status.name());
        }
        this.status = RegistrationStatusDomainEnum.CANCELLED;
        this.cancelledAt = LocalDateTime.now();
    }

    /** 退号（如停诊）：待支付或已支付均可退号并释放号源。 */
    public void closeAsRefund() {
        if (status != RegistrationStatusDomainEnum.PENDING && status != RegistrationStatusDomainEnum.PAID) {
            throw new RegistrationOrderStateExceptionDomainException(id.getValue(), "PENDING/PAID", status.name());
        }
        this.status = RegistrationStatusDomainEnum.CLOSED;
        this.cancelledAt = LocalDateTime.now();
    }

    /** 完成就诊：仅已支付可完成。 */
    public void complete() {
        requireState(RegistrationStatusDomainEnum.PAID, "完成就诊");
        this.status = RegistrationStatusDomainEnum.COMPLETED;
    }

    /** 回填已预约信息（持久化回读时使用）。 */
    public void restore(RegistrationStatusDomainEnum status, String payChannel, LocalDateTime paidAt,
            LocalDateTime cancelledAt) {
        this.status = status == null ? RegistrationStatusDomainEnum.PENDING : status;
        this.payChannel = payChannel;
        this.paidAt = paidAt;
        this.cancelledAt = cancelledAt;
    }

    private void requireState(RegistrationStatusDomainEnum expected, String action) {
        if (status != expected) {
            throw new RegistrationOrderStateExceptionDomainException(id.getValue(), expected.name(), status.name());
        }
    }

}