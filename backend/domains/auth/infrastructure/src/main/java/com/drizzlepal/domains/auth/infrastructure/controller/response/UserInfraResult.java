package com.drizzlepal.domains.auth.infrastructure.controller.response;

import com.drizzlepal.domains.common.infrastructure.controller.response.InfrastructureResponse;

import java.time.LocalDateTime;
import java.util.Set;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "用户响应")
public class UserInfraResult implements InfrastructureResponse {

    /** 用户编码。 */
    @Schema(description = "用户编码")
    private String id;

    /** 用户名。 */
    @Schema(description = "用户名")
    private String username;

    /** 邮箱。 */
    @Schema(description = "邮箱")
    private String email;

    /** 手机号。 */
    @Schema(description = "手机号")
    private String mobile;

    /** 状态。 */
    @Schema(description = "状态")
    private String status;

    /** 角色编码集合。 */
    @Schema(description = "角色编码集合")
    private Set<String> roleIds;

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

    /** 构造UserInfraResult。 */
    public UserInfraResult() {}

    /**
     * 构造 用户响应。
     *
     * @param id
     *        用户编码
     * @param username
     *        用户名
     * @param email
     *        邮箱
     * @param mobile
     *        手机号
     * @param status
     *        状态
     * @param roleIds
     *        角色编码集合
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
     */
    public UserInfraResult(String id, String username, String email, String mobile, String status, Set<String> roleIds,
            String createdBy, String updatedBy, LocalDateTime createdAt, LocalDateTime updatedAt, boolean builtIn) {
        this.id = id;
        this.username = username;
        this.email = email;
        this.mobile = mobile;
        this.status = status;
        this.roleIds = roleIds;
        this.createdBy = createdBy;
        this.updatedBy = updatedBy;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
        this.builtIn = builtIn;
    }

    /** 获取用户编码。 */
    public String getId() {
        return id;
    }

    /** 设置用户编码。 */
    public void setId(String id) {
        this.id = id;
    }

    /** 获取用户名。 */
    public String getUsername() {
        return username;
    }

    /** 设置用户名。 */
    public void setUsername(String username) {
        this.username = username;
    }

    /** 获取邮箱。 */
    public String getEmail() {
        return email;
    }

    /** 设置邮箱。 */
    public void setEmail(String email) {
        this.email = email;
    }

    /** 获取手机号。 */
    public String getMobile() {
        return mobile;
    }

    /** 设置手机号。 */
    public void setMobile(String mobile) {
        this.mobile = mobile;
    }

    /** 获取状态。 */
    public String getStatus() {
        return status;
    }

    /** 设置状态。 */
    public void setStatus(String status) {
        this.status = status;
    }

    /** 获取角色编码集合。 */
    public Set<String> getRoleIds() {
        return roleIds;
    }

    /** 设置角色编码集合。 */
    public void setRoleIds(Set<String> roleIds) {
        this.roleIds = roleIds;
    }

    /** 获取创建人。 */
    public String getCreatedBy() {
        return createdBy;
    }

    /** 设置创建人。 */
    public void setCreatedBy(String createdBy) {
        this.createdBy = createdBy;
    }

    /** 获取更新人。 */
    public String getUpdatedBy() {
        return updatedBy;
    }

    /** 设置更新人。 */
    public void setUpdatedBy(String updatedBy) {
        this.updatedBy = updatedBy;
    }

    /** 获取创建时间。 */
    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    /** 设置创建时间。 */
    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    /** 获取更新时间。 */
    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    /** 设置更新时间。 */
    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }

    /** 是否是否系统内置。 */
    public boolean isBuiltIn() {
        return builtIn;
    }

    /** 设置是否系统内置。 */
    public void setBuiltIn(boolean builtIn) {
        this.builtIn = builtIn;
    }

}
