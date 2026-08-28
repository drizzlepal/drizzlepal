package com.drizzlepal.domains.auth.domain.model.aggregate;

import java.util.Set;

import com.drizzlepal.domains.auth.domain.exception.InvalidPasswordException;
import com.drizzlepal.domains.auth.domain.model.enums.UserStatus;
import com.drizzlepal.domains.auth.domain.model.valueobject.Password;
import com.drizzlepal.domains.auth.domain.model.valueobject.RoleId;
import com.drizzlepal.domains.auth.domain.model.valueobject.UserId;
import com.drizzlepal.domains.auth.domain.port.PasswordEncoder;
import com.drizzlepal.domains.common.domain.model.aggregate.AbstractAuditableAggregate;

public class User extends AbstractAuditableAggregate {

    /**
     * 用户id
     */
    private UserId id;

    /**
     * 用户名
     */
    private String username;

    /**
     * 密码
     */
    private Password password;

    /**
     * 邮箱
     */
    private String email;

    /**
     * 手机号
     */
    private String mobile;

    /**
     * 角色id集合
     */
    private Set<RoleId> roleIds;

    /**
     * 状态
     */
    private UserStatus status;

    public User(UserId id, String username, Password password, String email, String mobile, Set<RoleId> roleIds,
            UserStatus status) {
        this.id = id;
        this.username = username;
        this.password = password;
        this.email = email;
        this.mobile = mobile;
        this.roleIds = roleIds;
        this.status = status;
    }

    public UserId getId() {
        return id;
    }

    public String getUsername() {
        return username;
    }

    public Password getPassword() {
        return password;
    }

    public String getEmail() {
        return email;
    }

    public String getMobile() {
        return mobile;
    }

    public Set<RoleId> getRoleIds() {
        return roleIds;
    }

    public UserStatus getStatus() {
        return status;
    }

    /**
     * 修改密码
     * 
     * @param oldPlainText
     *        旧密码
     * @param newPlainText
     *        新密码
     * @param encoder
     *        密码编码器
     */
    public void changePassword(String oldPlainText, String newPlainText, PasswordEncoder encoder) {
        if (!password.matches(oldPlainText, encoder)) {
            throw new InvalidPasswordException("原密码不正确");
        }
        this.password = Password.fromPlainText(newPlainText, encoder);
    }

    /**
     * 验证密码
     * 
     * @param plainText
     *        明文密码
     * @param encoder
     *        密码编码器
     * @return 验证结果
     */
    public boolean verifyPassword(String plainText, PasswordEncoder encoder) {
        return password.matches(plainText, encoder);
    }

}
