package com.drizzlepal.domains.medgo.staffing.application.dto;

import java.util.List;

import com.drizzlepal.domains.medgo.staffing.domain.model.enums.DoctorTitleDomainEnum;
import com.drizzlepal.domains.common.application.dto.ApplicationDto;

/** 更新医生命令。 */
public class UpdateDoctorAppDto implements ApplicationDto {

    private final String id;

    private final String deptId;

    private final String name;

    private final DoctorTitleDomainEnum title;

    private final List<String> skills;

    private final String intro;

    private final String avatar;

    private final boolean accepting;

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