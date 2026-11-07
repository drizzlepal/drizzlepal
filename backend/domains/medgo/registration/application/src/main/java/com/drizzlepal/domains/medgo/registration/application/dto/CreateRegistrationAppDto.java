package com.drizzlepal.domains.medgo.registration.application.dto;

import com.drizzlepal.domains.medgo.shared.domain.model.enums.GenderDomainEnum;
import com.drizzlepal.domains.common.application.dto.ApplicationDto;

/** 创建挂号单命令。 */
public class CreateRegistrationAppDto implements ApplicationDto {

    /**
     * 用户会话标识
     */
    private final String sessionId;

    /**
     * 号源排班标识
     */
    private final String shiftId;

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
     * 备注
     */
    private final String remark;

    /**
     * 构造创建挂号单命令。
     *
     * @param sessionId
     *        用户会话标识
     * @param shiftId
     *        号源排班标识
     * @param patientName
     *        患者姓名
     * @param patientPhone
     *        患者电话
     * @param patientIdCard
     *        患者身份证号
     * @param gender
     *        患者性别
     * @param remark
     *        备注
     */
    public CreateRegistrationAppDto(String sessionId, String shiftId, String patientName, String patientPhone,
            String patientIdCard, GenderDomainEnum gender, String remark) {
        this.sessionId = sessionId;
        this.shiftId = shiftId;
        this.patientName = patientName;
        this.patientPhone = patientPhone;
        this.patientIdCard = patientIdCard;
        this.gender = gender;
        this.remark = remark;
    }

    public String getSessionId() {
        return sessionId;
    }

    public String getShiftId() {
        return shiftId;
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

    public String getRemark() {
        return remark;
    }

}