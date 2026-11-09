package com.drizzlepal.domains.medgo.registration.infrastructure.controller.request;

import com.drizzlepal.domains.common.infrastructure.controller.request.InfrastructureRequest;
import com.drizzlepal.domains.medgo.shared.domain.model.enums.GenderDomainEnum;

import jakarta.validation.constraints.NotBlank;

/** 创建挂号单请求。 */
public class RegistrationCreateInfraRequest implements InfrastructureRequest {

    /**
     * 号源排班标识
     */
    @NotBlank(message = "号源排班标识不能为空")
    private String shiftId;

    /**
     * 患者姓名
     */
    @NotBlank(message = "患者姓名不能为空")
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
    private GenderDomainEnum gender;

    /**
     * 备注
     */
    private String remark;

    /** 获取号源排班标识。 */
    public String getShiftId() {
        return shiftId;
    }

    /** 设置号源排班标识。 */
    public void setShiftId(String shiftId) {
        this.shiftId = shiftId;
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
    public GenderDomainEnum getGender() {
        return gender;
    }

    /** 设置患者性别。 */
    public void setGender(GenderDomainEnum gender) {
        this.gender = gender;
    }

    /** 获取备注。 */
    public String getRemark() {
        return remark;
    }

    /** 设置备注。 */
    public void setRemark(String remark) {
        this.remark = remark;
    }

}