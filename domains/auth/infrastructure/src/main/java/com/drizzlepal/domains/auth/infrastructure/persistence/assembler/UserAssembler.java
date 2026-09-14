package com.drizzlepal.domains.auth.infrastructure.persistence.assembler;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import com.drizzlepal.domains.auth.domain.model.valueobject.Password;
import com.drizzlepal.domains.auth.domain.model.valueobject.RoleId;
import com.drizzlepal.domains.auth.domain.model.aggregate.User;
import com.drizzlepal.domains.auth.domain.model.valueobject.UserId;
import com.drizzlepal.domains.auth.domain.model.enums.UserStatus;
import com.drizzlepal.domains.auth.infrastructure.persistence.dataobject.UserDO;

import com.drizzlepal.domains.common.infrastructure.assembler.InfrastructureAssembler;

public final class UserAssembler implements InfrastructureAssembler {

    private UserAssembler() {}

    public static UserDO toDO(User user) {
        UserDO userDO = new UserDO();
        userDO.setId(user.getId().getValue());
        userDO.setUsername(user.getUsername());
        userDO.setPasswordHash(user.getPassword().getValue());
        userDO.setEmail(user.getEmail());
        userDO.setMobile(user.getMobile());
        userDO.setStatus(user.getStatus().name());
        userDO.setFailedLoginCount(user.getFailedLoginCount());
        userDO.setLockoutUntil(user.getLockoutUntil());
        userDO.setBuiltIn(user.isBuiltIn());
        return userDO;
    }

    public static User toDomain(UserDO userDO, List<String> roleIds) {
        Set<RoleId> roles = toRoleIds(roleIds);
        User user = new User(new UserId(userDO.getId()), userDO.getUsername(), new Password(userDO.getPasswordHash()),
                userDO.getEmail(), userDO.getMobile(), roles, UserStatus.valueOf(userDO.getStatus()),
                userDO.getFailedLoginCount() == null ? 0 : userDO.getFailedLoginCount(), userDO.getLockoutUntil());
        user.setCreatedAt(userDO.getCreatedAt());
        user.setUpdatedAt(userDO.getUpdatedAt());
        user.setCreatedBy(userDO.getCreatedBy());
        user.setUpdatedBy(userDO.getUpdatedBy());
        user.setDeleted(Boolean.TRUE.equals(userDO.getDeleted()));
        user.setDeletedBy(userDO.getDeletedBy());
        user.setDeletedAt(userDO.getDeletedAt());
        user.setBuiltIn(Boolean.TRUE.equals(userDO.getBuiltIn()));
        return user;
    }

    private static Set<RoleId> toRoleIds(List<String> roleIds) {
        Set<RoleId> roles = new LinkedHashSet<>();
        for (String roleId : roleIds) {
            roles.add(new RoleId(roleId));
        }
        return roles;
    }

}
