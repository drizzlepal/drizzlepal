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
    public String getTitle() {
        return title;
    }

    /** 设置医生职称。 */
    public void setTitle(String title) {
        this.title = title;
    }

    /** 获取擅长技能。 */
    public String getSkills() {
        return skills;
    }

    /** 设置擅长技能。 */
    public void setSkills(String skills) {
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

    /** 获取评分。 */
    public BigDecimal getRating() {
        return rating;
    }

    /** 设置评分。 */
    public void setRating(BigDecimal rating) {
        this.rating = rating;
    }

    /** 获取浏览计数。 */
    public Integer getBrowseCount() {
        return browseCount;
    }

    /** 设置浏览计数。 */
    public void setBrowseCount(Integer browseCount) {
        this.browseCount = browseCount;
    }

    /** 获取是否接诊。 */
    public Boolean getAccepting() {
        return accepting;
    }

    /** 设置是否接诊。 */
    public void setAccepting(Boolean accepting) {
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