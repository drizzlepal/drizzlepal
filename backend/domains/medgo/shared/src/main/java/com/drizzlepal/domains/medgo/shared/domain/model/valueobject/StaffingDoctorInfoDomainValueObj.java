package com.drizzlepal.domains.medgo.shared.domain.model.valueobject;

import com.drizzlepal.domains.common.domain.model.valueobject.AbstractDomainValueObject;

/**
 * 跨子域共享的医生信息投影（由 staffing 子域查询端口提供）。
 */
public final class StaffingDoctorInfoDomainValueObj extends AbstractDomainValueObject {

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
    private final String title;

    /**
     * 医生简介
     */
    private final String intro;

    /**
     * 是否接诊
     */
    private final boolean accepting;

    /**
     * 构造医生信息投影。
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
     * @param intro
     *        医生简介
     * @param accepting
     *        是否接诊
     */
    public StaffingDoctorInfoDomainValueObj(String id, String deptId, String deptName, String name, String title,
            String intro, boolean accepting) {
        this.id = id;
        this.deptId = deptId;
        this.deptName = deptName;
        this.name = name;
        this.title = title;
        this.intro = intro;
        this.accepting = accepting;
    }

    /** 获取医生 ID。 */
    public String getId() {
        return id;
    }

    /** 获取科室 ID。 */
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
    public String getTitle() {
        return title;
    }

    /** 获取医生简介。 */
    public String getIntro() {
        return intro;
    }

    /** 是否正在接诊。 */
    public boolean isAccepting() {
        return accepting;
    }

}