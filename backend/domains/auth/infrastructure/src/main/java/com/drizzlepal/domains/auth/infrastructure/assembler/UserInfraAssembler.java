package com.drizzlepal.domains.auth.infrastructure.assembler;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import com.drizzlepal.domains.auth.domain.model.valueobject.PasswordDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.valueobject.RoleIdDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.aggregate.UserDomainAggregate;
import com.drizzlepal.domains.auth.domain.model.valueobject.UserIdDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.enums.UserStatusDomainEnum;
import com.drizzlepal.domains.auth.infrastructure.persistence.dataobject.UserInfraDataObj;

import com.drizzlepal.domains.common.infrastructure.assembler.InfrastructureAssembler;

public final class UserInfraAssembler implements InfrastructureAssembler {

    private UserInfraAssembler() {}

    /**
     * 将用户聚合转换为数据对象。
     *
     * @param user
     *        用户聚合
     * @return 用户数据对象
     */
    public static UserInfraDataObj toDO(UserDomainAggregate user) {
        UserInfraDataObj userDO = new UserInfraDataObj();
        userDO.setId(user.getId().getValue());
        userDO.setUsername(user.getUsername());
        userDO.setPasswordHash(user.getPassword().getValue());
        userDO.setEmail(user.getEmail());
        userDO.setMobile(user.getMobile());
        userDO.setNickname(user.getNickname());
        userDO.setAvatarUrl(user.getAvatarUrl());
        userDO.setBio(user.getBio());
        userDO.setStatus(user.getStatus().name());
        userDO.setFailedLoginCount(user.getFailedLoginCount());
        userDO.setLockoutUntil(user.getLockoutUntil());
        userDO.setBuiltIn(user.isBuiltIn());
        return userDO;
    }

    /**
     * 将用户数据对象转换为领域聚合。
     *
     * @param userDO
     *        用户数据对象
     * @param roleIds
     *        角色 ID 列表
     * @return 用户聚合
     */
    public static UserDomainAggregate toDomain(UserInfraDataObj userDO, List<String> roleIds) {
        Set<RoleIdDomainValueObj> roles = toRoleIds(roleIds);
        UserDomainAggregate user = new UserDomainAggregate(new UserIdDomainValueObj(userDO.getId()),
                userDO.getUsername(), new PasswordDomainValueObj(userDO.getPasswordHash()), userDO.getEmail(),
                userDO.getMobile(), roles, UserStatusDomainEnum.valueOf(userDO.getStatus()),
                userDO.getFailedLoginCount() == null ? 0 : userDO.getFailedLoginCount(), userDO.getLockoutUntil());
        user.setNickname(userDO.getNickname());
        user.setAvatarUrl(userDO.getAvatarUrl());
        user.setBio(userDO.getBio());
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

    private static Set<RoleIdDomainValueObj> toRoleIds(List<String> roleIds) {
        Set<RoleIdDomainValueObj> roles = new LinkedHashSet<>();
        for (String roleId : roleIds) {
            roles.add(new RoleIdDomainValueObj(roleId));
        }
        return roles;
    }

}
