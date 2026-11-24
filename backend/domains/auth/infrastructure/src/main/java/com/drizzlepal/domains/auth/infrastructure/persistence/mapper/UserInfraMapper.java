package com.drizzlepal.domains.auth.infrastructure.persistence.mapper;

import com.drizzlepal.domains.common.infrastructure.persistence.mapper.InfrastructureMapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import com.drizzlepal.domains.auth.infrastructure.persistence.dataobject.UserInfraDataObj;

@Mapper
public interface UserInfraMapper extends InfrastructureMapper<UserInfraDataObj> {

    /** 按用户名或ID查询。 */
    @Select("""
            select id, username, password_hash as passwordHash, email, mobile, nickname, avatar_url as avatarUrl,
                   bio, status,
                   failed_login_count as failedLoginCount, lockout_until as lockoutUntil,
                   built_in as builtIn,
                   deleted, created_by as createdBy, updated_by as updatedBy, deleted_by as deletedBy,
                   created_at as createdAt, updated_at as updatedAt, deleted_at as deletedAt
            from auth.users
            where (username = #{identifier} or id = #{identifier}) and deleted = false
            limit 1
            """)
    UserInfraDataObj selectByUsernameOrId(String identifier);

}
