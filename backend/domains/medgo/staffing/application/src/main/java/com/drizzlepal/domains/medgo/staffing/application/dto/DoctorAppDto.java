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

    public String getId() {
        return id;
    }

    public String getDeptId() {
        return deptId;
    }

    public String getDeptName() {
        return deptName;
    }

    public String getName() {
        return name;
    }

    public DoctorTitleDomainEnum getTitle() {
        return title;
    }

    public String getTitleLabel() {
        return titleLabel;
    }

    public List<String> getSkills() {
        return skills;
    }

    public String getIntro() {
        return intro;
    }

    public String getAvatar() {
        return avatar;
    }

    public BigDecimal getRating() {
        return rating;
    }

    public int getBrowseCount() {
        return browseCount;
    }

    public boolean isAccepting() {
        return accepting;
    }

    public String getStudioId() {
        return studioId;
    }

}