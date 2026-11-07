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

    public String getDoctorId() {
        return doctorId;
    }

    public void setDoctorId(String doctorId) {
        this.doctorId = doctorId;
    }

    public LocalDate getStartDate() {
        return startDate;
    }

    public void setStartDate(LocalDate startDate) {
        this.startDate = startDate;
    }

    public Integer getDays() {
        return days;
    }

    public void setDays(Integer days) {
        this.days = days;
    }

    public List<SlotPeriodDomainEnum> getPeriods() {
        return periods;
    }

    public void setPeriods(List<SlotPeriodDomainEnum> periods) {
        this.periods = periods;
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

}