package com.drizzlepal.domains.medgo.registration.domain.model.aggregate;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import com.drizzlepal.domains.common.domain.model.aggregate.AbstractAuditableAggregate;
import com.drizzlepal.domains.medgo.registration.domain.exception.RegistrationOrderStateException;
import com.drizzlepal.domains.medgo.registration.domain.model.enums.RegistrationStatus;
import com.drizzlepal.domains.medgo.registration.domain.model.valueobject.RegistrationOrderId;
import com.drizzlepal.domains.medgo.shared.domain.model.enums.Gender;
import com.drizzlepal.domains.medgo.shared.domain.model.enums.SlotPeriod;

/** 挂号单聚合。 */
public class RegistrationOrder extends AbstractAuditableAggregate {

    private final RegistrationOrderId id;

    private final String serialNo;

    private final String sessionId;

    private final String patientName;

    private final String patientPhone;

    private final String patientIdCard;

    private final Gender gender;

    private final String deptId;

    private final String deptName;

    private final String doctorId;

    private final String doctorName;

    private final String doctorTitle;

    private final String shiftId;

    private final LocalDate shiftDate;

    private final SlotPeriod period;

    private final BigDecimal fee;

    private RegistrationStatus status;

    private String payChannel;

    private String remark;

    private LocalDateTime paidAt;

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
    public RegistrationOrder(RegistrationOrderId id, String serialNo, String sessionId, String patientName,
            String patientPhone, String patientIdCard, Gender gender, String deptId, String deptName, String doctorId,
            String doctorName, String doctorTitle, String shiftId, LocalDate shiftDate, SlotPeriod period,
            BigDecimal fee, String remark) {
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
        this.status = RegistrationStatus.PENDING;
    }

    public RegistrationOrderId getId() {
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

    public Gender getGender() {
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

    public SlotPeriod getPeriod() {
        return period;
    }

    public BigDecimal getFee() {
        return fee;
    }

    public RegistrationStatus getStatus() {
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
        requireState(RegistrationStatus.PENDING, "支付");
        this.status = RegistrationStatus.PAID;
        this.payChannel = channel;
        this.paidAt = LocalDateTime.now();
    }

    /** 取消挂号：待支付或已支付均可取消，调用方负责释放号源。 */
    public void cancel() {
        if (status != RegistrationStatus.PENDING && status != RegistrationStatus.PAID) {
            throw new RegistrationOrderStateException(id.getValue(), "PENDING/PAID", status.name());
        }
        this.status = RegistrationStatus.CANCELLED;
        this.cancelledAt = LocalDateTime.now();
    }

    /** 退号（如停诊）：待支付或已支付均可退号并释放号源。 */
    public void closeAsRefund() {
        if (status != RegistrationStatus.PENDING && status != RegistrationStatus.PAID) {
            throw new RegistrationOrderStateException(id.getValue(), "PENDING/PAID", status.name());
        }
        this.status = RegistrationStatus.CLOSED;
        this.cancelledAt = LocalDateTime.now();
    }

    /** 完成就诊：仅已支付可完成。 */
    public void complete() {
        requireState(RegistrationStatus.PAID, "完成就诊");
        this.status = RegistrationStatus.COMPLETED;
    }

    /** 回填已预约信息（持久化回读时使用）。 */
    public void restore(RegistrationStatus status, String payChannel, LocalDateTime paidAt, LocalDateTime cancelledAt) {
        this.status = status == null ? RegistrationStatus.PENDING : status;
        this.payChannel = payChannel;
        this.paidAt = paidAt;
        this.cancelledAt = cancelledAt;
    }

    private void requireState(RegistrationStatus expected, String action) {
        if (status != expected) {
            throw new RegistrationOrderStateException(id.getValue(), expected.name(), status.name());
        }
    }

}