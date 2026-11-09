package com.drizzlepal.domains.auth.infrastructure.controller.response;

import com.drizzlepal.domains.common.infrastructure.controller.response.InfrastructureResponse;

import java.util.List;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "角色分页响应")
public class RolePageInfraResult implements InfrastructureResponse {

    /** 数据列表。 */
    @Schema(description = "数据列表")
    private List<RoleInfraResult> records;

    /** 总记录数。 */
    @Schema(description = "总记录数")
    private long total;

    /** 当前页码。 */
    @Schema(description = "当前页码")
    private int page;

    /** 每页大小。 */
    @Schema(description = "每页大小")
    private int size;

    /** 构造RolePageInfraResult。 */
    public RolePageInfraResult() {}

    /**
     * 构造 角色分页响应。
     *
     * @param records
     *        数据列表
     * @param total
     *        总记录数
     * @param page
     *        当前页码
     * @param size
     *        每页大小
     */
    public RolePageInfraResult(List<RoleInfraResult> records, long total, int page, int size) {
        this.records = records;
        this.total = total;
        this.page = page;
        this.size = size;
    }

    /** 获取数据列表。 */
    public List<RoleInfraResult> getRecords() {
        return records;
    }

    /** 设置数据列表。 */
    public void setRecords(List<RoleInfraResult> records) {
        this.records = records;
    }

    /** 获取总记录数。 */
    public long getTotal() {
        return total;
    }

    /** 设置总记录数。 */
    public void setTotal(long total) {
        this.total = total;
    }

    /** 获取当前页码。 */
    public int getPage() {
        return page;
    }

    /** 设置当前页码。 */
    public void setPage(int page) {
        this.page = page;
    }

    /** 获取每页大小。 */
    public int getSize() {
        return size;
    }

    /** 设置每页大小。 */
    public void setSize(int size) {
        this.size = size;
    }

}
