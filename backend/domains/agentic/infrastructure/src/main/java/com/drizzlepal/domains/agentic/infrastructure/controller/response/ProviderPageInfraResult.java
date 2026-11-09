package com.drizzlepal.domains.agentic.infrastructure.controller.response;

import com.drizzlepal.domains.common.infrastructure.controller.response.InfrastructureResponse;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

/** 提供商分页响应。 */
@Schema(description = "提供商分页响应")
public class ProviderPageInfraResult implements InfrastructureResponse {

    /** 提供商列表。 */
    @Schema(description = "提供商列表")
    private List<ProviderInfraResult> records;

    /** 总记录数。 */
    @Schema(description = "总记录数")
    private long total;

    /** 当前页码。 */
    @Schema(description = "当前页码")
    private int page;

    /** 每页大小。 */
    @Schema(description = "每页大小")
    private int size;

    /** 获取提供商列表。 */
    public List<ProviderInfraResult> getRecords() {
        return records;
    }

    /** 设置提供商列表。 */
    public void setRecords(List<ProviderInfraResult> records) {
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