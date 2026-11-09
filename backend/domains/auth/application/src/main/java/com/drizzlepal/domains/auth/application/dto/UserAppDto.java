package com.drizzlepal.domains.auth.application.dto;

import java.time.LocalDateTime;
import java.util.Set;
import com.drizzlepal.domains.common.application.dto.ApplicationDto;

public class UserAppDto implements ApplicationDto {

    /**
     * 用户ID
     */
    private final String id;

    /**
     * 用户名
     */
    private final String username;

    /**
     * 邮箱
     */
    private final String email;

    /**
     * 手机号
     */
    private final String mobile;

    /**
     * 用户状态
     */
    private final String status;

    /**
     * 角色ID集合
     */
    private final Set<String> roleIds;

    /**
     * 创建时间
     */
    private final LocalDateTime createdAt;

    /**
     * 更新时间
     */
    private final LocalDateTime updatedAt;

    /**
     * 创建人
     */
    private final String createdBy;

    /**
     * 更新人
     */
    private final String updatedBy;

    /**
     * 是否内建
     */
    private final boolean builtIn;

    /**
     * 构造用户查询结果。
     *
     * @param id
     *        用户ID
     * @param username
     *        用户名
     * @param email
     *        邮箱
     * @param mobile
     *        手机号
     * @param status
     *        用户状态
     * @param roleIds
     *        角色ID集合
     * @param createdAt
     *        创建时间
     * @param updatedAt
     *        更新时间
     * @param createdBy
     *        创建人
     * @param updatedBy
     *        更新人
     * @param builtIn
     *        是否内建
     */
    public UserAppDto(String id, String username, String email, String mobile, String status, Set<String> roleIds,
            LocalDateTime createdAt, LocalDateTime updatedAt, String createdBy, String updatedBy, boolean builtIn) {
        this.id = id;
        this.username = username;
        this.email = email;
        this.mobile = mobile;
        this.status = status;
        this.roleIds = roleIds;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
        this.createdBy = createdBy;
        this.updatedBy = updatedBy;
        this.builtIn = builtIn;
    }

    /** 获取用户ID。 */
    public String getId() {
        return id;
    }

    /** 获取用户名。 */
    public String getUsername() {
        return username;
    }

    /** 获取邮箱。 */
    public String getEmail() {
        return email;
    }

    /** 获取手机号。 */
    public String getMobile() {
        return mobile;
    }

    /** 获取用户状态。 */
    public String getStatus() {
        return status;
    }

    /** 获取角色ID集合。 */
    public Set<String> getRoleIds() {
        return roleIds;
    }

    /** 获取创建时间。 */
    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    /** 获取更新时间。 */
    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    /** 获取创建人。 */
    public String getCreatedBy() {
        return createdBy;
    }

    /** 获取更新人。 */
    public String getUpdatedBy() {
        return updatedBy;
    }

    /** 是否内建。 */
    public boolean isBuiltIn() {
        return builtIn;
    }

}
