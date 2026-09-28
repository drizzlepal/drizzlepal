package com.drizzlepal.domains.medgo.staffing.api.result;

import com.drizzlepal.domains.common.api.result.AbstractApiResult;

/**
 * 科室医生信息查询结果（Dubbo 门面跨服务传输，可序列化）。
 */
public class ApiStaffingDoctorInfoResult extends AbstractApiResult {

    private static final long serialVersionUID = 1L;

    private String id;

    private String deptId;

    private String deptName;

    private String name;

    private String title;

    private String intro;

    private boolean accepting;

    /**
     * 构造科室医生信息查询结果。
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
    public ApiStaffingDoctorInfoResult(String id, String deptId, String deptName, String name, String title,
            String intro, boolean accepting) {
        this.id = id;
        this.deptId = deptId;
        this.deptName = deptName;
        this.name = name;
        this.title = title;
        this.intro = intro;
        this.accepting = accepting;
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

    public String getTitle() {
        return title;
    }

    public String getIntro() {
        return intro;
    }

    public boolean isAccepting() {
        return accepting;
    }

}
