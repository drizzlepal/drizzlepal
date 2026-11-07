package com.drizzlepal.domains.auth.infrastructure.controller.response;

import com.drizzlepal.domains.common.infrastructure.controller.response.InfrastructureResponse;

import java.util.List;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "数据权限策略分页响应")
public class DataPermissionPolicyPageInfraResult implements InfrastructureResponse {

    /** 数据列表。 */
    @Schema(description = "数据列表")
    private List<DataPermissionPolicyInfraResult> records;

    /** 总记录数。 */
    @Schema(description = "总记录数")
    private long total;

    /** 当前页码。 */
    @Schema(description = "当前页码")
    private int page;

    /** 每页大小。 */
    @Schema(description = "每页大小")
    private int size;

    public DataPermissionPolicyPageInfraResult() {}

    /**
     * 构造 数据权限策略分页响应。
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
    public DataPermissionPolicyPageInfraResult(List<DataPermissionPolicyInfraResult> records, long total, int page,
            int size) {
        this.records = records;
        this.total = total;
        this.page = page;
        this.size = size;
    }

    public List<DataPermissionPolicyInfraResult> getRecords() {
        return records;
    }

    public void setRecords(List<DataPermissionPolicyInfraResult> records) {
        this.records = records;
    }

    public long getTotal() {
        return total;
    }

    public void setTotal(long total) {
        this.total = total;
    }

    public int getPage() {
        return page;
    }

    public void setPage(int page) {
        this.page = page;
    }

    public int getSize() {
        return size;
    }

    public void setSize(int size) {
        this.size = size;
    }

}
