package com.drizzlepal.domains.medgo.shift.infrastructure.controller.request;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import com.drizzlepal.domains.common.infrastructure.controller.request.InfrastructureRequest;
import com.drizzlepal.domains.medgo.shared.domain.model.enums.SlotPeriodDomainEnum;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/** 生成排班请求。 */
public class ShiftGenerateInfraRequest implements InfrastructureRequest {

    /**
     * 医生标识
     */
    @NotBlank(message = "医生标识不能为空")
    private String doctorId;

    /**
     * 起始日期
     */
    @NotNull(message = "起始日期不能为空")
    private LocalDate startDate;

    /**
     * 生成天数
     */
    @NotNull(message = "生成天数不能为空")
    private Integer days;

    /**
     * 出诊午别
     */
    @NotNull(message = "出诊午别不能为空")
    private List<SlotPeriodDomainEnum> periods;

    /**
     * 时段描述
     */
    private String timeRange;

    /**
     * 挂号费用
     */
    @NotNull(message = "挂号费用不能为空")
    private BigDecimal fee;

    /**
     * 总号源数
     */
    @NotNull(message = "总号源数不能为空")
    private Integer totalQuota;

    /** 获取医生标识。 */
    public String getDoctorId() {
        return doctorId;
    }

    /** 设置医生标识。 */
    public void setDoctorId(String doctorId) {
        this.doctorId = doctorId;
    }

    /** 获取起始日期。 */
    public LocalDate getStartDate() {
        return startDate;
    }

    /** 设置起始日期。 */
    public void setStartDate(LocalDate startDate) {
        this.startDate = startDate;
    }

    /** 获取生成天数。 */
    public Integer getDays() {
        return days;
    }

    /** 设置生成天数。 */
    public void setDays(Integer days) {
        this.days = days;
    }

    /** 获取出诊午别。 */
    public List<SlotPeriodDomainEnum> getPeriods() {
        return periods;
    }

    /** 设置出诊午别。 */
    public void setPeriods(List<SlotPeriodDomainEnum> periods) {
        this.periods = periods;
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

}