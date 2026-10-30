package com.drizzlepal.domains.medgo.staffing.infrastructure.controller.request;

import java.util.List;

import com.drizzlepal.domains.common.infrastructure.controller.request.InfrastructureRequest;
import com.drizzlepal.domains.medgo.staffing.domain.model.enums.DoctorTitleDomainEnum;

import jakarta.validation.constraints.NotBlank;

/** 更新医生请求。 */
public  class DoctorUpdateInfraRequest implements InfrastructureRequest {

    @NotBlank(message = "所属科室不能为空")
    private String deptId;

    @NotBlank(message = "医生姓名不能为空")
    private String name;

    private DoctorTitleDomainEnum title;

    private List<String> skills;

    private String intro;

    private String avatar;

    private boolean accepting;

    private String studioId;

    public String getDeptId() {
        return deptId;
    }

    public void setDeptId(String deptId) {
        this.deptId = deptId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public DoctorTitleDomainEnum getTitle() {
        return title;
    }

    public void setTitle(DoctorTitleDomainEnum title) {
        this.title = title;
    }

    public List<String> getSkills() {
        return skills;
    }

    public void setSkills(List<String> skills) {
        this.skills = skills;
    }

    public String getIntro() {
        return intro;
    }

    public void setIntro(String intro) {
        this.intro = intro;
    }

    public String getAvatar() {
        return avatar;
    }

    public void setAvatar(String avatar) {
        this.avatar = avatar;
    }

    public boolean isAccepting() {
        return accepting;
    }

    public void setAccepting(boolean accepting) {
        this.accepting = accepting;
    }

    public String getStudioId() {
        return studioId;
    }

    public void setStudioId(String studioId) {
        this.studioId = studioId;
    }

}