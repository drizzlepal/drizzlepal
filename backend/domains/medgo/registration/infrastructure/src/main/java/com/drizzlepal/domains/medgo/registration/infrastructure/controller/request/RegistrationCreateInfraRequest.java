package com.drizzlepal.domains.medgo.registration.infrastructure.controller.request;

import com.drizzlepal.domains.common.infrastructure.controller.request.InfrastructureRequest;
import com.drizzlepal.domains.medgo.shared.domain.model.enums.GenderDomainEnum;

import jakarta.validation.constraints.NotBlank;

/** 创建挂号单请求。 */
public  class RegistrationCreateInfraRequest implements InfrastructureRequest {

    @NotBlank(message = "号源排班标识不能为空")
    private String shiftId;

    @NotBlank(message = "患者姓名不能为空")
    private String patientName;

    private String patientPhone;

    private String patientIdCard;

    private GenderDomainEnum gender;

    private String remark;

    public String getShiftId() {
        return shiftId;
    }

    public void setShiftId(String shiftId) {
        this.shiftId = shiftId;
    }

    public String getPatientName() {
        return patientName;
    }

    public void setPatientName(String patientName) {
        this.patientName = patientName;
    }

    public String getPatientPhone() {
        return patientPhone;
    }

    public void setPatientPhone(String patientPhone) {
        this.patientPhone = patientPhone;
    }

    public String getPatientIdCard() {
        return patientIdCard;
    }

    public void setPatientIdCard(String patientIdCard) {
        this.patientIdCard = patientIdCard;
    }

    public GenderDomainEnum getGender() {
        return gender;
    }

    public void setGender(GenderDomainEnum gender) {
        this.gender = gender;
    }

    public String getRemark() {
        return remark;
    }

    public void setRemark(String remark) {
        this.remark = remark;
    }

}