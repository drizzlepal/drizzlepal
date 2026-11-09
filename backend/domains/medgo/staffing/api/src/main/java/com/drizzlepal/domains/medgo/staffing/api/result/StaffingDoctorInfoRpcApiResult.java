package com.drizzlepal.domains.medgo.staffing.api.result;

import com.drizzlepal.domains.common.api.result.RpcApiResult;

/**
 * 科室医生信息查询结果（Dubbo 门面跨服务传输，可序列化）。
 */
public class StaffingDoctorInfoRpcApiResult implements RpcApiResult {

    private static final long serialVersionUID = 1L;

    /**
     * 医生标识
     */
    private String id;

    /**
     * 科室标识
     */
    private String deptId;

    /**
     * 科室名称
     */
    private String deptName;

    /**
     * 医生姓名
     */
    private String name;

    /**
     * 医生职称
     */
    private String title;

    /**
     * 医生简介
     */
    private String intro;

    /**
     * 是否接诊
     */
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
    public StaffingDoctorInfoRpcApiResult(String id, String deptId, String deptName, String name, String title,
            String intro, boolean accepting) {
        this.id = id;
        this.deptId = deptId;
        this.deptName = deptName;
        this.name = name;
        this.title = title;
        this.intro = intro;
        this.accepting = accepting;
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
    public String getTitle() {
        return title;
    }

    /** 获取医生简介。 */
    public String getIntro() {
        return intro;
    }

    /** 是否接诊。 */
    public boolean isAccepting() {
        return accepting;
    }

}
