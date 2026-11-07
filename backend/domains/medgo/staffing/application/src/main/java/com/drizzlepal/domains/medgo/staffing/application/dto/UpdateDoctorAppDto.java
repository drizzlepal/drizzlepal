package com.drizzlepal.domains.medgo.staffing.application.dto;

import java.util.List;

import com.drizzlepal.domains.medgo.staffing.domain.model.enums.DoctorTitleDomainEnum;
import com.drizzlepal.domains.common.application.dto.ApplicationDto;

/** 更新医生命令。 */
public class UpdateDoctorAppDto implements ApplicationDto {

    /**
     * 医生标识
     */
    private final String id;

    /**
     * 科室标识
     */
    private final String deptId;

    /**
     * 医生姓名
     */
    private final String name;

    /**
     * 医生职称
     */
    private final DoctorTitleDomainEnum title;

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
     * 是否接诊
     */
    private final boolean accepting;

    /**
     * 名医工作室标识
     */
    private final String studioId;

    /**
     * 构造更新医生命令。
     *
     * @param id
     *        医生标识
     * @param deptId
     *        科室标识
     * @param name
     *        医生姓名
     * @param title
     *        医生职称
     * @param skills
     *        擅长技能
     * @param intro
     *        医生简介
     * @param avatar
     *        头像地址
     * @param accepting
     *        是否接诊
     * @param studioId
     *        名医工作室标识
     */
    public UpdateDoctorAppDto(String id, String deptId, String name, DoctorTitleDomainEnum title, List<String> skills,
            String intro, String avatar, boolean accepting, String studioId) {
        this.id = id;
        this.deptId = deptId;
        this.name = name;
        this.title = title;
        this.skills = skills;
        this.intro = intro;
        this.avatar = avatar;
        this.accepting = accepting;
        this.studioId = studioId;
    }

    public String getId() {
        return id;
    }

    public String getDeptId() {
        return deptId;
    }

    public String getName() {
        return name;
    }

    public DoctorTitleDomainEnum getTitle() {
        return title;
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

    public boolean isAccepting() {
        return accepting;
    }

    public String getStudioId() {
        return studioId;
    }

}