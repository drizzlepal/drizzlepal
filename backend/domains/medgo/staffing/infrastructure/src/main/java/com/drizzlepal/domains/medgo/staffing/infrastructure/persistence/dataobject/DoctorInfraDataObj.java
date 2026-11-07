package com.drizzlepal.domains.medgo.staffing.infrastructure.persistence.dataobject;

import com.drizzlepal.domains.common.infrastructure.persistence.dataobject.InfrastructureDataObject;

import java.math.BigDecimal;

import com.baomidou.mybatisplus.annotation.TableName;
import com.drizzlepal.domains.common.infrastructure.persistence.dataobject.BaseAuditDO;

/** 医生表数据对象。 */
@TableName("medgo_doctor")
public class DoctorInfraDataObj extends BaseAuditDO implements InfrastructureDataObject {

    /**
     * 所属科室标识
     */
    private String deptId;

    /**
     * 医生姓名
     */
    private String name;

    /**
     * 医生职称
     */
    private String title;

    /**
     * 擅长技能
     */
    private String skills;

    /**
     * 医生简介
     */
    private String intro;

    /**
     * 头像地址
     */
    private String avatar;

    /**
     * 评分
     */
    private BigDecimal rating;

    /**
     * 浏览计数
     */
    private Integer browseCount;

    /**
     * 是否接诊
     */
    private Boolean accepting;

    /**
     * 名医工作室标识
     */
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

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getSkills() {
        return skills;
    }

    public void setSkills(String skills) {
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

    public BigDecimal getRating() {
        return rating;
    }

    public void setRating(BigDecimal rating) {
        this.rating = rating;
    }

    public Integer getBrowseCount() {
        return browseCount;
    }

    public void setBrowseCount(Integer browseCount) {
        this.browseCount = browseCount;
    }

    public Boolean getAccepting() {
        return accepting;
    }

    public void setAccepting(Boolean accepting) {
        this.accepting = accepting;
    }

    public String getStudioId() {
        return studioId;
    }

    public void setStudioId(String studioId) {
        this.studioId = studioId;
    }

}