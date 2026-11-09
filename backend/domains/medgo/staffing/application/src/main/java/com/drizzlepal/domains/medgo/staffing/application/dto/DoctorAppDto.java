package com.drizzlepal.domains.medgo.staffing.application.dto;

import java.math.BigDecimal;
import java.util.List;

import com.drizzlepal.domains.medgo.staffing.domain.model.enums.DoctorTitleDomainEnum;
import com.drizzlepal.domains.common.application.dto.ApplicationDto;

/** 医生查询结果。 */
public class DoctorAppDto implements ApplicationDto {

    /**
     * 医生标识
     */
    private final String id;

    /**
     * 科室标识
     */
    private final String deptId;

    /**
     * 科室名称
     */
    private final String deptName;

    /**
     * 医生姓名
     */
    private final String name;

    /**
     * 医生职称
     */
    private final DoctorTitleDomainEnum title;

    /**
     * 医生职称中文名
     */
    private final String titleLabel;

    /**
     * 擅长技能
     */
    private final List<String> skills;

    /**
     * 医生简介
     */
    private final String intro;

    /**
     * 头像地址
     */
    private final String avatar;

    /**
     * 评分
     */
    private final BigDecimal rating;

    /**
     * 浏览计数
     */
    private final int browseCount;

    /**
     * 是否接诊
     */
    private final boolean accepting;

    /**
     * 名医工作室标识
     */
    private final String studioId;

    /**
     * 构造医生查询结果。
     *
     * @param id
     *        医生标识
     * @param deptId
     *        科室标识
     * @param deptName
     *        科室名称
     * @param name
     *        医生姓名
     * @param title
     *        医生职称
     * @param titleLabel
     *        医生职称中文名
     * @param skills
     *        擅长技能
     * @param intro
     *        医生简介
     * @param avatar
     *        头像地址
     * @param rating
     *        评分
     * @param browseCount
     *        浏览计数
     * @param accepting
     *        是否接诊
     * @param studioId
     *        名医工作室标识
     */
    public DoctorAppDto(String id, String deptId, String deptName, String name, DoctorTitleDomainEnum title,
            String titleLabel, List<String> skills, String intro, String avatar, BigDecimal rating, int browseCount,
            boolean accepting, String studioId) {
        this.id = id;
        this.deptId = deptId;
        this.deptName = deptName;
        this.name = name;
        this.title = title;
        this.titleLabel = titleLabel;
        this.skills = skills;
        this.intro = intro;
        this.avatar = avatar;
        this.rating = rating;
        this.browseCount = browseCount;
        this.accepting = accepting;
        this.studioId = studioId;
    }

    /** 获取医生标识。 */
    public String getId() {
        return id;
    }

    /** 获取科室标识。 */
    public String getDeptId() {
        return deptId;
    }

    /** 获取科室名称。 */
    public String getDeptName() {
        return deptName;
    }

    /** 获取医生姓名。 */
    public String getName() {
        return name;
    }

    /** 获取医生职称。 */
    public DoctorTitleDomainEnum getTitle() {
        return title;
    }

    /** 获取医生职称中文名。 */
    public String getTitleLabel() {
        return titleLabel;
    }

    /** 获取擅长技能。 */
    public List<String> getSkills() {
        return skills;
    }

    /** 获取医生简介。 */
    public String getIntro() {
        return intro;
    }

    /** 获取头像地址。 */
    public String getAvatar() {
        return avatar;
    }

    /** 获取评分。 */
    public BigDecimal getRating() {
        return rating;
    }

    /** 获取浏览计数。 */
    public int getBrowseCount() {
        return browseCount;
    }

    /** 是否接诊。 */
    public boolean isAccepting() {
        return accepting;
    }

    /** 获取名医工作室标识。 */
    public String getStudioId() {
        return studioId;
    }

}