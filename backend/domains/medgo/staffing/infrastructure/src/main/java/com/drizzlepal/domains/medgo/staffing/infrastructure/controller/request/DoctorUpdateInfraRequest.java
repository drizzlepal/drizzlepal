package com.drizzlepal.domains.medgo.staffing.infrastructure.controller.request;

import java.util.List;

import com.drizzlepal.domains.common.infrastructure.controller.request.InfrastructureRequest;
import com.drizzlepal.domains.medgo.staffing.domain.model.enums.DoctorTitleDomainEnum;

import jakarta.validation.constraints.NotBlank;

/** 更新医生请求。 */
public class DoctorUpdateInfraRequest implements InfrastructureRequest {

    /**
     * 所属科室标识
     */
    @NotBlank(message = "所属科室不能为空")
    private String deptId;

    /**
     * 医生姓名
     */
    @NotBlank(message = "医生姓名不能为空")
    private String name;

    /**
     * 医生职称
     */
    private DoctorTitleDomainEnum title;

    /**
     * 擅长技能列表
     */
    private List<String> skills;

    /**
     * 医生简介
     */
    private String intro;

    /**
     * 头像地址
     */
    private String avatar;

    /**
     * 是否接诊
     */
    private boolean accepting;

    /**
     * 名医工作室标识
     */
    private String studioId;

    /** 获取所属科室标识。 */
    public String getDeptId() {
        return deptId;
    }

    /** 设置所属科室标识。 */
    public void setDeptId(String deptId) {
        this.deptId = deptId;
    }

    /** 获取医生姓名。 */
    public String getName() {
        return name;
    }

    /** 设置医生姓名。 */
    public void setName(String name) {
        this.name = name;
    }

    /** 获取医生职称。 */
    public DoctorTitleDomainEnum getTitle() {
        return title;
    }

    /** 设置医生职称。 */
    public void setTitle(DoctorTitleDomainEnum title) {
        this.title = title;
    }

    /** 获取擅长技能列表。 */
    public List<String> getSkills() {
        return skills;
    }

    /** 设置擅长技能列表。 */
    public void setSkills(List<String> skills) {
        this.skills = skills;
    }

    /** 获取医生简介。 */
    public String getIntro() {
        return intro;
    }

    /** 设置医生简介。 */
    public void setIntro(String intro) {
        this.intro = intro;
    }

    /** 获取头像地址。 */
    public String getAvatar() {
        return avatar;
    }

    /** 设置头像地址。 */
    public void setAvatar(String avatar) {
        this.avatar = avatar;
    }

    /** 是否是否接诊。 */
    public boolean isAccepting() {
        return accepting;
    }

    /** 设置是否接诊。 */
    public void setAccepting(boolean accepting) {
        this.accepting = accepting;
    }

    /** 获取名医工作室标识。 */
    public String getStudioId() {
        return studioId;
    }

    /** 设置名医工作室标识。 */
    public void setStudioId(String studioId) {
        this.studioId = studioId;
    }

}