package com.drizzlepal.domains.auth.infrastructure.persistence.mapper;

import com.drizzlepal.domains.common.infrastructure.persistence.mapper.InfrastructureMapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import com.drizzlepal.domains.auth.infrastructure.persistence.dataobject.UserDO;

@Mapper
public interface UserMapper extends InfrastructureMapper<UserDO> {

    @Select("""
            select id, username, password_hash as passwordHash, email, mobile, status,
                   failed_login_count as failedLoginCount, lockout_until as lockoutUntil,
                   built_in as builtIn,
                   deleted, created_by as createdBy, updated_by as updatedBy, deleted_by as deletedBy,
                   created_at as createdAt, updated_at as updatedAt, deleted_at as deletedAt
            from users
            where (username = #{identifier} or id = #{identifier}) and deleted = false
            limit 1
            """)
    UserDO selectByUsernameOrId(String identifier);

}
