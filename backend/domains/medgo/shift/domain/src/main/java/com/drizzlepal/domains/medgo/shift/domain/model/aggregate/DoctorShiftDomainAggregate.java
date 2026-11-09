package com.drizzlepal.domains.medgo.shift.domain.model.aggregate;

import java.math.BigDecimal;
import java.time.LocalDate;

import com.drizzlepal.domains.common.domain.model.aggregate.AbstractAuditableAggregate;
import com.drizzlepal.domains.medgo.shared.domain.model.enums.SlotPeriodDomainEnum;
import com.drizzlepal.domains.medgo.shift.domain.exception.ShiftClosedExceptionDomainException;
import com.drizzlepal.domains.medgo.shift.domain.exception.ShiftQuotaExhaustedExceptionDomainException;
import com.drizzlepal.domains.medgo.shift.domain.model.enums.ShiftStatusDomainEnum;
import com.drizzlepal.domains.medgo.shift.domain.model.valueobject.DoctorShiftIdDomainValueObj;

/** 医生号源排班聚合。 */
public class DoctorShiftDomainAggregate extends AbstractAuditableAggregate {

    /** 号源排班标识。 */
    private final DoctorShiftIdDomainValueObj id;

    /** 医生标识。 */
    private final String doctorId;

    /** 科室标识。 */
    private final String deptId;

    /** 出诊日期。 */
    private final LocalDate date;

    /** 出诊午别。 */
    private final SlotPeriodDomainEnum period;

    /** 时段描述。 */
    private String timeRange;

    /** 挂号费用。 */
    private BigDecimal fee;

    /** 总号源数。 */
    private int totalQuota;

    /** 已约号源数。 */
    private int bookedQuota;

    /** 排班状态。 */
    private ShiftStatusDomainEnum status;

    /**
     * 构造医生号源排班聚合。
     *
     * @param id
     *        号源排班标识
     * @param doctorId
     *        医生标识
     * @param deptId
     *        科室标识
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
     */
    public DoctorShiftDomainAggregate(DoctorShiftIdDomainValueObj id, String doctorId, String deptId, LocalDate date,
            SlotPeriodDomainEnum period, String timeRange, BigDecimal fee, int totalQuota) {
        if (doctorId == null || doctorId.isBlank()) {
            throw new IllegalArgumentException("医生标识不能为空");
        }
        if (deptId == null || deptId.isBlank()) {
            throw new IllegalArgumentException("科室标识不能为空");
        }
        if (date == null) {
            throw new IllegalArgumentException("出诊日期不能为空");
        }
        if (period == null) {
            throw new IllegalArgumentException("出诊午别不能为空");
        }
        if (fee == null || fee.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("挂号费用不能为负");
        }
        this.id = id;
        this.doctorId = doctorId;
        this.deptId = deptId;
        this.date = date;
        this.period = period;
        this.timeRange = timeRange;
        this.fee = fee;
        this.totalQuota = Math.max(totalQuota, 0);
        this.bookedQuota = 0;
        this.status = ShiftStatusDomainEnum.OPEN;
    }

    /** 获取号源排班标识。 */
    public DoctorShiftIdDomainValueObj getId() {
        return id;
    }

    /** 获取医生标识。 */
    public String getDoctorId() {
        return doctorId;
    }

    /** 获取科室标识。 */
    public String getDeptId() {
        return deptId;
    }

    /** 获取出诊日期。 */
    public LocalDate getDate() {
        return date;
    }

    /** 获取出诊午别。 */
    public SlotPeriodDomainEnum getPeriod() {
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

    /** 获取剩余号源数。 */
    public int getAvailableQuota() {
        return totalQuota - bookedQuota;
    }

    /** 获取排班状态。 */
    public ShiftStatusDomainEnum getStatus() {
        return status;
    }

    /** 恢复已约号源数与状态（持久化回读时使用）。 */
    public void restore(int bookedQuota, ShiftStatusDomainEnum status) {
        this.bookedQuota = Math.max(bookedQuota, 0);
        this.status = status == null ? ShiftStatusDomainEnum.OPEN : status;
    }

    /** 校验并可预约：非开放或余量为零时抛出异常。 */
    public void validateBookable() {
        if (status != ShiftStatusDomainEnum.OPEN) {
            throw new ShiftClosedExceptionDomainException(id.getValue());
        }
        if (getAvailableQuota() <= 0) {
            throw new ShiftQuotaExhaustedExceptionDomainException(id.getValue());
        }
    }

    /** 占一个号源（调用前须先 {@link #validateBookable()}）。 */
    public void book() {
        this.bookedQuota = this.bookedQuota + 1;
    }

    /** 释放一个号源（退号时调用）。 */
    public void release() {
        this.bookedQuota = Math.max(this.bookedQuota - 1, 0);
    }

    /** 停诊：不可再预约。 */
    public void close() {
        this.status = ShiftStatusDomainEnum.CLOSED;
    }

    /** 恢复开放。 */
    public void open() {
        this.status = ShiftStatusDomainEnum.OPEN;
    }

    /**
     * 更新排班信息。
     *
     * @param timeRange
     *        时段描述
     * @param fee
     *        挂号费用
     * @param totalQuota
     *        总号源数
     */
    public void updateInfo(String timeRange, BigDecimal fee, int totalQuota) {
        if (fee == null || fee.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("挂号费用不能为负");
        }
        if (totalQuota < this.bookedQuota) {
            throw new IllegalArgumentException("新总号源数不能小于已约号源数");
        }
        this.timeRange = timeRange;
        this.fee = fee;
        this.totalQuota = totalQuota;
    }

}