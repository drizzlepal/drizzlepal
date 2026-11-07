package com.drizzlepal.domains.auth.infrastructure.controller.response;

import com.drizzlepal.domains.common.infrastructure.controller.response.InfrastructureResponse;

import java.time.LocalDateTime;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "资源响应")
public class ResourceInfraResult implements InfrastructureResponse {

    /** 资源编码。 */
    @Schema(description = "资源编码")
    private String id;

    /** 资源类型。 */
    @Schema(description = "资源类型")
    private String type;

    /** 资源名称。 */
    @Schema(description = "资源名称")
    private String name;

    /** 创建人。 */
    @Schema(description = "创建人")
    private String createdBy;

    /** 更新人。 */
    @Schema(description = "更新人")
    private String updatedBy;

    /** 创建时间。 */
    @Schema(description = "创建时间")
    private LocalDateTime createdAt;

    /** 更新时间。 */
    @Schema(description = "更新时间")
    private LocalDateTime updatedAt;

    /** 是否系统内置。 */
    @Schema(description = "是否系统内置")
    private boolean builtIn;

    /** 唯一标签ID（最多一个，来自 tag 域）。 */
    @Schema(description = "唯一标签ID（最多一个，来自 tag 域）")
    private String tagId;

    public ResourceInfraResult() {}

    /**
     * 构造 资源响应。
     *
     * @param id
     *        资源编码
     * @param type
     *        资源类型
     * @param name
     *        资源名称
     * @param createdBy
     *        创建人
     * @param updatedBy
     *        更新人
     * @param createdAt
     *        创建时间
     * @param updatedAt
     *        更新时间
     * @param builtIn
     *        是否系统内置
     * @param tagId
     *        唯一标签ID
     */
    public ResourceInfraResult(String id, String type, String name, String createdBy, String updatedBy,
            LocalDateTime createdAt, LocalDateTime updatedAt, boolean builtIn, String tagId) {
        this.id = id;
        this.type = type;
        this.name = name;
        this.createdBy = createdBy;
        this.updatedBy = updatedBy;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
        this.builtIn = builtIn;
        this.tagId = tagId;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getCreatedBy() {
        return createdBy;
    }

    public void setCreatedBy(String createdBy) {
        this.createdBy = createdBy;
    }

    public String getUpdatedBy() {
        return updatedBy;
    }

    public void setUpdatedBy(String updatedBy) {
        this.updatedBy = updatedBy;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }

    public boolean isBuiltIn() {
        return builtIn;
    }

    public void setBuiltIn(boolean builtIn) {
        this.builtIn = builtIn;
    }

    public String getTagId() {
        return tagId;
    }

    public void setTagId(String tagId) {
        this.tagId = tagId;
    }

}
