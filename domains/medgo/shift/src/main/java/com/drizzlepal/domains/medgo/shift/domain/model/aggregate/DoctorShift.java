package com.drizzlepal.domains.medgo.shift.domain.model.aggregate;

import java.math.BigDecimal;
import java.time.LocalDate;

import com.drizzlepal.domains.common.domain.model.aggregate.AbstractAuditableAggregate;
import com.drizzlepal.domains.medgo.shared.domain.model.enums.SlotPeriod;
import com.drizzlepal.domains.medgo.shift.domain.exception.ShiftClosedException;
import com.drizzlepal.domains.medgo.shift.domain.exception.ShiftQuotaExhaustedException;
import com.drizzlepal.domains.medgo.shift.domain.model.enums.ShiftStatus;
import com.drizzlepal.domains.medgo.shift.domain.model.valueobject.DoctorShiftId;

/** 医生号源排班聚合。 */
public class DoctorShift extends AbstractAuditableAggregate {

    private final DoctorShiftId id;

    private final String doctorId;

    private final String deptId;

    private final LocalDate date;

    private final SlotPeriod period;

    private String timeRange;

    private BigDecimal fee;

    private int totalQuota;

    private int bookedQuota;

    private ShiftStatus status;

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
    public DoctorShift(DoctorShiftId id, String doctorId, String deptId, LocalDate date, SlotPeriod period,
            String timeRange, BigDecimal fee, int totalQuota) {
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
        this.status = ShiftStatus.OPEN;
    }

    public DoctorShiftId getId() {
        return id;
    }

    public String getDoctorId() {
        return doctorId;
    }

    public String getDeptId() {
        return deptId;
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

    public int getAvailableQuota() {
        return totalQuota - bookedQuota;
    }

    public ShiftStatus getStatus() {
        return status;
    }

    /** 恢复已约号源数与状态（持久化回读时使用）。 */
    public void restore(int bookedQuota, ShiftStatus status) {
        this.bookedQuota = Math.max(bookedQuota, 0);
        this.status = status == null ? ShiftStatus.OPEN : status;
    }

    /** 校验并可预约：非开放或余量为零时抛出异常。 */
    public void validateBookable() {
        if (status != ShiftStatus.OPEN) {
            throw new ShiftClosedException(id.getValue());
        }
        if (getAvailableQuota() <= 0) {
            throw new ShiftQuotaExhaustedException(id.getValue());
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
        this.status = ShiftStatus.CLOSED;
    }

    /** 恢复开放。 */
    public void open() {
        this.status = ShiftStatus.OPEN;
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