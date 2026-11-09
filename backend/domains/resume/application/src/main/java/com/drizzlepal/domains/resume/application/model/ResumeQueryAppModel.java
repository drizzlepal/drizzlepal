package com.drizzlepal.domains.resume.application.model;

import com.drizzlepal.domains.common.application.model.ApplicationModel;

/** 简历分页查询条件：页码/每页大小/关键字/状态。 */
public class ResumeQueryAppModel implements ApplicationModel {

    /** 页码（从 1 开始）。 */
    private final int page;

    /** 每页大小。 */
    private final int size;

    /** 关键字（匹配名称/目标岗位）。 */
    private final String keyword;

    /** 简历状态，可空。 */
    private final String status;

    /**
     * 构造简历分页查询条件。
     *
     * @param page
     *        页码（从 1 开始）
     * @param size
     *        每页大小
     * @param keyword
     *        关键字（匹配名称/目标岗位）
     * @param status
     *        简历状态，可空
     */
    public ResumeQueryAppModel(int page, int size, String keyword, String status) {
        this.page = page;
        this.size = size;
        this.keyword = keyword;
        this.status = status;
    }

    /** 获取页码。 */
    public int getPage() {
        return page;
    }

    /** 获取每页大小。 */
    public int getSize() {
        return size;
    }

    /** 获取关键字。 */
    public String getKeyword() {
        return keyword;
    }

    /** 获取简历状态。 */
    public String getStatus() {
        return status;
    }

}
