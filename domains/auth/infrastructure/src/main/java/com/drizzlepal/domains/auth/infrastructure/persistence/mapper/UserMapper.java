package com.drizzlepal.domains.auth.infrastructure.persistence.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.drizzlepal.domains.auth.infrastructure.persistence.dataobject.UserDO;

@Mapper
public interface UserMapper extends BaseMapper<UserDO> {

    @Select("""
            select id, username, password_hash as passwordHash, email, mobile, status,
                   deleted, created_at as createdAt, updated_at as updatedAt
            from auth_user
            where username = #{username} and deleted = false
            limit 1
            """)
    UserDO selectByUsername(String username);

}
